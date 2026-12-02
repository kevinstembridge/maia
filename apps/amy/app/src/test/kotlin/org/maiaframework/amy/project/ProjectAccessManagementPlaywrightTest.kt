package org.maiaframework.amy.project

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import com.microsoft.playwright.options.AriaRole
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.maiaframework.amy.AbstractPlaywrightTest
import org.maiaframework.amy.user.UserEntity
import org.maiaframework.amy.user.UserGroupEntity
import org.maiaframework.amy.user.UserGroupMembershipEntity
import org.maiaframework.amy.user.UserGroupMembershipRepo
import org.maiaframework.amy.user.UserGroupRepo
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.auth.Authority
import org.maiaframework.domain.contact.EmailAddress
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.crypto.password.PasswordEncoder
import tools.jackson.databind.json.JsonMapper
import java.util.UUID


/** A project admin who is not a system admin manages who can use the project from its settings page. */
class ProjectAccessManagementPlaywrightTest : AbstractPlaywrightTest() {


    @Autowired
    private lateinit var userRepo: UserRepo

    @Autowired
    private lateinit var userGroupRepo: UserGroupRepo

    @Autowired
    private lateinit var membershipRepo: UserGroupMembershipRepo

    @Autowired
    private lateinit var linkRepo: GroupProjectLinkRepo

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    private val mapper = JsonMapper.builder().build()


    @AfterEach
    fun signOut() {

        button("User menu").click()
        menuItem("Sign out").click()
        loginPage.assertOnPage()

    }


    @Test
    fun `a project admin adds a viewer who then sees the dashboard but no Project settings item`() {

        `allowlist only`("LA")
        val project = createProject("Shared dashboard")
        val lead = user("Lead Person")
        val viewerName = "Vera Viewer ${UUID.randomUUID().toString().take(6)}"
        val viewer = user(viewerName)
        join(lead.email, "AMY_PROJECT_ADMIN", project)

        signIn(lead.email)
        projectDashboardPage.assertOnPage()
        button("Main menu").click()
        menuItem("Project settings").click()
        projectSettingsPage.assertOnPage()

        projectSettingsPage.createGroup("Readers $viewerName")
        projectSettingsPage.searchAndAddUser("Readers $viewerName", viewerName.take(14), viewerName)
        projectSettingsPage.assertMember("Readers $viewerName", viewerName)
        signOut()

        signIn(viewer.email)
        projectDashboardPage.assertOnPage()
        projectDashboardPage.assertShowsProject("Shared dashboard")

        button("Main menu").click()
        menuItem("Projects").waitFor()
        assertThat(page.getByRole(AriaRole.MENUITEM, Page.GetByRoleOptions().setName("Project settings"))).hasCount(0)
        page.keyboard().press("Escape")

    }


    @Test
    fun `removing the last administrator is refused with an explanation, and allowed once another admin exists`() {

        `allowlist only`("LA")
        val project = createProject("Orphan guard")
        val lead = user("Only Admin")
        val groupId = join(lead.email, "AMY_PROJECT_ADMIN", project)
        val groupName = userGroupRepo.findByPrimaryKey(groupId).name
        // The creating system admin's own admin group would otherwise count as another administrator
        linkRepo.findByAmyProject(UUID.fromString(project)).map { it.userGroup }.filter { it != groupId }
            .forEach { g -> membershipRepo.findByUserGroup(g).forEach { membershipRepo.deleteByPrimaryKey(it.id) } }
        val second = user("Second Admin ${UUID.randomUUID().toString().take(6)}")

        signIn(lead.email)
        projectDashboardPage.assertOnPage()
        page.navigate(urlHelper.url("/projects/$project/settings"))
        projectSettingsPage.assertOnPage()

        projectSettingsPage.removeMember(groupName, "Only Admin")
        projectSettingsPage.assertAccessError("Add another administrator first")
        projectSettingsPage.assertMember(groupName, "Only Admin")

        projectSettingsPage.setGroupAuthority(groupName, "Can view")
        projectSettingsPage.assertAccessError("without an administrator")

        projectSettingsPage.searchAndAddUser(groupName, second.name.take(14), second.name)
        projectSettingsPage.assertMember(groupName, second.name)
        projectSettingsPage.removeMember(groupName, "Only Admin")

        // The signed-in user removed their own access, so the page now shows no access
        page.navigate(urlHelper.url("/projects/$project/settings"))
        projectSettingsPage.assertNoAccess()
        assertEquals(listOf(second.id), membershipRepo.findByUserGroup(groupId).map { it.user })

    }


    @Test
    fun `a group shared with another project is read-only for a project admin`() {

        `allowlist only`("LA")
        val project = createProject("Has shared")
        val other = createProject("Other team")
        val lead = user("Shared Lead")
        join(lead.email, "AMY_PROJECT_ADMIN", project)
        val shared = UserGroupEntity.newInstance(authorities = listOf(Authority("AMY_PROJECT_VIEW")), description = "shared", name = "Everyone ${UUID.randomUUID()}")
        userGroupRepo.insert(shared)
        linkRepo.insert(GroupProjectLinkEntity.newInstance(amyProject = UUID.fromString(project), userGroup = shared.id))
        linkRepo.insert(GroupProjectLinkEntity.newInstance(amyProject = UUID.fromString(other), userGroup = shared.id))

        signIn(lead.email)
        projectDashboardPage.assertOnPage()
        page.navigate(urlHelper.url("/projects/$project/settings"))
        projectSettingsPage.assertOnPage()

        projectSettingsPage.assertGroupIsManagedBySystemAdmin(shared.name)

    }


    private class Person(val email: String, val name: String, val id: UUID)


    private fun signIn(email: String) {

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        loginPage.submitForm(email, PASSWORD)

    }


    private fun createProject(name: String): String {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val result = send(
            "POST", "/api/amy/projects", session,
            """{"name":"$name","jiraProjectKeys":["LA"],"jql":null,"boardId":1,"startColumn":"In Progress","doneColumn":"Done"}"""
        )
        assertEquals(201, result.response.status)
        return mapper.readTree(result.response.contentAsString).path("id").asString()

    }


    private fun user(name: String): Person {

        val email = "${name.replace(' ', '.')}-${UUID.randomUUID().toString().take(6)}@amy.test".lowercase()
        val entity = UserEntity.newInstance(
            authorities = listOf(),
            emailAddress = EmailAddress(email),
            inviteExpiresTimestamp = null,
            encryptedPassword = passwordEncoder.encode(PASSWORD),
            name = name,
            state = UserState.ACTIVE
        )
        userRepo.insert(entity)
        return Person(email, name, entity.id)

    }


    private fun join(email: String, authority: String, projectId: String): UUID {

        val group = UserGroupEntity.newInstance(
            authorities = listOf(Authority(authority)),
            description = "$authority on $projectId",
            name = "group ${UUID.randomUUID()}"
        )
        userGroupRepo.insert(group)
        linkRepo.insert(GroupProjectLinkEntity.newInstance(amyProject = UUID.fromString(projectId), userGroup = group.id))
        membershipRepo.insert(UserGroupMembershipEntity.newInstance(user = userRepo.findOneOrNullByEmailAddress(EmailAddress(email))!!.id, userGroup = group.id))
        return group.id

    }


    companion object {

        const val PASSWORD = "a-playwright-password-123"

    }


}
