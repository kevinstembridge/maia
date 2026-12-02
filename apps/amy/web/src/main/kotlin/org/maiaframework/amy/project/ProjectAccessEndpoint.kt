package org.maiaframework.amy.project

import org.maiaframework.webapp.domain.auth.MaiaUserDetails
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID


data class CreateGroupRequest(val name: String = "", val authority: String = "")


data class SetAuthorityRequest(val authority: String = "")


data class AddMemberRequest(val userId: UUID? = null)


/**
 * The Access section of a project's settings. Every operation needs administer access to the project, decided by the
 * project access service; the group rules and the last-admin rule are in [ProjectAccessManagementService].
 */
@RestController
@RequestMapping("/api/amy")
class ProjectAccessEndpoint(
    private val service: ProjectAccessManagementService,
    private val projectAccessService: ProjectAccessService
) {


    @GetMapping("/projects/{projectId}/access")
    fun access(@PathVariable projectId: UUID, @AuthenticationPrincipal user: MaiaUserDetails): List<AccessGroup> {

        this.projectAccessService.requireAdmin(user.userId, user.isSystemAdmin(), projectId)
        return this.service.access(projectId, user.isSystemAdmin())

    }


    @PostMapping("/projects/{projectId}/groups")
    @ResponseStatus(HttpStatus.CREATED)
    fun createGroup(@PathVariable projectId: UUID, @RequestBody request: CreateGroupRequest, @AuthenticationPrincipal user: MaiaUserDetails): AccessGroup {

        this.projectAccessService.requireAdmin(user.userId, user.isSystemAdmin(), projectId)
        return this.service.createGroup(projectId, request.name, authorityOf(request.authority))

    }


    @PutMapping("/projects/{projectId}/groups/{groupId}/authority")
    fun setAuthority(
        @PathVariable projectId: UUID,
        @PathVariable groupId: UUID,
        @RequestBody request: SetAuthorityRequest,
        @AuthenticationPrincipal user: MaiaUserDetails
    ) {

        this.projectAccessService.requireAdmin(user.userId, user.isSystemAdmin(), projectId)
        this.service.setAuthority(projectId, groupId, authorityOf(request.authority), user.isSystemAdmin())

    }


    @DeleteMapping("/projects/{projectId}/groups/{groupId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun removeGroup(@PathVariable projectId: UUID, @PathVariable groupId: UUID, @AuthenticationPrincipal user: MaiaUserDetails) {

        this.projectAccessService.requireAdmin(user.userId, user.isSystemAdmin(), projectId)
        this.service.removeGroup(projectId, groupId, user.isSystemAdmin())

    }


    @PostMapping("/projects/{projectId}/groups/{groupId}/members")
    @ResponseStatus(HttpStatus.CREATED)
    fun addMember(
        @PathVariable projectId: UUID,
        @PathVariable groupId: UUID,
        @RequestBody request: AddMemberRequest,
        @AuthenticationPrincipal user: MaiaUserDetails
    ) {

        this.projectAccessService.requireAdmin(user.userId, user.isSystemAdmin(), projectId)
        val userId = request.userId ?: throw AmyProjectRequestException("Choose a user to add.")
        this.service.addMember(projectId, groupId, userId, user.isSystemAdmin())

    }


    @DeleteMapping("/projects/{projectId}/groups/{groupId}/members/{membershipId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun removeMember(
        @PathVariable projectId: UUID,
        @PathVariable groupId: UUID,
        @PathVariable membershipId: UUID,
        @AuthenticationPrincipal user: MaiaUserDetails
    ) {

        this.projectAccessService.requireAdmin(user.userId, user.isSystemAdmin(), projectId)
        this.service.removeMember(projectId, groupId, membershipId, user.isSystemAdmin())

    }


    /** Name and email only; open to anyone who may administer a project. */
    @GetMapping("/users/search")
    fun searchUsers(@RequestParam q: String, @AuthenticationPrincipal user: MaiaUserDetails): List<UserMatch> {

        return this.service.searchUsers(user.userId, user.isSystemAdmin(), q)

    }


    /** Only view and administer can be chosen here; anything else (AMY_SYSADMIN included) is refused. */
    private fun authorityOf(value: String): GroupAuthority {

        return GroupAuthority.entries.firstOrNull { it.name == value.uppercase() }
            ?: throw AmyProjectRequestException("A group can only be given view or administer access to a project.")

    }


}
