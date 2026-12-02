package org.maiaframework.amy.account

import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.maiaframework.amy.AbstractPlaywrightTest
import org.maiaframework.amy.user.UserEntity
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.contact.EmailAddress
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.crypto.password.PasswordEncoder
import java.util.UUID
import java.util.regex.Pattern


/** Forgotten password journeys: from the login page, and from the system admin's "Send reset link". */
class AccountForgotPasswordPlaywrightTest : AbstractPlaywrightTest() {


    @Autowired
    private lateinit var userRepo: UserRepo

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    @Autowired
    private lateinit var accountService: AccountService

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
    fun `a person who forgot their password follows the emailed link, sets a new one and signs in with it`() {

        val email = activeUser("pw.forgot.$suffix@amy.test")

        loginPage.navigateToMe()
        page.getByTestId("forgot-password-link").click()
        assertThat(page.locator("[data-page-id='forgot_password_page']")).isVisible()

        // An unknown address gets the same reply and no email
        page.locator("#email").fill("pw.nobody.$suffix@amy.test")
        button("Send link").click()
        assertThat(page.getByTestId("forgot-password-reply")).hasText("If that address has an account, we've sent a link")
        this.accountService.awaitQueuedEmails()
        org.assertj.core.api.Assertions.assertThat(latestEmailTo("pw.nobody.$suffix@amy.test")).isNull()

        page.navigate(urlHelper.url("/forgot-password"))
        page.locator("#email").fill(email)
        button("Send link").click()
        assertThat(page.getByTestId("forgot-password-reply")).hasText("If that address has an account, we've sent a link")
        this.accountService.awaitQueuedEmails()

        val token = tokenEmailedTo(email)
        page.navigate(urlHelper.url("/set-password?token=$token"))
        assertThat(page.locator("[data-page-id='set_password_page']")).isVisible()
        assertThat(page.locator("#email")).hasValue(email)
        page.locator("#password").fill("my brand new password")
        page.locator("#confirmation").fill("my brand new password")
        button("Set password").click()

        loginPage.assertOnPage()
        assertThat(page.getByTestId("password-set")).containsText("Password set, please sign in")

        // The old password no longer works; the new one does
        loginPage.submitForm(email, PASSWORD)
        loginPage.assertBadCredentialsMessageShown()
        loginPage.submitForm(email, "my brand new password")
        projectsPage.assertOnPage()

        // The link is used up
        page.navigate(urlHelper.url("/set-password?token=$token"))
        assertThat(page.getByTestId("invalid-link")).isVisible()

    }


    @Test
    fun `a reset ends the person's other open session`() {

        val email = activeUser("pw.sessions.$suffix@amy.test")

        val otherPage = page.context().browser().newContext().newPage()
        val otherLogin = org.maiaframework.amy.testing.pages.LoginPage(otherPage, urlHelper)
        val otherProjects = org.maiaframework.amy.testing.pages.ProjectsPage(otherPage, urlHelper)
        otherLogin.navigateToMe()
        otherLogin.submitForm(email, PASSWORD)
        otherProjects.assertOnPage()

        page.navigate(urlHelper.url("/forgot-password"))
        page.locator("#email").fill(email)
        button("Send link").click()
        assertThat(page.getByTestId("forgot-password-reply")).isVisible()
        this.accountService.awaitQueuedEmails()
        page.navigate(urlHelper.url("/set-password?token=${tokenEmailedTo(email)}"))
        page.locator("#password").fill("my brand new password")
        page.locator("#confirmation").fill("my brand new password")
        button("Set password").click()
        loginPage.assertOnPage()

        otherPage.reload()
        otherLogin.assertOnPage()

    }


    @Test
    fun `a system admin sends a reset link from the Users screen`() {

        val email = activeUser("pw.adminreset.$suffix@amy.test")

        loginPage.navigateToMe()
        `sign in as the system admin`()
        projectsPage.assertOnPage()
        page.navigate(urlHelper.url("/user-blotter"))

        val row = page.locator(".ag-row:has(.ag-cell[col-id='emailAddress']:text-is('$email'))").first()
        assertThat(page.getByTestId("send-reset")).isHidden()
        row.locator(".ag-cell[col-id='name']").click()
        page.getByTestId("send-reset").click()
        assertThat(page.getByTestId("user-action-message")).containsText("Reset link sent")
        org.assertj.core.api.Assertions.assertThat(latestEmailTo(email)!!.subject).isEqualTo("Reset your amy password")
        assertThat(row).containsText(Pattern.compile("active", Pattern.CASE_INSENSITIVE))

    }


    private fun activeUser(email: String): String {

        this.userRepo.insert(
            UserEntity.newInstance(
                authorities = emptyList(),
                emailAddress = EmailAddress(email),
                encryptedPassword = this.passwordEncoder.encode(PASSWORD),
                inviteExpiresTimestamp = null,
                name = "Pat Forgetful",
                state = UserState.ACTIVE
            )
        )
        return email

    }


    private companion object {

        const val PASSWORD = "a-playwright-password-123"

    }


}
