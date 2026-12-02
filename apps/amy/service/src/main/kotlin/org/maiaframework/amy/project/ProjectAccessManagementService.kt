package org.maiaframework.amy.project

import org.maiaframework.amy.user.UserGroupEntity
import org.maiaframework.amy.user.UserGroupEntityUpdater
import org.maiaframework.amy.user.UserGroupMembershipEntity
import org.maiaframework.amy.user.UserGroupMembershipRepo
import org.maiaframework.amy.user.UserGroupRepo
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.auth.Authority
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID


/** What a project group may do for the project. [ADMIN] includes view. */
enum class GroupAuthority(val authority: String) { VIEW(AmyAuthorities.PROJECT_VIEW), ADMIN(AmyAuthorities.PROJECT_ADMIN) }


data class AccessMember(val membershipId: UUID, val userId: UUID, val name: String, val email: String)


/**
 * A group linked to the project. [editable] is false for a project admin when the group is managed by a system admin.
 * [systemAdminGroup] says the group carries AMY_SYSADMIN, whatever [authority] shows for the project: such a group is
 * read-only for project admins, and its members can administer every project.
 */
data class AccessGroup(
    val id: UUID,
    val name: String,
    val authority: GroupAuthority,
    val members: List<AccessMember>,
    val linkedToOtherProjects: Boolean,
    val editable: Boolean,
    val systemAdminGroup: Boolean = false
)


/** A user found by search: only what is needed to pick them. */
data class UserMatch(val id: UUID, val name: String, val email: String)


/**
 * The Access section of project settings. The caller has already checked that the user may administer the project
 * ([ProjectAccessService.requireAdmin]); this service adds the rules about groups: a project admin only edits groups
 * linked to this project alone, never grants AMY_SYSADMIN, and no change may break the last-admin rule ([LastAdminGuard]).
 */
