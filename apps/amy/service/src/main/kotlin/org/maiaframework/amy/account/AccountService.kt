package org.maiaframework.amy.account

import org.maiaframework.amy.project.AmyAuthorities
import org.maiaframework.amy.project.LastAdminGuard
import org.maiaframework.amy.user.InvitationPurpose
import org.maiaframework.amy.user.UserGroupMembershipRepo
import org.maiaframework.amy.user.UserGroupRepo
import org.maiaframework.amy.user.UserEntity
import org.maiaframework.amy.user.UserEntityUpdater
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.contact.EmailAddress
import org.maiaframework.jdbc.JdbcOps
import org.maiaframework.jdbc.SqlParams
import org.springframework.beans.factory.DisposableBean
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import org.maiaframework.common.logging.getLogger
import java.time.Clock
import java.time.Duration
import java.util.UUID
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.RejectedExecutionHandler
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit


/** The caller asked for something amy refuses: a message the person can act on. Maps to HTTP 400. */
class AmyAccountRequestException(message: String) : RuntimeException(message)


/** The request clashes with an existing account. Maps to HTTP 409. */
class AmyAccountConflictException(message: String) : RuntimeException(message)


/** The link is expired, used, replaced or unknown. All four look the same to the caller. Maps to HTTP 410. */
class InvalidLinkException : RuntimeException(MESSAGE) {

    companion object {
        const val MESSAGE = "This link is no longer valid. Ask a system admin to send a new invite"
    }

}


/** There is no such user. Maps to HTTP 404. */
class AmyAccountNotFoundException(message: String) : RuntimeException(message)


/** The invite email could not be sent. Maps to HTTP 502; the user stays invited. */
class InviteEmailFailedException(val userId: UUID, message: String) : RuntimeException(message) {

    companion object {

        fun forNewUser(userId: UUID) = InviteEmailFailedException(
            userId, "The user was created, but the invite email could not be sent. The invite can be resent."
        )

        fun forResend(userId: UUID) = InviteEmailFailedException(
            userId, "The invite email could not be sent. The earlier links no longer work; try again."
        )

    }

}


/** The reset email could not be sent (system admin action only). Maps to HTTP 502. */
class ResetEmailFailedException : RuntimeException("The reset email could not be sent. Try again.")


/** What the set-password page may show about a valid link: the account it sets up. Also the reply of the check endpoint. */
data class LinkDetails(val emailAddress: String)


/**
 * Every account operation. Endpoints are thin. State changes run in one transaction; emails go out after it commits,
 * so a failed send never undoes an account.
 */
