package org.maiaframework.amy.project

import com.microsoft.playwright.Locator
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


/** The system admin's Admin screens: add a membership and a link, and meet the last-admin rule; edit a shared group. */
class AdminAccessPlaywrightTest : AbstractPlaywrightTest() {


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
    fun `a system admin adds a membership and a link from the Admin screens and meets the last-admin refusal`() {

        `allowlist only`("LA")
        val project = createProject("Admin screens")
        val adminGroup = this.userGroupRepo.findByPrimaryKey(this.linkRepo.findByAmyProject(UUID.fromString(project)).single().userGroup).name
        val loose = group("Loose group")
        val newbie = user("Nina Newbie")

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        `sign in as the system admin`()
        projectsPage.assertOnPage()

        // Add a user to a group that no project owns
        button("Main menu").click()
        menuItem("Group memberships").click()
        assertThat(page.locator("[data-page-id='user_group_membership_blotter']")).isVisible()
        page.getByRole(AriaRole.LINK, Page.GetByRoleOptions().setName("Add")).click()
        assertThat(page.locator("[data-page-id='user_group_membership_create']")).isVisible()
        page.locator("#group").selectOption(loose)
        page.locator("#user-search").fill("Nina")
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Choose Nina Newbie")).click()
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Submit")).click()
        assertThat(page.locator("[data-page-id='user_group_membership_blotter']")).isVisible()
        assertThat(rowFor("userGroupName", loose)).isVisible()
        assertEquals(1, membershipRepo.findByUserGroup(userGroupRepo.findOneOrNullByName(loose)!!.id).count { it.user == newbie })

        // Link that group to the project
        button("Main menu").click()
        menuItem("Project links").click()
        assertThat(page.locator("[data-page-id='group_project_link_blotter']")).isVisible()
        page.getByRole(AriaRole.LINK, Page.GetByRoleOptions().setName("Add")).click()
        assertThat(page.locator("[data-page-id='group_project_link_create']")).isVisible()
        page.locator("#group").selectOption(loose)
        page.locator("#project").selectOption(com.microsoft.playwright.options.SelectOption().setLabel("Admin screens"))
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Submit")).click()
        assertThat(page.locator("[data-page-id='group_project_link_blotter']")).isVisible()
        assertThat(rowFor("userGroupName", loose)).isVisible()

        // Deleting the only administrator's membership is refused, with the explanation
        button("Main menu").click()
        menuItem("Group memberships").click()
        assertThat(rowFor("userGroupName", adminGroup)).isVisible()
        page.evaluate("document.querySelector('.ag-grid-viewport').scrollLeft = 99999")
        val deleteCell = rowFor("userGroupName", adminGroup).locator(".ag-cell[col-id='delete']")
        deleteCell.waitFor()
        deleteCell.scrollIntoViewIfNeeded()
        deleteCell.click()
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Yes")).click()
        assertThat(page.locator("[role='alert']")).containsText("Add another administrator first")
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Cancel")).click()
        assertEquals(1, membershipRepo.findByUserGroup(userGroupRepo.findOneOrNullByName(adminGroup)!!.id).size)

    }


    @Test
    fun `a system admin edits a group shared between projects from a project's settings`() {

        `allowlist only`("LA")
        val project = createProject("Shared edit")
        val other = createProject("Shared edit other")
        val shared = UserGroupEntity.newInstance(authorities = listOf(Authority("AMY_PROJECT_VIEW")), description = "shared", name = "Shared ${UUID.randomUUID()}")
        userGroupRepo.insert(shared)
        listOf(project, other).forEach { linkRepo.insert(GroupProjectLinkEntity.newInstance(amyProject = UUID.fromString(it), userGroup = shared.id)) }
        val someone = "Sam Shared ${UUID.randomUUID().toString().take(6)}"
        user(someone)

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        `sign in as the system admin`()
        projectsPage.assertOnPage()
        page.navigate(urlHelper.url("/projects/$project/settings"))
        projectSettingsPage.assertOnPage()

        projectSettingsPage.searchAndAddUser(shared.name, someone.take(14), someone)
        projectSettingsPage.assertMember(shared.name, someone)

    }


    private fun rowFor(columnId: String, text: String): Locator {

        return page.locator(".ag-row:has(.ag-cell[col-id='$columnId']:text-is('$text'))").first()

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


    private fun user(name: String): UUID {

        val entity = UserEntity.newInstance(
            authorities = listOf(),
            emailAddress = EmailAddress("${name.replace(' ', '.')}-${UUID.randomUUID().toString().take(6)}@amy.test".lowercase()),
            inviteExpiresTimestamp = null,
            encryptedPassword = passwordEncoder.encode("a-playwright-password-123"),
            name = name,
            state = UserState.ACTIVE
        )
        userRepo.insert(entity)
        return entity.id

    }


    private fun group(name: String): String {

        val group = UserGroupEntity.newInstance(authorities = listOf(Authority("AMY_PROJECT_VIEW")), description = name, name = "$name ${UUID.randomUUID().toString().take(6)}")
        userGroupRepo.insert(group)
        return group.name

    }


}
