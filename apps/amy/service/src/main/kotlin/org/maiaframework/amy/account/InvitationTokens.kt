package org.maiaframework.amy.account

import org.maiaframework.amy.user.InvitationEntity
import org.maiaframework.amy.user.InvitationEntityFilters
import org.maiaframework.amy.user.InvitationEntityUpdater
import org.maiaframework.amy.user.InvitationPurpose
import org.maiaframework.amy.user.InvitationRepo
import org.maiaframework.jdbc.JdbcOps
import org.maiaframework.jdbc.SqlParams
import org.springframework.stereotype.Service
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.UUID


/** A token just issued: the raw value goes only into the email; only its hash is stored. */
class IssuedToken(val token: String, val expiresTimestamp: Instant)


/**
 * Issues and checks the single-use tokens behind invite and reset links. A token is 256 random bits; only its SHA-256
 * hash is stored. A token is valid while it is unused and unexpired, and issuing a new one of the same purpose for a
 * user uses up the older ones, so only the latest link works. Call these inside the transaction that changes the user.
 */
@Service
class InvitationTokens(
    private val invitationRepo: InvitationRepo,
    private val jdbcOps: JdbcOps,
    private val clock: Clock
) {


    private val random = SecureRandom()


    fun issue(userId: UUID, purpose: InvitationPurpose): IssuedToken {

        invalidate(userId, purpose)

        val token = newToken()
        val expires = this.clock.instant().plus(validityOf(purpose))

        this.invitationRepo.insert(
            InvitationEntity.newInstance(
                expiresTimestamp = expires,
                purpose = purpose,
                tokenHash = hash(token),
                usedTimestamp = null,
                user = userId
            )
        )

        return IssuedToken(token, expires)

    }


    /** The invitation the token opens, or null when it is unknown, used or expired (the three look alike to the caller). */
    fun findValid(token: String): InvitationEntity? {

        val invitation = this.invitationRepo.findOneOrNullByTokenHash(hash(token)) ?: return null

        if (invitation.usedTimestamp != null || !invitation.expiresTimestamp.isAfter(this.clock.instant())) {
            return null
        }

        return invitation

    }


    /** When the latest token of this purpose was issued for the user, whether used or not; null when none ever was. */
    fun latestIssuedTimestamp(userId: UUID, purpose: InvitationPurpose): Instant? {

        val filters = InvitationEntityFilters()

        return this.invitationRepo.findAllBy(filters.and(filters.user `eq` userId, filters.purpose `eq` purpose))
            .maxOfOrNull { it.createdTimestamp }

    }


    fun markUsed(invitation: InvitationEntity) {

        this.invitationRepo.setFields(InvitationEntityUpdater.forPrimaryKey(invitation.id) { usedTimestamp(clock.instant()) })

    }


    /**
     * Uses the token up, atomically: a conditional update that only succeeds while the token is still unused, so of two
     * simultaneous submissions of one token exactly one gets true. The loser waits on the row lock until the winner
     * commits, then matches nothing. Call inside the transaction that changes the user, so a refusal rolls it back.
     */
    fun consume(invitation: InvitationEntity): Boolean {

        val params = SqlParams()
            .addValue("id", invitation.id)
            .addValue("usedTimestamp", this.clock.instant())

        return this.jdbcOps.update(
            "update amy.invitation set used_timestamp = :usedTimestamp where id = :id and used_timestamp is null",
            params
        ) == 1

    }


    /** Uses up every unused token of the user, of one purpose or of all. */
    fun invalidate(userId: UUID, purpose: InvitationPurpose? = null) {

        val filters = InvitationEntityFilters()
        val forUser = filters.user `eq` userId

        val filter = if (purpose == null) forUser else filters.and(forUser, filters.purpose `eq` purpose)

        this.invitationRepo.findAllBy(filter)
            .filter { it.usedTimestamp == null }
            .forEach { markUsed(it) }

    }


    private fun newToken(): String {

        val bytes = ByteArray(32)
        this.random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

    }


    companion object {

        val INVITE_VALIDITY: Duration = Duration.ofDays(7)

        val RESET_VALIDITY: Duration = Duration.ofHours(1)

        fun validityOf(purpose: InvitationPurpose): Duration = when (purpose) {
            InvitationPurpose.INVITE -> INVITE_VALIDITY
            InvitationPurpose.RESET -> RESET_VALIDITY
        }

        fun hash(token: String): String {

            return MessageDigest.getInstance("SHA-256")
                .digest(token.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }

        }

    }


}
