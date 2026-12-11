package org.maiaframework.amy.project

import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.assertj.core.api.Assertions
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
import tools.jackson.databind.json.JsonMapper
import java.util.UUID


/** A project admin who is not a system admin edits and deletes a project from its settings page. */
class ProjectSettingsPlaywrightTest : AbstractPlaywrightTest() {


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

    private val mapper = JsonMapper.builder().build()


    @AfterEach
    fun signOut() {

        button("User menu").click()
        menuItem("Sign out").click()
        loginPage.assertOnPage()

    }


    private fun waitingColumns(project: String): String? =
        jdbc.queryForObject("select waiting_columns::text from amy.amy_project where id = ?::uuid", String::class.java, project)


    @Test
    fun `a project admin edits the details and the dashboard reflects them`() {

        val project = createProject("Editable")
        val admin = user("editor")
        join(admin, "AMY_PROJECT_ADMIN", project)

        signIn(admin)
        projectDashboardPage.assertOnPage()

        openSettings()
        projectSettingsPage.assertOnPage()
        projectSettingsPage.assertNameIs("Editable")
        projectSettingsPage.assertBoardIs("LA board")
        projectSettingsPage.assertTriageColumnIs("Triage")
        projectSettingsPage.assertBacklogColumnsAre("Feature Backlog", "Tech Backlog")
        projectSettingsPage.assertDoneColumnIs("Done")
        projectSettingsPage.assertIssuesInScope(64)

        projectSettingsPage.fillName("Edited name")
        projectSettingsPage.assertNoJqlTextBox()
        projectSettingsPage.chooseJiraFilter("bugs", "LA bugs")
        projectSettingsPage.assertIssuesInScope(19)
        projectSettingsPage.clickSave()
        projectSettingsPage.assertSaved()

        projectSettingsPage.clickBackToDashboard()
        projectDashboardPage.assertOnPage()
        projectDashboardPage.assertShowsProject("Edited name")

    }


    @Test
    fun `a project admin picks a Jira filter, sees it after reload, and clears it`() {

        val project = createProject("Filterable")
        val admin = user("filterer")
        join(admin, "AMY_PROJECT_ADMIN", project)

        signIn(admin)
        projectDashboardPage.assertOnPage()
        page.navigate(urlHelper.url("/projects/$project/settings"))
        projectSettingsPage.assertOnPage()
        projectSettingsPage.assertNoJiraFilter()
        projectSettingsPage.assertIssuesInScope(64)

        projectSettingsPage.chooseJiraFilter("bugs", "LA bugs")
        projectSettingsPage.assertIssuesInScope(19)
        projectSettingsPage.clickSave()
        projectSettingsPage.assertSaved()
        Assertions.assertThat(jdbc.queryForObject("select jira_filter_id from amy.amy_project where id = ?::uuid", String::class.java, project)).isEqualTo("10001")

        page.navigate(urlHelper.url("/projects/$project/settings"))
        projectSettingsPage.assertOnPage()
        projectSettingsPage.assertJiraFilterIs("LA bugs")
        projectSettingsPage.assertJiraFilterJql("project = LA AND issuetype = Bug ORDER BY created")
        projectSettingsPage.assertIssuesInScope(19)

        projectSettingsPage.clearJiraFilter()
        projectSettingsPage.assertNoJiraFilter()
        projectSettingsPage.assertIssuesInScope(64)
        projectSettingsPage.clickSave()
        projectSettingsPage.assertSaved()
        Assertions.assertThat(jdbc.queryForObject("select jira_filter_id from amy.amy_project where id = ?::uuid", String::class.java, project)).isNull()

        page.navigate(urlHelper.url("/projects/$project/settings"))
        projectSettingsPage.assertOnPage()
        projectSettingsPage.assertNoJiraFilter()

    }


    @Test
    fun `a viewer never sees the settings item and is shown no access at its address`() {

        val project = createProject("Viewed")
        val viewer = user("viewer")
        join(viewer, "AMY_PROJECT_VIEW", project)

        signIn(viewer)
        projectDashboardPage.assertOnPage()

        button("Main menu").click()
        menuItem("Projects").waitFor()
        assertThat(page.getByRole(com.microsoft.playwright.options.AriaRole.MENUITEM,
            com.microsoft.playwright.Page.GetByRoleOptions().setName("Project settings"))).hasCount(0)
        page.keyboard().press("Escape")

        page.navigate(urlHelper.url("/projects/$project/settings"))
        projectSettingsPage.assertOnPage()
        projectSettingsPage.assertNoAccess()

    }


