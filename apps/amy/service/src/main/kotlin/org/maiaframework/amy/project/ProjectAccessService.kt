package org.maiaframework.amy.project

import org.maiaframework.amy.user.UserGroupMembershipRepo
import org.maiaframework.amy.user.UserGroupRepo
import org.springframework.stereotype.Service
import java.util.UUID


/** What a user may do for one Amy project. [ADMIN] includes [VIEW]. */
enum class ProjectAccess {

    NONE, VIEW, ADMIN;

    val canView: Boolean get() = this != NONE

    val canAdmin: Boolean get() = this == ADMIN

}


/**
 * The one place that answers what a signed-in user may do for an Amy project (ADR-0011). A user's authorities for a
 * project are the union of the authorities of their groups linked to that project; a system admin may administer every
 * project. Nothing is cached, so a membership or link change applies on the user's next request.
 */
@Service
class ProjectAccessService(
    private val membershipRepo: UserGroupMembershipRepo,
    private val userGroupRepo: UserGroupRepo,
    private val groupProjectLinkRepo: GroupProjectLinkRepo
) {


    fun accessFor(userId: UUID, isSystemAdmin: Boolean, projectId: UUID): ProjectAccess {

        if (isSystemAdmin) return ProjectAccess.ADMIN

        return accessByProject(userId)[projectId] ?: ProjectAccess.NONE

    }


    /** The projects a user reaches through their groups, with the access each gives. Not for system admins, who reach all. */
    fun accessByProject(userId: UUID): Map<UUID, ProjectAccess> {

        val result = mutableMapOf<UUID, ProjectAccess>()

        this.membershipRepo.findByUser(userId).map { it.userGroup }.distinct().forEach { groupId ->
            val authorities = this.userGroupRepo.findByPrimaryKeyOrNull(groupId)?.authorities?.map { it.value } ?: emptyList()
            val access = when {
                "AMY_PROJECT_ADMIN" in authorities -> ProjectAccess.ADMIN
                "AMY_PROJECT_VIEW" in authorities -> ProjectAccess.VIEW
                else -> ProjectAccess.NONE
            }

            if (access.canView) {
                this.groupProjectLinkRepo.findByUserGroup(groupId).forEach { link ->
                    result.merge(link.amyProject, access) { a, b -> if (a.ordinal >= b.ordinal) a else b }
                }
            }
        }

        return result

    }


    /** A project the user cannot reach is reported exactly as one that does not exist, so its existence is not revealed. */
    fun requireView(userId: UUID, isSystemAdmin: Boolean, projectId: UUID) {

        if (!accessFor(userId, isSystemAdmin, projectId).canView) {
            throw AmyProjectNotFoundException(NOT_FOUND_MESSAGE)
        }

    }


    companion object {

        const val NOT_FOUND_MESSAGE = "There is no such project."

    }


}
