package org.maiaframework.amy.account

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import com.microsoft.playwright.options.AriaRole
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.maiaframework.amy.AbstractPlaywrightTest
import org.maiaframework.amy.testing.pages.LoginPage
import org.maiaframework.amy.testing.pages.ProjectsPage
import org.maiaframework.amy.user.UserEntity
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.contact.EmailAddress
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.crypto.password.PasswordEncoder
import java.util.UUID
import java.util.regex.Pattern


/** Deactivation from the Users screen: the person's open session loses access, they cannot sign in again, and the last administrator is protected. */
class AccountDeactivationPlaywrightTest : AbstractPlaywrightTest() {


    @Autowired
    private lateinit var userRepo: UserRepo

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    private val suffix = UUID.randomUUID().toString().take(8)


    @AfterEach
    fun signOutIfSignedIn() {

        page.navigate(urlHelper.url("/projects"))
        if (button("User menu").isVisible) {
            button("User menu").click()
            menuItem("Sign out").click()
        }

    }


    @Test
    fun `a system admin deactivates a user whose open session then loses access and who cannot sign in again`() {

        val leaver = activeUser("pw.leaver.$suffix@amy.test", "Pat Leaver")

        // The leaver is signed in in a browser of their own
        val leaverPage = page.context().browser().newContext().newPage()
        val leaverLogin = LoginPage(leaverPage, urlHelper)
        val leaverProjects = ProjectsPage(leaverPage, urlHelper)
        leaverLogin.navigateToMe()
        leaverLogin.submitForm(leaver, PASSWORD)
        leaverProjects.assertOnPage()

        loginPage.navigateToMe()
        `sign in as the system admin`()
        projectsPage.assertOnPage()
        page.navigate(urlHelper.url("/user-blotter"))
        assertThat(page.locator("[data-page-id='user_blotter']")).isVisible()

        val row = page.locator(".ag-row:has(.ag-cell[col-id='emailAddress']:text-is('$leaver'))").first()
        assertThat(page.getByTestId("deactivate-user")).isHidden()
        row.locator(".ag-cell[col-id='name']").click()

        // Deactivate asks first; cancelling changes nothing
        page.getByTestId("deactivate-user").click()
        page.getByTestId("cancel-deactivate").click()
        assertThat(page.getByTestId("deactivate-confirmation")).isHidden()
        page.getByTestId("deactivate-user").click()
        page.getByTestId("confirm-deactivate").click()
        assertThat(page.getByTestId("user-action-message")).containsText("User deactivated")
        assertThat(row).containsText(Pattern.compile("deactivated", Pattern.CASE_INSENSITIVE))

        // Their open session is refused on its next request...
        leaverPage.reload()
        leaverLogin.assertOnPage()

        // ...and they cannot sign in again
        leaverLogin.submitForm(leaver, PASSWORD)
        assertThat(leaverPage.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("User menu"))).isHidden()
        leaverLogin.assertOnPage()

    }


    @Test
    fun `deactivating the only administrator of a project is refused with the last-admin explanation`() {

        `allowlist only`("LA")
        val admin = activeUser("pw.sole.$suffix@amy.test", "Sole Admin")
        val session = signedIn(admin, PASSWORD)
        val created = send(
            "POST", "/api/amy/projects", session,
            """{"name":"Deactivation journey $suffix","jiraProjectKeys":["LA"],"jql":null,"boardId":1,"startColumn":"In Progress","doneColumn":"Done"}"""
        )
        org.assertj.core.api.Assertions.assertThat(created.response.status).isEqualTo(201)

        loginPage.navigateToMe()
        `sign in as the system admin`()
        projectsPage.assertOnPage()
        page.navigate(urlHelper.url("/user-blotter"))

        page.locator(".ag-row:has(.ag-cell[col-id='emailAddress']:text-is('$admin'))").first().locator(".ag-cell[col-id='name']").click()
        page.getByTestId("deactivate-user").click()
        page.getByTestId("confirm-deactivate").click()

        assertThat(page.getByTestId("user-action-error")).containsText("Add another administrator first")
        org.assertj.core.api.Assertions.assertThat(this.userRepo.findOneByEmailAddress(EmailAddress(admin)).state).isEqualTo(UserState.ACTIVE)

    }


    private fun activeUser(email: String, name: String): String {

        this.userRepo.insert(
            UserEntity.newInstance(
                authorities = emptyList(),
                emailAddress = EmailAddress(email),
                encryptedPassword = this.passwordEncoder.encode(PASSWORD),
                inviteExpiresTimestamp = null,
                name = name,
                state = UserState.ACTIVE
            )
        )
        return email

    }


    private companion object {

        const val PASSWORD = "a-playwright-password-123"

    }


}