    @Test
    fun `a project whose filter disappeared from Jira says so, and re-picking a filter brings the charts back`() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val created = send(
            "POST", "/api/amy/projects", session,
            """{"name":"Orphaned","jiraFilterId":"10002","boardId":1,"triageColumn":"Triage","backlogColumns":["Feature Backlog","Tech Backlog"],"doneColumn":"Done"}"""
        )
        Assertions.assertThat(created.response.status).isEqualTo(201)
        val project = mapper.readTree(created.response.contentAsString).path("id").asString()
        val admin = user("repicker")
        join(admin, "AMY_PROJECT_ADMIN", project)

        val original = fakeJira.site
        fakeJira.site = original.copy(filters = original.filters.filter { it.id != "10002" })
        try {
            signIn(admin)

            projectDashboardPage.assertLoadErrorShown("filter")
            projectDashboardPage.assertLoadErrorShown("re-pick")

            openSettings()
            projectSettingsPage.assertOnPage()
            projectSettingsPage.chooseJiraFilter("bugs", "LA bugs")
            projectSettingsPage.clickSave()
            projectSettingsPage.assertSaved()

            projectSettingsPage.clickBackToDashboard()
            projectDashboardPage.assertOnPage()
            projectDashboardPage.assertChartIsShown()
        } finally {
            fakeJira.site = original
            fakeJira.clearScripts()
        }

    }


    @Test
    fun `a stored column that has left the board is flagged and re-picking it saves`() {

        val project = createProject("Drifted")
        jdbc.update("update amy.amy_project set triage_column = 'Vanished' where id = ?::uuid", project)
        val admin = user("drifter")
        join(admin, "AMY_PROJECT_ADMIN", project)

        signIn(admin)
        projectDashboardPage.assertOnPage()
        page.navigate(urlHelper.url("/projects/$project/settings"))
        projectSettingsPage.assertOnPage()

        projectSettingsPage.assertTriageColumnFlaggedAsMissing("Vanished")

        projectSettingsPage.chooseTriageColumn("Triage")
        projectSettingsPage.clickSave()
        projectSettingsPage.assertSaved()

        Assertions.assertThat(jdbc.queryForObject("select triage_column from amy.amy_project where id = ?::uuid", String::class.java, project)).isEqualTo("Triage")

    }


    @Test
    fun `the settings page edits the roles with the create form's offered columns and messages`() {

        val project = createProject("Roles editable")
        val admin = user("roleseditor")
        join(admin, "AMY_PROJECT_ADMIN", project)

        signIn(admin)
        projectDashboardPage.assertOnPage()
        page.navigate(urlHelper.url("/projects/$project/settings"))
        projectSettingsPage.assertOnPage()
        projectSettingsPage.assertTriageColumnIs("Triage")
        projectSettingsPage.assertBacklogColumnsAre("Feature Backlog", "Tech Backlog")
        projectSettingsPage.assertDoneColumnIs("Done")
        projectSettingsPage.assertNoRolesViolation()
        projectSettingsPage.assertSaveEnabled(true)

        // A column taken by another role is not offered to this one
        projectSettingsPage.assertOffered("triageColumn", "Triage", "In Progress", "Ready for Release", "Cleanup")
        projectSettingsPage.assertOffered("backlogColumns", "Feature Backlog", "Tech Backlog", "In Progress", "Ready for Release", "Cleanup")

        // Done on a column that leaves columns after it
        projectSettingsPage.chooseDoneColumn("Cleanup")
        projectSettingsPage.assertRolesViolation("Done means Done: work needed after it should be raised as a new work item")
        projectSettingsPage.assertSaveEnabled(false)

        projectSettingsPage.chooseDoneColumn("Done")
        projectSettingsPage.assertNoRolesViolation()
        projectSettingsPage.chooseBacklogColumns("Tech Backlog")
        projectSettingsPage.assertSaveEnabled(true)
        projectSettingsPage.clickSave()
        projectSettingsPage.assertSaved()

        Assertions.assertThat(jdbc.queryForObject("select backlog_columns::text from amy.amy_project where id = ?::uuid", String::class.java, project)).isEqualTo("{\"Feature Backlog\"}")

    }


    @Test
    fun `the settings page marks Waiting columns from the Started columns only and a re-marked column loses its mark`() {

        val project = createProject("Waiting marks")
        val admin = user("waitingmarker")
        join(admin, "AMY_PROJECT_ADMIN", project)

        signIn(admin)
        projectDashboardPage.assertOnPage()
        page.navigate(urlHelper.url("/projects/$project/settings"))
        projectSettingsPage.assertOnPage()

        // Marking is optional, and only the Started columns are offered
        projectSettingsPage.assertWaitingColumnsAre()
        projectSettingsPage.assertSaveEnabled(true)
        projectSettingsPage.assertOffered("waitingColumns", "In Progress", "Ready for Release", "Cleanup")

        projectSettingsPage.chooseWaitingColumns("In Progress", "Cleanup")
        projectSettingsPage.assertWaitingColumnsAre("In Progress", "Cleanup")
        projectSettingsPage.clickSave()
        projectSettingsPage.assertSaved()
        Assertions.assertThat(waitingColumns(project)).isEqualTo("{\"In Progress\",Cleanup}")

        page.reload()
        projectSettingsPage.assertOnPage()
        projectSettingsPage.assertWaitingColumnsAre("In Progress", "Cleanup")

        // Re-marking a waiting column as a Backlog column takes it out of the Started columns and clears its mark
        projectSettingsPage.chooseBacklogColumns("In Progress")
        projectSettingsPage.assertWaitingColumnsAre("Cleanup")
        projectSettingsPage.assertOffered("waitingColumns", "Ready for Release", "Cleanup")
        projectSettingsPage.clickSave()
        projectSettingsPage.assertSaved()
        Assertions.assertThat(waitingColumns(project)).isEqualTo("{Cleanup}")

    }


    @Test
    fun `a Waiting column that left the board breaks neither the dashboard nor the settings Save`() {

        val project = createProject("Waiting gone")
        jdbc.update("update amy.amy_project set waiting_columns = '{Gone Waiting,In Progress}' where id = ?::uuid", project)
        val admin = user("waitinggone")
        join(admin, "AMY_PROJECT_ADMIN", project)

        signIn(admin)
        projectDashboardPage.assertOnPage()
        projectDashboardPage.assertChartIsShown()

        page.navigate(urlHelper.url("/projects/$project/settings"))
        projectSettingsPage.assertOnPage()
        projectSettingsPage.assertWaitingColumnsAre("In Progress")
        projectSettingsPage.assertSaveEnabled(true)
        projectSettingsPage.clickSave()
        projectSettingsPage.assertSaved()
        Assertions.assertThat(waitingColumns(project)).isEqualTo("{\"Gone Waiting\",\"In Progress\"}")

    }


    @Test
    fun `a Backlog column that left the board is named, Save waits for a re-pick, and the dashboard still shows its charts`() {

        val project = createProject("Drifted backlog")
        jdbc.update("update amy.amy_project set backlog_columns = '{Feature Backlog,Gone Backlog}' where id = ?::uuid", project)
        val admin = user("backlogdrifter")
        join(admin, "AMY_PROJECT_ADMIN", project)

        signIn(admin)
        // A lost Backlog column does not stop the charts
        projectDashboardPage.assertOnPage()
        projectDashboardPage.assertChartIsShown()

        page.navigate(urlHelper.url("/projects/$project/settings"))
        projectSettingsPage.assertOnPage()
        projectSettingsPage.assertColumnsMissingNotice("The Backlog column 'Gone Backlog' is no longer on the board.")
        projectSettingsPage.assertSaveEnabled(false)

    }


    @Test
    fun `a Done column that left the board is named and the dashboard gives the board changed message instead of charts`() {

        val project = createProject("Drifted done")
        jdbc.update("update amy.amy_project set done_column = 'Vanished Done' where id = ?::uuid", project)
        val admin = user("donedrifter")
        join(admin, "AMY_PROJECT_ADMIN", project)

        signIn(admin)
        projectDashboardPage.assertLoadErrorShown("board's columns have changed")
        projectDashboardPage.assertLoadErrorShown("re-pick the Triage, Backlog and Done columns")
        projectDashboardPage.assertNoChartIsShown()

        page.navigate(urlHelper.url("/projects/$project/settings"))
        projectSettingsPage.assertOnPage()
        projectSettingsPage.assertColumnsMissingNotice("The Done column 'Vanished Done' is no longer on the board.")
        projectSettingsPage.assertSaveEnabled(false)

        projectSettingsPage.chooseDoneColumn("Done")
        projectSettingsPage.assertSaveEnabled(true)
        projectSettingsPage.clickSave()
        projectSettingsPage.assertSaved()

        projectSettingsPage.clickBackToDashboard()
        projectDashboardPage.assertOnPage()
        projectDashboardPage.assertChartIsShown()

    }


    @Test
    fun `a column with statuses added after Done gives the board changed message and the settings page says why`() {

        val project = createProject("After done")
        val admin = user("afterdone")
        join(admin, "AMY_PROJECT_ADMIN", project)

        val original = fakeJira.site
        fakeJira.site = original.copy(boards = original.boards.map {
            if (it.id == 1L) it.copy(columns = it.columns + org.maiaframework.amy.jira.fake.FakeColumn("Shipped", listOf("10000"))) else it
        })
        try {
            signIn(admin)
            projectDashboardPage.assertLoadErrorShown("board's columns have changed")
            projectDashboardPage.assertNoChartIsShown()

            page.navigate(urlHelper.url("/projects/$project/settings"))
            projectSettingsPage.assertOnPage()
            projectSettingsPage.assertRolesViolation("Done means Done: work needed after it should be raised as a new work item")
            projectSettingsPage.assertSaveEnabled(false)
        } finally {
            fakeJira.site = original
        }

    }


    @Test
    fun `deleting asks for confirmation then removes the project and the groups linked only to it`() {

        val project = createProject("Doomed")
        val other = createProject("Survivor")
        val admin = user("deleter")
        join(admin, "AMY_PROJECT_ADMIN", project)
        val shared = join(admin, "AMY_PROJECT_VIEW", project)
        linkRepo.insert(GroupProjectLinkEntity.newInstance(amyProject = UUID.fromString(other), userGroup = shared))

        signIn(admin)
        projectsPage.assertOnPage()
        page.navigate(urlHelper.url("/projects/$project/settings"))
        projectSettingsPage.assertOnPage()

        projectSettingsPage.clickDeleteProject()
        projectSettingsPage.assertAsksToConfirmDelete()
        projectSettingsPage.cancelDelete()
        Assertions.assertThat(count("select count(*) from amy.amy_project where id = ?::uuid", project)).isEqualTo(1)

        projectSettingsPage.clickDeleteProject()
        projectSettingsPage.confirmDelete()

        // Back on a project page: the surviving project is the admin's only remaining one
        projectDashboardPage.assertOnPage()
        projectDashboardPage.assertShowsProject("Survivor")
        Assertions.assertThat(count("select count(*) from amy.amy_project where id = ?::uuid", project)).isZero()
        Assertions.assertThat(count("select count(*) from amy.user_group where id = ?::uuid", shared.toString())).isEqualTo(1)
        Assertions.assertThat(count("select count(*) from amy.group_project_link where amy_project_id = ?::uuid", project)).isZero()

    }


    private fun count(sql: String, arg: String): Int = jdbc.queryForObject(sql, Int::class.java, arg)!!


    private fun openSettings() {

        button("Main menu").click()
        menuItem("Project settings").click()

    }


    private fun signIn(email: String) {

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        loginPage.submitForm(email, PASSWORD)

    }


    private fun createProject(name: String): String {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val result = send(
            "POST", "/api/amy/projects", session,
            """{"name":"$name","boardId":1,"triageColumn":"Triage","backlogColumns":["Feature Backlog","Tech Backlog"],"doneColumn":"Done"}"""
        )
        Assertions.assertThat(result.response.status).isEqualTo(201)
        return mapper.readTree(result.response.contentAsString).path("id").asString()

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
