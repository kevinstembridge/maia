package org.maiaframework.amy.project

import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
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
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.crypto.password.PasswordEncoder
import java.util.UUID
import tools.jackson.databind.json.JsonMapper


/** The Project selector in the site header shows the Selected project and switches it. */
class ProjectSelectorPlaywrightTest : AbstractPlaywrightTest() {


    private val mapper = JsonMapper.builder().build()

    private val projectIds = mutableMapOf<String, String>()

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

    @Autowired
    private lateinit var jdbc: JdbcTemplate


    @AfterEach
    fun signOut() {

        button("User menu").click()
        menuItem("Sign out").click()
        loginPage.assertOnPage()

    }


    @Test
    fun `the selector is absent on the login page, and prompts for a project when none is open`() {

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        assertThat(selector()).hasCount(0)

        createProject("Zulu")
        createProject("Alpha")
        loginPage.submitForm(ADMIN_EMAIL, ADMIN_PASSWORD)

        projectsPage.assertOnPage()
        assertThat(selector()).containsText("Select project")
        assertThat(selector()).containsText("edit")

    }


    @Test
    fun `deep links select the project, and the dropdown lists projects by name with the selected one marked`() {

        createProject("Zulu")
        createProject("Alpha")
        createProject("Mike")
        signInAt("/projects/${projectIds.getValue("Mike")}")

        projectDashboardPage.assertOnPage()
        assertThat(selector()).containsText("Mike")
        assertThat(selector()).containsText("edit")

        selector().click()
        assertThat(items()).containsText(arrayOf("Alpha", "Mike", "Zulu"))
        assertThat(items().nth(1)).hasAttribute("data-selected", "true")
        assertThat(items().nth(0)).hasAttribute("data-selected", "false")
        page.keyboard().press("Escape")

        // The settings page of another project selects that one
        page.navigate(urlHelper.url("/projects/${projectIds.getValue("Zulu")}/settings"))
        assertThat(selector()).containsText("Zulu")
        assertThat(menuTrigger("Main menu")).isVisible()

    }


    @Test
    fun `choosing a project navigates to its dashboard from settings and from an admin page`() {

        createProject("Alpha")
        createProject("Beta")
        signInAt("/projects/${projectIds.getValue("Alpha")}/settings")
        assertThat(selector()).containsText("Alpha")

        choose("Beta")
        page.waitForURL("**/projects/${projectIds.getValue("Beta")}")
        projectDashboardPage.assertOnPage()
        assertThat(selector()).containsText("Beta")

        // An admin page belongs to no project: the selection stays, and choosing navigates away
        button("Main menu").click()
        menuItem("Users").click()
        page.waitForURL("**/user-blotter")
        assertThat(selector()).containsText("Beta")
        choose("Alpha")
        page.waitForURL("**/projects/${projectIds.getValue("Alpha")}")
        assertThat(selector()).containsText("Alpha")

    }


    @Test
    fun `Project settings in the main menu follows the selected project`() {

        createProject("Alpha")
        createProject("Beta")
        signInAt("/projects")
        projectsPage.assertOnPage()

        button("Main menu").click()
        assertThat(menuItem("Project settings")).hasCount(0)
        page.keyboard().press("Escape")

        choose("Beta")
        page.waitForURL("**/projects/${projectIds.getValue("Beta")}")
        button("Main menu").click()
        menuItem("Project settings").click()
        page.waitForURL("**/projects/${projectIds.getValue("Beta")}/settings")

    }


    @Test
    fun `the selection stays on pages of no project, and a reload there forgets it without storing anything`() {

        createProject("Alpha")
        createProject("Beta")
        signInAt("/projects/${projectIds.getValue("Beta")}")
        assertThat(selector()).containsText("Beta")

        button("Main menu").click()
        menuItem("Projects").click()
        page.waitForURL("**/projects")
        projectsPage.assertOnPage()
        assertThat(selector()).containsText("Beta")
        button("Main menu").click()
        assertThat(menuItem("Project settings")).isVisible()
        menuItem("Properties").click()
        page.waitForURL("**/properties")
        assertThat(selector()).containsText("Beta")

        page.reload()
        assertThat(selector()).containsText("Select project")
        org.assertj.core.api.Assertions.assertThat(page.evaluate("localStorage.length + sessionStorage.length")).isEqualTo(0)

    }


    @Test
    fun `with no projects the dropdown says so, and New project goes to the creation page`() {

        signInAt("/projects")
        projectsPage.assertOnPage()

        selector().click()
        assertThat(items()).hasCount(0)
        assertThat(menuItem("No projects")).isDisabled()
        assertThat(menuItem("New project...")).isEnabled()
        menuItem("New project...").click()

        page.waitForURL("**/projects/new")
        projectCreatePage.assertOnPage()

    }