@Service
class AccountService(
    private val userRepo: UserRepo,
    private val tokens: InvitationTokens,
    private val mailer: AccountMailer,
    private val passwordEncoder: PasswordEncoder,
    private val lastAdminGuard: LastAdminGuard,
    private val userSessions: UserSessions,
    private val userGroupRepo: UserGroupRepo,
    private val membershipRepo: UserGroupMembershipRepo,
    private val transactionTemplate: TransactionTemplate,
    private val jdbcOps: JdbcOps,
    private val clock: Clock
) : DisposableBean {


    private val logger = getLogger<AccountService>()


    // Reset emails from the open endpoint go out on this thread, so the reply takes the same time whether or not an
    // email is sent. One thread keeps them in order; the queue is bounded, and a request that finds it full is dropped
    // and logged (the person can ask again), so a flood of requests cannot grow memory without limit.
    private val emailSender = ThreadPoolExecutor(
        1, 1, 0L, TimeUnit.MILLISECONDS,
        LinkedBlockingQueue(EMAIL_QUEUE_CAPACITY),
        { runnable ->
            Thread(runnable, "amy-account-email").apply {
                isDaemon = true
                setUncaughtExceptionHandler { _, e -> logger.error("The account email thread failed", e) }
            }
        },
        RejectedExecutionHandler { _, _ -> logger.warn("The reset email queue is full; a reset email was dropped") }
    )


    /** Lets queued emails finish (briefly) and stops the email thread when the application shuts down. */
    override fun destroy() {

        this.emailSender.shutdown()

        if (!this.emailSender.awaitTermination(10, TimeUnit.SECONDS)) {
            this.logger.warn("Shutting down with reset emails still unsent")
            this.emailSender.shutdownNow()
        }

    }


    /**
     * Test-only seam, not for production code: returns when every email queued so far by [requestReset] has been handed to the mail sender (or has
     * failed).
     */
    fun awaitQueuedEmails() {

        this.emailSender.submit { }.get()

    }


    /** Creates an invited user (no authorities, no memberships) and emails the invite. Returns the new user's id. */
    fun invite(name: String, emailAddress: String): UUID {

        val cleanName = name.trim()

        if (cleanName.isEmpty()) throw AmyAccountRequestException("Enter a name.")
        if (cleanName.length > 200) throw AmyAccountRequestException("The name must be at most 200 characters.")

        val email = EmailAddresses.normalisedOrNull(emailAddress) ?: throw AmyAccountRequestException("Enter a valid email address.")

        val address = EmailAddress(email)

        val created = this.transactionTemplate.execute {

            if (this.userRepo.existsByEmailAddress(address)) {
                throw AmyAccountConflictException("A user with the email address $email already exists.")
            }

            val user = UserEntity.newInstance(
                authorities = emptyList(),
                emailAddress = address,
                encryptedPassword = null,
                inviteExpiresTimestamp = null,
                name = cleanName,
                state = UserState.INVITED
            )
            this.userRepo.insert(user)

            user.id to issueInvite(user.id)

        }!!

        val (userId, issued) = created

        if (!this.mailer.sendInvite(cleanName, address, issued.token, issued.expiresTimestamp)) {
            throw InviteEmailFailedException.forNewUser(userId)
        }

        return userId

    }


    /** Sends an invited user a new invite; every earlier link stops working. A failed send can simply be retried. */
    fun resendInvite(userId: UUID) {

        val (user, issued) = this.transactionTemplate.execute {
            val user = invitedUser(userId)
            user to issueInvite(userId)
        }!!

        if (!this.mailer.sendInvite(user.name, user.emailAddress, issued.token, issued.expiresTimestamp)) {
            throw InviteEmailFailedException.forResend(userId)
        }

    }


    /** Kills every invite link of an invited user. The user stays invited, so a later resend works. */
    fun revokeInvite(userId: UUID) {

        this.transactionTemplate.executeWithoutResult {
            val user = invitedUser(userId)
            this.tokens.invalidate(userId)
            this.userRepo.setFields(UserEntityUpdater.forPrimaryKey(user.id, user.version) {
                inviteExpiresTimestamp(null)
            })
        }

    }


    /**
     * Deactivates an active or invited user: the state changes, every token dies and every session ends. The user is
     * kept with their name and memberships. Refused for [actingUserId] themselves, for the last active system admin and
     * for anyone whose deactivation would leave a project without an active administrator.
     */
    fun deactivate(userId: UUID, actingUserId: UUID) {

        this.transactionTemplate.executeWithoutResult {

            val user = this.userRepo.findByPrimaryKeyOrNull(userId) ?: throw AmyAccountNotFoundException("There is no such user.")

            if (user.state == UserState.DEACTIVATED) throw AmyAccountRequestException("This user is already deactivated.")
            if (user.id == actingUserId) throw AmyAccountConflictException("You cannot deactivate yourself.")

            if (user.state == UserState.ACTIVE && activeSystemAdmins() == setOf(user.id)) {
                throw AmyAccountConflictException(
                    "This is the last active system admin. Make another active user a system admin first, then try again."
                )
            }

            this.lastAdminGuard.beforeDeactivating(user.id)

            this.tokens.invalidate(user.id)
            this.userRepo.setFields(UserEntityUpdater.forPrimaryKey(user.id, user.version) {
                state(UserState.DEACTIVATED)
                inviteExpiresTimestamp(null)
            })

        }

        this.userSessions.endAllSessionsOf(userId)

    }


    /** The ids of the active users holding AMY_SYSADMIN, directly or through a group. */
    private fun activeSystemAdmins(): Set<UUID> {

        val throughGroups = this.userGroupRepo.findAllAsSequence()
            .filter { group -> group.authorities.any { it.value == AmyAuthorities.SYSADMIN } }
            .flatMap { this.membershipRepo.findByUserGroup(it.id) }
            .map { it.user }
            .toSet()

        return this.userRepo.findAllAsSequence()
            .filter { it.state == UserState.ACTIVE && (it.id in throughGroups || it.authorities.any { a -> a.value == AmyAuthorities.SYSADMIN }) }
            .map { it.id }
            .toSet()

    }


    private fun invitedUser(userId: UUID): UserEntity {

        val user = this.userRepo.findByPrimaryKeyOrNull(userId) ?: throw AmyAccountNotFoundException("There is no such user.")

        if (user.state != UserState.INVITED) {
            throw AmyAccountRequestException("An invite can only be resent or revoked for a user who is still invited.")
        }

        return user

    }


    /** Checks the link before the set-password page shows anything. */
    fun checkLink(token: String): LinkDetails {

        val (_, user) = openLink(token)
        return LinkDetails(user.emailAddress.value)

    }


    /**
     * Stores the new password, uses the token up and (for an invite) activates the user. Nobody is signed in by this.
     */
    fun setPassword(token: String, password: String) {

        var resetUserId: UUID? = null

        this.transactionTemplate.executeWithoutResult {

            val (invitation, user) = openLink(token)

            if (invitation.purpose == InvitationPurpose.RESET) resetUserId = user.id

            PasswordPolicy.violation(password, user.emailAddress.value, user.name)?.let { throw AmyAccountRequestException(it) }

            // The atomic step: of two submissions of one token only one gets past here
            if (!this.tokens.consume(invitation)) throw InvalidLinkException()
            this.tokens.invalidate(user.id)

            this.userRepo.setFields(UserEntityUpdater.forPrimaryKey(user.id, user.version) {
                encryptedPassword(passwordEncoder.encode(password))
                state(UserState.ACTIVE)
                inviteExpiresTimestamp(null)
            })

        }

        // After the commit, so a session cannot be re-created against the old password in between
        resetUserId?.let { this.userSessions.endAllSessionsOf(it) }

    }


    /**
     * The forgotten-password request. Never reveals anything: it returns normally for every address. An email goes
     * only to an ACTIVE user who has not been sent a reset within [RESET_WINDOW]; the earlier reset links die.
     */
    fun requestReset(emailAddress: String) {

        val email = EmailAddresses.normalisedOrNull(emailAddress)

        val prepared = if (email == null) {
            null
        } else {
            this.transactionTemplate.execute {

                val user = this.userRepo.findOneOrNullByEmailAddress(EmailAddress(email))

                if (user == null || user.state != UserState.ACTIVE) {
                    null
                } else {
                    // Serialises concurrent requests for one user: the second waits here, then sees the first one's token
                    this.jdbcOps.queryForInt("select 1 from amy.user where id = :id for update", SqlParams().addValue("id", user.id))
                    val last = this.tokens.latestIssuedTimestamp(user.id, InvitationPurpose.RESET)
                    if (last != null && last.plus(RESET_WINDOW).isAfter(this.clock.instant())) {
                        null
                    } else {
                        user to this.tokens.issue(user.id, InvitationPurpose.RESET)
                    }
                }

            }
        }

        if (prepared != null) {
            val (user, issued) = prepared
            this.emailSender.execute {
                // The mailer never throws; it logs the cause itself and reports false
                if (!this.mailer.sendReset(user.name, user.emailAddress, issued.token, issued.expiresTimestamp)) {
                    this.logger.warn("The reset email to {} was not sent", user.emailAddress)
                }
            }
        }

    }


    /** The system admin's "Send reset link": for an ACTIVE user only, ignores the five-minute window. */
    fun sendReset(userId: UUID) {

        val (user, issued) = this.transactionTemplate.execute {

            val user = this.userRepo.findByPrimaryKeyOrNull(userId) ?: throw AmyAccountNotFoundException("There is no such user.")

            if (user.state != UserState.ACTIVE) {
                throw AmyAccountRequestException("A reset link can only be sent to an active user.")
            }

            user to this.tokens.issue(user.id, InvitationPurpose.RESET)

        }!!

        if (!this.mailer.sendReset(user.name, user.emailAddress, issued.token, issued.expiresTimestamp)) {
            throw ResetEmailFailedException()
        }

    }


    /** Issues an invite token for the user and records when it expires on the user. Call inside a transaction. */
    internal fun issueInvite(userId: UUID): IssuedToken {

        val issued = this.tokens.issue(userId, InvitationPurpose.INVITE)
        val user = this.userRepo.findByPrimaryKey(userId)
        this.userRepo.setFields(UserEntityUpdater.forPrimaryKey(user.id, user.version) {
            inviteExpiresTimestamp(issued.expiresTimestamp)
        })
        return issued

    }


    private fun openLink(token: String): Pair<org.maiaframework.amy.user.InvitationEntity, UserEntity> {

        val invitation = this.tokens.findValid(token) ?: throw InvalidLinkException()
        val user = this.userRepo.findByPrimaryKeyOrNull(invitation.user) ?: throw InvalidLinkException()

        val usable = when (invitation.purpose) {
            InvitationPurpose.INVITE -> user.state == UserState.INVITED
            InvitationPurpose.RESET -> user.state == UserState.ACTIVE
        }

        if (!usable) throw InvalidLinkException()

        return invitation to user

    }


    private companion object {

        val RESET_WINDOW: Duration = Duration.ofMinutes(5)

        const val EMAIL_QUEUE_CAPACITY = 100

    }


}
