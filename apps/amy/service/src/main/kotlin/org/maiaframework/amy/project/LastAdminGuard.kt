package org.maiaframework.amy.project

import org.maiaframework.amy.user.UserGroupMembershipRepo
import org.maiaframework.amy.user.UserGroupRepo
import org.maiaframework.domain.auth.Authority
import org.springframework.stereotype.Service
import java.util.UUID


/** The change would leave a project with nobody able to administer it. Maps to HTTP 409; the message says what to do first. */
class LastAdminException(message: String) : RuntimeException(message)


/**
 * The one place that enforces the last-admin rule: a project must always keep at least one group with AMY_PROJECT_ADMIN
 * that has at least one member (every member counts, whatever their account state, until slice 4).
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
    private val amyProjectRepo: AmyProjectRepo
) {


    /** Call before deleting the membership. */
    fun beforeRemovingMembership(membershipId: UUID) {

        val membership = this.membershipRepo.findByPrimaryKeyOrNull(membershipId) ?: return
        projectsOfGroup(membership.userGroup).forEach { requireStillAdministered(it, without = Change(membership = membershipId)) }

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

        if (newAuthorities.any { it.value == ADMIN }) return
        projectsOfGroup(groupId).forEach { requireStillAdministered(it, without = Change(demotedGroup = groupId)) }

    }


    private class Change(val membership: UUID? = null, val groupOnProject: UUID? = null, val demotedGroup: UUID? = null)


    private fun projectsOfGroup(groupId: UUID): List<UUID> = this.groupProjectLinkRepo.findByUserGroup(groupId).map { it.amyProject }.distinct()


    private fun requireStillAdministered(projectId: UUID, without: Change) {

        val survives = this.groupProjectLinkRepo.findByAmyProject(projectId).map { it.userGroup }.distinct().any { groupId ->
            groupId != without.groupOnProject
                && groupId != without.demotedGroup
                && (this.userGroupRepo.findByPrimaryKeyOrNull(groupId)?.authorities?.any { it.value == ADMIN } == true)
                && this.membershipRepo.findByUserGroup(groupId).any { it.id != without.membership }
        }

        if (!survives) {
            val name = this.amyProjectRepo.findByPrimaryKeyOrNull(projectId)?.name ?: "the project"
            throw LastAdminException(
                "This would leave '$name' without an administrator. Add another administrator first: " +
                    "put a user in a group that can administer the project, then try again."
            )
        }

    }


    companion object {

        private const val ADMIN = "AMY_PROJECT_ADMIN"

    }


}
