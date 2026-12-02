package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.maiaframework.amy.security.SystemAdminSeeder
import org.maiaframework.jdbc.JdbcOps
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.security.crypto.password.PasswordEncoder
import org.maiaframework.amy.user.UserRepo


/**
 * The seeder is exercised against the real database. Each test empties the user tables to stand in for "a fresh
 * database" and the real, configured seeder is run afterwards to put the admin back for the other test classes.
 */
@ExtendWith(OutputCaptureExtension::class)
class SystemAdminSeedingBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var seeder: SystemAdminSeeder


    @Autowired
    private lateinit var userRepo: UserRepo


    @Autowired
    private lateinit var accountService: org.maiaframework.amy.account.AccountService


    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder


    @Autowired
    private lateinit var jdbcOps: JdbcOps


    @Autowired
    private lateinit var jdbcTemplate: org.springframework.jdbc.core.JdbcTemplate


    @AfterEach
    fun restoreConfiguredAdmin() {

        emptyUserTables()
        seeder.seed()

    }


    @Test
    fun `without configured credentials and with no users no admin is created and the log says why`(output: CapturedOutput) {

        emptyUserTables()

        SystemAdminSeeder(userRepo, passwordEncoder, email = "", password = "", name = "x").seed()

        assertThat(userCount()).isZero()
        assertThat(output.all).contains("amy.admin.password").contains("no default password")

    }


    @Test
    fun `a too short password creates no admin and the log says why`(output: CapturedOutput) {

        emptyUserTables()

        SystemAdminSeeder(userRepo, passwordEncoder, email = "a@amy.test", password = "short", name = "x").seed()

        assertThat(userCount()).isZero()
        assertThat(output.all).contains("12 to 128 characters")

    }


    @Test
    fun `restarting does not create a second admin or reset the password`() {

        val hashBefore = jdbcTemplate.queryForList("select encrypted_password from amy.user", String::class.java)

        seeder.seed()
        SystemAdminSeeder(userRepo, passwordEncoder, ADMIN_EMAIL, "a-completely-different-password", "x").seed()

        val hashAfter = jdbcTemplate.queryForList("select encrypted_password from amy.user", String::class.java)

        assertThat(userCount()).isEqualTo(1)
        assertThat(hashAfter).isEqualTo(hashBefore)
        assertThat(login(ADMIN_EMAIL, ADMIN_PASSWORD)).hasStatusOk()

    }


    @Test
    fun `a mixed-case configured address is stored lower case and the admin can sign in and ask for a reset`() {

        emptyUserTables()

        SystemAdminSeeder(userRepo, passwordEncoder, "  Boss.Person@Amy.Test ", "a-long-enough-password", "Boss").seed()

        assertThat(jdbcTemplate.queryForList("select email_address from amy.user", String::class.java))
            .containsExactly("boss.person@amy.test")
        assertThat(login("boss.person@amy.test", "a-long-enough-password")).hasStatusOk()
        assertThat(login("Boss.Person@Amy.Test", "a-long-enough-password")).hasStatusOk()

        val reply = send(
            "POST", "/api/amy/open/forgot-password", org.springframework.mock.web.MockHttpSession(),
            """{"emailAddress":"Boss.Person@Amy.Test"}"""
        )
        assertThat(reply).hasStatusOk()
        accountService.awaitQueuedEmails()
        assertThat(latestEmailTo("boss.person@amy.test")).isNotNull()

    }


    @Test
    fun `creating the admin is recorded in history`() {

        val historyRows = jdbcOps.queryForInt(
            "select count(*) from amy.user_history where email_address = '$ADMIN_EMAIL' and change_type = 'CREATE'"
        )

        assertThat(historyRows).isEqualTo(1)

    }


    private fun userCount() = jdbcOps.queryForInt("select count(*) from amy.user")


    private fun emptyUserTables() {

        jdbcOps.update(
            "truncate table amy.user_group_membership_history, amy.user_group_membership, amy.user_group_history, " +
                    "amy.user_group, amy.user_history, amy.user cascade"
        )

    }


}