@Service
class ProjectAccessManagementService(
    private val userGroupRepo: UserGroupRepo,
    private val membershipRepo: UserGroupMembershipRepo,
    private val groupProjectLinkRepo: GroupProjectLinkRepo,
    private val userRepo: UserRepo,
    private val amyProjectRepo: AmyProjectRepo,
    private val projectAccessService: ProjectAccessService,
    private val lastAdminGuard: LastAdminGuard
) {


    fun access(projectId: UUID, isSystemAdmin: Boolean): List<AccessGroup> {

        requireProject(projectId)

        return this.groupProjectLinkRepo.findByAmyProject(projectId).map { it.userGroup }.distinct()
            .mapNotNull { this.userGroupRepo.findByPrimaryKeyOrNull(it) }
            .map { group ->
                val shared = linkedElsewhere(group.id, projectId)
                AccessGroup(
                    id = group.id,
                    name = group.name,
                    authority = if (group.authorities.any { it.value == AmyAuthorities.PROJECT_ADMIN }) GroupAuthority.ADMIN else GroupAuthority.VIEW,
                    members = this.membershipRepo.findByUserGroup(group.id).mapNotNull { m ->
                        this.userRepo.findByPrimaryKeyOrNull(m.user)?.let { AccessMember(m.id, it.id, it.name, it.emailAddress.value) }
                    }.sortedBy { it.name.lowercase() },
                    linkedToOtherProjects = shared,
                    editable = isSystemAdmin || canProjectAdminEdit(group, shared),
                    systemAdminGroup = group.authorities.any { it.value == AmyAuthorities.SYSADMIN }
                )
            }
            .sortedBy { it.name.lowercase() }

    }


    @Transactional
    fun createGroup(projectId: UUID, name: String, authority: GroupAuthority): AccessGroup {

        requireProject(projectId)
        val trimmed = name.trim()
        if (trimmed.isEmpty()) throw AmyProjectRequestException("Give the group a name.")
        if (this.userGroupRepo.existsByName(trimmed)) throw AmyProjectConflictException("A group named '$trimmed' already exists. Choose another name.")

        val group = UserGroupEntity.newInstance(
            authorities = listOf(Authority(authority.authority)),
            description = "Access to the project",
            name = trimmed
        )
        this.userGroupRepo.insert(group)
        this.groupProjectLinkRepo.insert(GroupProjectLinkEntity.newInstance(amyProject = projectId, userGroup = group.id))

        return AccessGroup(group.id, group.name, authority, emptyList(), linkedToOtherProjects = false, editable = true)

    }


    @Transactional
    fun addMember(projectId: UUID, groupId: UUID, userId: UUID, isSystemAdmin: Boolean) {

        editableGroup(projectId, groupId, isSystemAdmin)
        this.userRepo.findByPrimaryKeyOrNull(userId) ?: throw AmyProjectRequestException("There is no such user.")

        if (this.membershipRepo.findByUserGroup(groupId).any { it.user == userId }) {
            throw AmyProjectConflictException("That user is already a member of the group.")
        }

        this.membershipRepo.insert(UserGroupMembershipEntity.newInstance(user = userId, userGroup = groupId))

    }


    @Transactional
    fun removeMember(projectId: UUID, groupId: UUID, membershipId: UUID, isSystemAdmin: Boolean) {

        editableGroup(projectId, groupId, isSystemAdmin)
        val membership = this.membershipRepo.findByPrimaryKeyOrNull(membershipId)
        if (membership == null || membership.userGroup != groupId) throw AmyProjectNotFoundException("There is no such member.")

        this.lastAdminGuard.beforeRemovingMembership(membershipId)
        this.membershipRepo.deleteByPrimaryKey(membershipId)

    }


    @Transactional
    fun setAuthority(projectId: UUID, groupId: UUID, authority: GroupAuthority, isSystemAdmin: Boolean) {

        val group = editableGroup(projectId, groupId, isSystemAdmin)

        // Keep whatever else the group carries (only a system admin can have put it there); replace the project authority
        val projectAuthorities = GroupAuthority.entries.map { it.authority }
        val updated = group.authorities.filter { it.value !in projectAuthorities } + Authority(authority.authority)

        this.lastAdminGuard.beforeChangingAuthorities(groupId, updated)
        this.userGroupRepo.setFields(UserGroupEntityUpdater.forPrimaryKey(group.id, group.version) { authorities(updated) })

    }


    /** An exclusive group is deleted with its memberships and link; a shared one (system admin only) just loses this link. */
    @Transactional
    fun removeGroup(projectId: UUID, groupId: UUID, isSystemAdmin: Boolean) {

        editableGroup(projectId, groupId, isSystemAdmin)

        if (linkedElsewhere(groupId, projectId)) {
            this.lastAdminGuard.beforeUnlinking(groupId, projectId)
            this.groupProjectLinkRepo.findByUserGroup(groupId).filter { it.amyProject == projectId }
                .forEach { this.groupProjectLinkRepo.deleteByPrimaryKey(it.id) }
            return
        }

        this.lastAdminGuard.beforeDeletingGroup(groupId)
        this.groupProjectLinkRepo.findByUserGroup(groupId).forEach { this.groupProjectLinkRepo.deleteByPrimaryKey(it.id) }
        this.membershipRepo.findByUserGroup(groupId).forEach { this.membershipRepo.deleteByPrimaryKey(it.id) }
        this.userGroupRepo.deleteByPrimaryKey(groupId)

    }


    /** Name and email only, to anyone who may administer at least one project. */
    fun searchUsers(userId: UUID, isSystemAdmin: Boolean, query: String): List<UserMatch> {

        val mayAdminSomething = isSystemAdmin || this.projectAccessService.accessByProject(userId).values.any { it.canAdmin }
        if (!mayAdminSomething) throw AmyProjectForbiddenException("Only project administrators can search for users.")

        val needle = query.trim().lowercase()
        if (needle.length < 2) return emptyList()

        return this.userRepo.findAllAsSequence()
            .filter { it.state != UserState.DEACTIVATED }
            .filter { it.name.lowercase().contains(needle) || it.emailAddress.value.lowercase().contains(needle) }
            .sortedBy { it.name.lowercase() }
            .take(20)
            .map { UserMatch(it.id, it.name, it.emailAddress.value) }
            .toList()

    }


    /** The group must be linked to the project (else it does not exist for this project) and editable by this user. */
    private fun editableGroup(projectId: UUID, groupId: UUID, isSystemAdmin: Boolean): UserGroupEntity {

        val linked = this.groupProjectLinkRepo.findByAmyProject(projectId).any { it.userGroup == groupId }
        val group = this.userGroupRepo.findByPrimaryKeyOrNull(groupId)
        if (!linked || group == null) throw AmyProjectNotFoundException("There is no such group on this project.")

        if (!isSystemAdmin && !canProjectAdminEdit(group, linkedElsewhere(groupId, projectId))) {
            throw AmyProjectForbiddenException("This group is managed by a system admin.")
        }

        return group

    }


    private fun requireProject(projectId: UUID) {

        if (!this.amyProjectRepo.existsByPrimaryKey(projectId)) throw AmyProjectNotFoundException(ProjectAccessService.NOT_FOUND_MESSAGE)

    }


    private fun canProjectAdminEdit(group: UserGroupEntity, shared: Boolean): Boolean {

        return !shared && group.authorities.none { it.value == AmyAuthorities.SYSADMIN }

    }


    private fun linkedElsewhere(groupId: UUID, projectId: UUID): Boolean {

        return this.groupProjectLinkRepo.findByUserGroup(groupId).any { it.amyProject != projectId }

    }


}
