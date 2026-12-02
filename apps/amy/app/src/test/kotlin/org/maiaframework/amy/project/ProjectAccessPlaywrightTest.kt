package org.maiaframework.amy.project

import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import com.microsoft.playwright.options.AriaRole
import org.junit.jupiter.api.AfterEach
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


/** A user who is not a system admin uses amy through the groups linked to projects. */
class ProjectAccessPlaywrightTest : AbstractPlaywrightTest() {


    @Autowired
    private lateinit var userRepo: UserRepo

    @Autowired
    private lateinit var userGroupRepo: UserGroupRepo

    @Autowired
    private lateinit var membershipRepo: UserGroupMembershipRepo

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
    fun `a user with no group sees the friendly page and can create a project of their own`() {

        `allowlist only`("LA")
        val email = user("newcomer")

        signIn(email)
        projectsPage.assertOnPage()
        projectsPage.assertShowsFriendlyEmptyPage()

        projectsPage.clickNewProject()
        projectCreatePage.apply {
            assertOnPage()
            fillName("Newcomer project")
            chooseJiraProject("LA")
            chooseBoard("LA board")
            chooseDoneColumn("Done")
            clickSave()
        }

        projectDashboardPage.assertOnPage()
        projectDashboardPage.assertShowsProject("Newcomer project")

    }


    @Test
    fun `the projects page lists only reachable projects and flags the ones the user may administer`() {

        `allowlist only`("LA")
        val one = createProject("Reachable admin")
        val two = createProject("Reachable view")
        createProject("Hidden")
        val email = user("member")
        join(email, "AMY_PROJECT_ADMIN", one)
        join(email, "AMY_PROJECT_VIEW", two)

        signIn(email)
        page.waitForURL("**/projects")

        projectsPage.assertListsProjects(2)
        projectsPage.assertListsProject("Reachable admin", true)
        projectsPage.assertListsProject("Reachable view", false)

        // My permissions: no system authority, and per project view or administer
        button("User menu").click()
        menuItem("My permissions").click()
        val permissions = page.getByTestId("my-permissions")
        assertThat(permissions).containsText("Reachable admin")
        assertThat(permissions).containsText("Reachable view")
        assertThat(permissions.locator("[data-project-access]", com.microsoft.playwright.Locator.LocatorOptions().setHasText("Reachable admin")))
            .hasAttribute("data-project-access", "administer")
        assertThat(permissions.locator("[data-project-access]", com.microsoft.playwright.Locator.LocatorOptions().setHasText("Reachable view")))
            .hasAttribute("data-project-access", "view")
        assertThat(permissions).not().containsText("Hidden")
        page.getByRole(AriaRole.BUTTON, com.microsoft.playwright.Page.GetByRoleOptions().setName("Close")).click()

        // An inaccessible project's address shows the no access page, the same as one that does not exist
        val hidden = createdProjects.getValue("Hidden")
        page.navigate(urlHelper.url("/projects/$hidden"))
        projectDashboardPage.assertNoAccess()

    }


    @Test
    fun `a user with exactly one project goes straight to it`() {

        `allowlist only`("LA")
        val only = createProject("Only one")
        val email = user("single")
        join(email, "AMY_PROJECT_VIEW", only)

        signIn(email)

        projectDashboardPage.assertOnPage()
        projectDashboardPage.assertShowsProject("Only one")

    }


    private val createdProjects = mutableMapOf<String, String>()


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
        org.assertj.core.api.Assertions.assertThat(result.response.status).isEqualTo(201)
        val id = mapper.readTree(result.response.contentAsString).path("id").asString()
        createdProjects[name] = id
        return id

    }


    private fun user(name: String): String {

        val email = "$name-${UUID.randomUUID().toString().take(6)}@amy.test"
        userRepo.insert(
            UserEntity.newInstance(
                authorities = listOf(),
                emailAddress = EmailAddress(email),
                inviteExpiresTimestamp = null,
                encryptedPassword = passwordEncoder.encode(PASSWORD),
                name = name,
                state = UserState.ACTIVE
            )
        )
        return email

    }


    private fun join(email: String, authority: String, projectId: String) {

        val group = UserGroupEntity.newInstance(
            authorities = listOf(Authority(authority)),
            description = "$authority on $projectId",
            name = "group ${UUID.randomUUID()}"
        )
        userGroupRepo.insert(group)
        jdbcInsertLink(projectId, group.id)
        membershipRepo.insert(UserGroupMembershipEntity.newInstance(user = userRepo.findOneOrNullByEmailAddress(EmailAddress(email))!!.id, userGroup = group.id))

    }


    @Autowired
    private lateinit var linkRepo: GroupProjectLinkRepo


    private fun jdbcInsertLink(projectId: String, groupId: UUID) {

        linkRepo.insert(GroupProjectLinkEntity.newInstance(amyProject = UUID.fromString(projectId), userGroup = groupId))

    }


    companion object {

        const val PASSWORD = "a-playwright-password-123"

    }


}
