package org.maiaframework.amy.account

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import com.microsoft.playwright.options.AriaRole
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.maiaframework.amy.AbstractPlaywrightTest
import java.util.UUID
import java.util.regex.Pattern


/** The invite journey: a system admin invites a person, who follows the emailed link, sets a password and signs in. */
class AccountInvitePlaywrightTest : AbstractPlaywrightTest() {


    @org.springframework.beans.factory.annotation.Autowired
    private lateinit var jdbcTemplate: org.springframework.jdbc.core.JdbcTemplate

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
    fun `a system admin invites a person who follows the emailed link, sets a password and signs in`() {

        val email = "pw.joiner.$suffix@amy.test"

        loginPage.navigateToMe()
        `sign in as the system admin`()
        projectsPage.assertOnPage()

        button("Main menu").click()
        menuItem("Users").click()
        assertThat(page.locator("[data-page-id='user_blotter']")).isVisible()
        page.getByRole(AriaRole.LINK, Page.GetByRoleOptions().setName("Invite user")).click()
        assertThat(page.locator("[data-page-id='user_invite']")).isVisible()

        // A refused invite says why, and nothing is created
        page.locator("#name").fill("Pat Joiner")
        page.locator("#email").fill("not-an-email")
        button("Send invite").click()
        assertThat(page.getByTestId("invite-error")).containsText("valid email address")

        page.locator("#email").fill(email)
        button("Send invite").click()
        assertThat(page.locator("[data-page-id='user_blotter']")).isVisible()
        assertThat(page.locator(".ag-row:has(.ag-cell[col-id='emailAddress']:text-is('$email'))").first()).containsText(Pattern.compile("invited", Pattern.CASE_INSENSITIVE))

        button("User menu").click()
        menuItem("Sign out").click()
        loginPage.assertOnPage()

        // The person follows the link in the email
        val token = tokenEmailedTo(email)
        page.navigate(urlHelper.url("/set-password?token=$token"))
        assertThat(page.locator("[data-page-id='set_password_page']")).isVisible()
        assertThat(page.locator("#email")).hasValue(email)
        // The token is out of the address bar
        assertThat(page).hasURL(Pattern.compile(".*/set-password$"))

        // A password that breaks a rule is refused by the server with the rule named
        page.locator("#password").fill("pat joiner")
        page.locator("#confirmation").fill("pat joiner")
        assertThat(page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Set password"))).isDisabled()
        page.locator("#password").fill(email)
        page.locator("#confirmation").fill(email)
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Set password")).click()
        assertThat(page.getByTestId("set-password-error")).containsText("must not be your email address")

        page.locator("#password").fill("a good long password")
        page.locator("#confirmation").fill("a good long password")
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Set password")).click()

        // Sent to the login page, not signed in
        loginPage.assertOnPage()
        assertThat(page.getByTestId("password-set")).containsText("Password set, please sign in")
        assertThat(button("User menu")).isHidden()

        loginPage.submitForm(email, "a good long password")
        projectsPage.assertOnPage()

    }


    @Test
    fun `an expired link shows the one invalid-link message`() {

        val email = "pw.expired.$suffix@amy.test"
        loginPage.navigateToMe()
        `sign in as the system admin`()
        projectsPage.assertOnPage()
        page.navigate(urlHelper.url("/user/invite"))
        page.locator("#name").fill("Expired Link")
        page.locator("#email").fill(email)
        button("Send invite").click()
        assertThat(page.locator("[data-page-id='user_blotter']")).isVisible()
        button("User menu").click()
        menuItem("Sign out").click()

        val token = tokenEmailedTo(email)
        jdbcTemplate.update(
            "update amy.invitation set expires_timestamp = now() - interval '1 second' where token_hash = ?",
            org.maiaframework.amy.account.InvitationTokens.hash(token)
        )

        page.navigate(urlHelper.url("/set-password?token=$token"))
        assertThat(page.getByTestId("invalid-link"))
            .hasText("This link is no longer valid. Ask a system admin to send a new invite")

    }


    @Test
    fun `the Users screen says an invite has expired once its expiry is past`() {

        val email = "pw.lapsed.$suffix@amy.test"
        loginPage.navigateToMe()
        `sign in as the system admin`()
        projectsPage.assertOnPage()
        page.navigate(urlHelper.url("/user/invite"))
        page.locator("#name").fill("Lapsed Invite")
        page.locator("#email").fill(email)
        button("Send invite").click()
        assertThat(page.locator("[data-page-id='user_blotter']")).isVisible()

        val row = page.locator(".ag-row:has(.ag-cell[col-id='emailAddress']:text-is('$email'))").first()
        row.locator(".ag-cell[col-id='name']").click()
        assertThat(page.getByTestId("resend-invite")).isVisible()
        assertThat(page.getByTestId("invite-expired")).isHidden()

        jdbcTemplate.update(
            "update amy.user set invite_expires_timestamp = now() - interval '1 hour' where email_address = ?", email
        )
        page.navigate(urlHelper.url("/user-blotter"))
        assertThat(page.locator("[data-page-id='user_blotter']")).isVisible()
        page.locator(".ag-row:has(.ag-cell[col-id='emailAddress']:text-is('$email'))").first()
            .locator(".ag-cell[col-id='name']").click()

        assertThat(page.getByTestId("invite-expired")).containsText("has expired")

    }


    @Test
    fun `a used link shows the one invalid-link message`() {

        val email = "pw.used.$suffix@amy.test"
        loginPage.navigateToMe()
        `sign in as the system admin`()
        projectsPage.assertOnPage()
        page.navigate(urlHelper.url("/user/invite"))
        page.locator("#name").fill("Used Link")
        page.locator("#email").fill(email)
        button("Send invite").click()
        assertThat(page.locator("[data-page-id='user_blotter']")).isVisible()
        button("User menu").click()
        menuItem("Sign out").click()

        val token = tokenEmailedTo(email)
        page.navigate(urlHelper.url("/set-password?token=$token"))
        page.locator("#password").fill("a good long password")
        page.locator("#confirmation").fill("a good long password")
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Set password")).click()
        loginPage.assertOnPage()

        page.navigate(urlHelper.url("/set-password?token=$token"))
        assertThat(page.getByTestId("invalid-link"))
            .hasText("This link is no longer valid. Ask a system admin to send a new invite")
        page.navigate(urlHelper.url("/set-password?token=made-up"))
        assertThat(page.getByTestId("invalid-link"))
            .hasText("This link is no longer valid. Ask a system admin to send a new invite")

    }



    @Test
    fun `a system admin resends an invite so the old link dies and the new one works, then revokes one`() {

        val email = "pw.resend.$suffix@amy.test"
        loginPage.navigateToMe()
        `sign in as the system admin`()
        projectsPage.assertOnPage()
        page.navigate(urlHelper.url("/user/invite"))
        page.locator("#name").fill("Resend Person")
        page.locator("#email").fill(email)
        button("Send invite").click()
        assertThat(page.locator("[data-page-id='user_blotter']")).isVisible()
        val oldToken = tokenEmailedTo(email)

        val row = page.locator(".ag-row:has(.ag-cell[col-id='emailAddress']:text-is('$email'))").first()
        assertThat(page.getByTestId("resend-invite")).isHidden()
        row.locator(".ag-cell[col-id='name']").click()
        page.getByTestId("resend-invite").click()
        assertThat(page.getByTestId("user-action-message")).containsText("Invite sent")
        val newToken = tokenEmailedTo(email)
        org.junit.jupiter.api.Assertions.assertNotEquals(oldToken, newToken)

        // Revoke asks first; cancelling changes nothing
        page.getByTestId("revoke-invite").click()
        page.getByTestId("cancel-revoke").click()
        assertThat(page.getByTestId("revoke-confirmation")).isHidden()
        page.getByTestId("revoke-invite").click()
        page.getByTestId("confirm-revoke").click()
        assertThat(page.getByTestId("user-action-message")).containsText("Invite revoked")
        assertThat(row).containsText(Pattern.compile("invited", Pattern.CASE_INSENSITIVE))

        // Resend works again after a revoke (the refreshed grid has lost its selection)
        row.locator(".ag-cell[col-id='name']").click()
        page.getByTestId("resend-invite").click()
        assertThat(page.getByTestId("user-action-message")).containsText("Invite sent")
        val lastToken = tokenEmailedTo(email)

        button("User menu").click()
        menuItem("Sign out").click()

        for (dead in listOf(oldToken, newToken)) {
            page.navigate(urlHelper.url("/set-password?token=$dead"))
            assertThat(page.getByTestId("invalid-link"))
                .hasText("This link is no longer valid. Ask a system admin to send a new invite")
        }

        page.navigate(urlHelper.url("/set-password?token=$lastToken"))
        assertThat(page.locator("[data-page-id='set_password_page']")).isVisible()
        assertThat(page.locator("#email")).hasValue(email)

    }


}