    @Test
    fun `signing out clears the selection and the list for the next user`() {

        createProject("Alpha")
        createProject("Beta")
        createProject("Gamma")
        val email = user("member")
        join(email, "AMY_PROJECT_VIEW", projectIds.getValue("Beta"))
        join(email, "AMY_PROJECT_VIEW", projectIds.getValue("Gamma"))

        signInAt("/projects/${projectIds.getValue("Alpha")}")
        assertThat(selector()).containsText("Alpha")

        button("User menu").click()
        menuItem("Sign out").click()
        loginPage.assertOnPage()
        loginPage.submitForm(email, PASSWORD)

        projectsPage.assertOnPage()
        assertThat(selector()).containsText("Select project")
        selector().click()
        assertThat(items()).containsText(arrayOf("Beta", "Gamma"))
        page.keyboard().press("Escape")

    }


    @Test
    fun `a project created from the selector shows up selected without a reload`() {

        createProject("Alpha")
        signInAt("/projects/${projectIds.getValue("Alpha")}")
        assertThat(selector()).containsText("Alpha")

        selector().click()
        assertThat(menuItem("No projects")).hasCount(0)
        menuItem("New project...").click()

        projectCreatePage.apply {
            assertOnPage()
            fillName("Bravo")
            chooseBoard("LA board")
            chooseDoneColumn("Done")
            clickSave()
        }

        projectDashboardPage.assertOnPage()
        assertThat(selector()).containsText("Bravo")
        selector().click()
        assertThat(items()).containsText(arrayOf("Alpha", "Bravo"))
        assertThat(items().nth(1)).hasAttribute("data-selected", "true")
        page.keyboard().press("Escape")

    }


    @Test
    fun `a selected project that drops out of the reloaded list is cleared`() {

        createProject("Alpha")
        createProject("Beta")
        createProject("Hidden")
        val email = user("member")
        join(email, "AMY_PROJECT_VIEW", projectIds.getValue("Alpha"))
        join(email, "AMY_PROJECT_VIEW", projectIds.getValue("Beta"))

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        loginPage.submitForm(email, PASSWORD)
        projectsPage.assertOnPage()
        choose("Alpha")
        page.waitForURL("**/projects/${projectIds.getValue("Alpha")}")
        assertThat(selector()).containsText("Alpha")

        // Access to Alpha is removed. Opening a project the list does not know makes the app reload the list.
        jdbc.update("delete from amy.group_project_link where amy_project_id = ?::uuid", projectIds.getValue("Alpha"))
        page.evaluate(
            "() => { history.pushState({}, '', '/projects/${projectIds.getValue("Hidden")}'); " +
                "dispatchEvent(new PopStateEvent('popstate')); }"
        )

        assertThat(selector()).containsText("Select project")
        selector().click()
        assertThat(items()).containsText(arrayOf("Beta"))
        assertThat(items().nth(0)).hasAttribute("data-selected", "false")
        page.keyboard().press("Escape")

    }


    private fun user(name: String): String {

        val email = "$name-${UUID.randomUUID().toString().take(6)}@amy.test"
        userRepo.insert(
            UserEntity.newInstance(
                authorities = listOf(),
                emailAddress = EmailAddress(email),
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
        linkRepo.insert(GroupProjectLinkEntity.newInstance(amyProject = UUID.fromString(projectId), userGroup = group.id))
        membershipRepo.insert(
            UserGroupMembershipEntity.newInstance(
                user = userRepo.findOneOrNullByEmailAddress(EmailAddress(email))!!.id, userGroup = group.id
            )
        )

    }


    private fun selector() = page.getByTestId("project-selector")


    private fun items() = page.getByTestId("project-selector-item")


    private fun menuTrigger(label: String) = button(label)


    private fun choose(name: String) {

        selector().click()
        items().filter(com.microsoft.playwright.Locator.FilterOptions().setHasText(name)).click()

    }


    private fun signInAt(path: String) {

        page.navigate(urlHelper.url(path))
        loginPage.assertOnPage()
        loginPage.submitForm(ADMIN_EMAIL, ADMIN_PASSWORD)
        page.waitForURL("**$path")

    }


    private fun createProject(name: String) {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val result = send(
            "POST", "/api/amy/projects", session,
            """{"name":"$name","boardId":1,"startColumn":"In Progress","doneColumn":"Done"}"""
        )
        org.assertj.core.api.Assertions.assertThat(result.response.status).isEqualTo(201)
        projectIds[name] = mapper.readTree(result.response.contentAsString).path("id").asString()

    }


    companion object {

        const val PASSWORD = "a-playwright-password-123"

    }


}
