package org.maiaframework.amy.account

import org.maiaframework.amy.project.AmyAuthorities
import org.maiaframework.amy.project.LastAdminGuard
import org.maiaframework.amy.user.UserEntityUpdater
import org.maiaframework.amy.user.UserGroupMembershipRepo
import org.maiaframework.amy.user.UserGroupRepo
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.util.UUID


/** The caller asked for something amy refuses: a message the person can act on. Maps to HTTP 400. */
class AmyAccountRequestException(message: String) : RuntimeException(message)


/** The request clashes with an existing account. Maps to HTTP 409. */
class AmyAccountConflictException(message: String) : RuntimeException(message)


/** There is no such user. Maps to HTTP 404. */
class AmyAccountNotFoundException(message: String) : RuntimeException(message)


/** Account operations for the system admin. Endpoints are thin; state changes run in one transaction. */
@Service
class AccountService(
    private val userRepo: UserRepo,
    private val lastAdminGuard: LastAdminGuard,
    private val userSessions: UserSessions,
    private val userGroupRepo: UserGroupRepo,
    private val membershipRepo: UserGroupMembershipRepo,
    private val transactionTemplate: TransactionTemplate,
) {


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

            this.userRepo.setFields(UserEntityUpdater.forPrimaryKey(user.id, user.version) {
                state(UserState.DEACTIVATED)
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


}
