package org.maiaframework.amy.project

import org.maiaframework.amy.user.UserGroupMembershipRepo
import org.maiaframework.amy.user.UserGroupRepo
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.auth.Authority
import org.springframework.stereotype.Service
import java.util.UUID


/** The change would leave a project with nobody able to administer it. Maps to HTTP 409; the message says what to do first. */
class LastAdminException(message: String) : RuntimeException(message)


/**
 * The one place that enforces the last-admin rule: a project must always keep at least one group with AMY_PROJECT_ADMIN
 * that has at least one ACTIVE member (an invited or deactivated member does not count).
 *
 * Every path that can remove administrative reach calls the matching `before...` function inside the transaction that
 * makes the change, and the call throws [LastAdminException] if the change would orphan a project. The project settings
 * operations use it today; the system admin's Admin-screen operations must route through the same functions.
 */
@Service
class LastAdminGuard(
    private val membershipRepo: UserGroupMembershipRepo,
    private val userGroupRepo: UserGroupRepo,
    private val groupProjectLinkRepo: GroupProjectLinkRepo,
    private val amyProjectRepo: AmyProjectRepo,
    private val userRepo: UserRepo
) {


    /** Call before deleting the membership. */
    fun beforeRemovingMembership(membershipId: UUID) {

        val membership = this.membershipRepo.findByPrimaryKeyOrNull(membershipId) ?: return
        projectsOfGroup(membership.userGroup).forEach { requireStillAdministered(it, without = Change(membership = membershipId)) }

    }


    /** Call before deactivating the user: they stop counting as a member of every group they are in. */
    fun beforeDeactivating(userId: UUID) {

        this.membershipRepo.findByUser(userId)
            .flatMap { projectsOfGroup(it.userGroup) }
            .distinct()
            .forEach { requireStillAdministered(it, without = Change(deactivatedUser = userId)) }

    }


    /** Call before removing the link between the group and the project. */
    fun beforeUnlinking(groupId: UUID, projectId: UUID) {

        requireStillAdministered(projectId, without = Change(groupOnProject = groupId))

    }


    /** Call before deleting the group (which removes its links and memberships). */
    fun beforeDeletingGroup(groupId: UUID) {

        projectsOfGroup(groupId).forEach { requireStillAdministered(it, without = Change(groupOnProject = groupId)) }

    }


    /** Call before saving [newAuthorities] on the group. */
    fun beforeChangingAuthorities(groupId: UUID, newAuthorities: List<Authority>) {

        if (newAuthorities.any { it.value == AmyAuthorities.PROJECT_ADMIN }) return
        projectsOfGroup(groupId).forEach { requireStillAdministered(it, without = Change(demotedGroup = groupId)) }

    }


    /**
     * For changes whose exact effect is only known once applied (the generated Admin-screen updates, which can change
     * authorities, members and links in one go): runs [change], then refuses it, rolling back the surrounding
     * transaction, if any of [projects] was administered before and no longer is. A project that already had no
     * administrator is left alone, so unrelated edits are never blocked by an old problem.
     */
    fun <T> keepingAdministered(projects: Collection<UUID>, change: () -> T): T {

        val administered = projects.distinct().filter { isAdministered(it, Change()) }
        val result = change()
        administered.forEach { requireAdministered(it, Change()) }
        return result

    }


    /** The projects the group is linked to. */
    fun projectsOfGroup(groupId: UUID): List<UUID> = this.groupProjectLinkRepo.findByUserGroup(groupId).map { it.amyProject }.distinct()


    private class Change(val membership: UUID? = null, val groupOnProject: UUID? = null, val demotedGroup: UUID? = null, val deactivatedUser: UUID? = null)


    private fun isAdministered(projectId: UUID, without: Change): Boolean {

        return this.groupProjectLinkRepo.findByAmyProject(projectId).map { it.userGroup }.distinct().any { groupId ->
            groupId != without.groupOnProject
                && groupId != without.demotedGroup
                && (this.userGroupRepo.findByPrimaryKeyOrNull(groupId)?.authorities?.any { it.value == AmyAuthorities.PROJECT_ADMIN } == true)
                && this.membershipRepo.findByUserGroup(groupId).any { it.id != without.membership && it.user != without.deactivatedUser && isActive(it.user) }
        }

    }


    private fun isActive(userId: UUID): Boolean = this.userRepo.findByPrimaryKeyOrNull(userId)?.state == UserState.ACTIVE


    /** Refuses only a change that takes a project from administered to not: an old problem never blocks an unrelated edit. */
    private fun requireStillAdministered(projectId: UUID, without: Change) {

        if (isAdministered(projectId, Change())) requireAdministered(projectId, without)

    }


    private fun requireAdministered(projectId: UUID, without: Change) {

        if (!isAdministered(projectId, without)) {
            val name = this.amyProjectRepo.findByPrimaryKeyOrNull(projectId)?.name ?: "the project"
            throw LastAdminException(
                "This would leave '$name' without an administrator. Add another administrator first: " +
                    "put a user in a group that can administer the project, then try again."
            )
        }

    }


}
