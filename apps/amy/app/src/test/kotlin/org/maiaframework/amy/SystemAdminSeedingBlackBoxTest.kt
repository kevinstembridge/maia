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
import org.maiaframework.amy.user.UserGroupMembershipRepo
import org.maiaframework.amy.user.UserGroupRepo
import org.maiaframework.amy.user.UserGroupEntityUpdater
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.domain.auth.Authority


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


    @Autowired
    private lateinit var userGroupRepo: UserGroupRepo


    @Autowired
    private lateinit var linkRepo: org.maiaframework.amy.project.GroupProjectLinkRepo


    @Autowired
    private lateinit var allowlistRepo: org.maiaframework.amy.jira.JiraProjectAllowlistEntryRepo


    @Autowired
    private lateinit var membershipRepo: UserGroupMembershipRepo


    @AfterEach
    fun restoreConfiguredAdmin() {

        emptyUserTables()
        seeder.seed()

    }


    @Test
    fun `without configured credentials and with no users no admin is created and the log says why`(output: CapturedOutput) {

        emptyUserTables()

        SystemAdminSeeder(userRepo, passwordEncoder, userGroupRepo, membershipRepo, linkRepo, email = "", password = "", name = "x").seed()

        assertThat(userCount()).isZero()
        assertThat(output.all).contains("amy.admin.password").contains("no default password")

    }


    @Test
    fun `a too short password creates no admin and the log says why`(output: CapturedOutput) {

        emptyUserTables()

        SystemAdminSeeder(userRepo, passwordEncoder, userGroupRepo, membershipRepo, linkRepo, email = "a@amy.test", password = "short", name = "x").seed()

        assertThat(userCount()).isZero()
        assertThat(output.all).contains("12 to 128 characters")

    }


    @Test
    fun `restarting does not create a second admin or reset the password`() {

        val hashBefore = jdbcTemplate.queryForList("select encrypted_password from amy.user", String::class.java)

        seeder.seed()
        SystemAdminSeeder(userRepo, passwordEncoder, userGroupRepo, membershipRepo, linkRepo, ADMIN_EMAIL, "a-completely-different-password", "x").seed()

        val hashAfter = jdbcTemplate.queryForList("select encrypted_password from amy.user", String::class.java)

        assertThat(userCount()).isEqualTo(1)
        assertThat(hashAfter).isEqualTo(hashBefore)
        assertThat(login(ADMIN_EMAIL, ADMIN_PASSWORD)).hasStatusOk()

    }


    @Test
    fun `a mixed-case configured address is stored lower case and the admin can sign in and ask for a reset`() {

        emptyUserTables()

        SystemAdminSeeder(userRepo, passwordEncoder, userGroupRepo, membershipRepo, linkRepo, "  Boss.Person@Amy.Test ", "a-long-enough-password", "Boss").seed()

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


    @Test
    fun `the system administrators group holds the admin authorities, has the admin as a member and is linked to no project`() {

        val group = systemAdministrators()

        assertThat(group.authorities.map { it.value })
            .containsExactlyInAnyOrder("AMY_SYSADMIN", "MAIA_PROPS_READ", "MAIA_PROPS_WRITE", "MAIA_TOGGLES_READ", "MAIA_TOGGLES_WRITE")
        assertThat(memberEmails(group)).containsExactly(ADMIN_EMAIL)
        assertThat(linkRepo.findByUserGroup(group.id)).isEmpty()

    }


    @Test
    fun `an admin created before the group existed is brought up to date on the next start and keeps their own authority`() {

        // The state of a database from before this slice: the admin, with AMY_SYSADMIN on the user, and no group
        jdbcOps.update("truncate table amy.user_group_membership_history, amy.user_group_membership, amy.user_group_history, amy.user_group cascade")
        assertThat(userGroupRepo.findOneOrNullByName(SystemAdminSeeder.GROUP_NAME)).isNull()

        seeder.seed()

        val group = systemAdministrators()
        assertThat(group.authorities.map { it.value }).contains("MAIA_PROPS_READ", "MAIA_TOGGLES_WRITE", "AMY_SYSADMIN")
        assertThat(memberEmails(group)).containsExactly(ADMIN_EMAIL)
        assertThat(userRepo.findOneOrNullByEmailAddress(org.maiaframework.domain.contact.EmailAddress(ADMIN_EMAIL))!!.authorities.map { it.value })
            .containsExactly("AMY_SYSADMIN")
        assertThat(signedInAuthorities(signedIn(ADMIN_EMAIL, ADMIN_PASSWORD))).contains("MAIA_PROPS_READ", "AMY_SYSADMIN")

    }


    @Test
    fun `seeding again changes nothing, adds back a missing authority and never removes one another admin added`() {

        val before = systemAdministrators()
        seeder.seed()
        seeder.seed()
        val after = systemAdministrators()

        assertThat(userGroupRepo.findAllAsSequence().count { it.name == SystemAdminSeeder.GROUP_NAME }).isEqualTo(1)
        assertThat(membershipRepo.findByUserGroup(after.id)).hasSize(1)
        assertThat(after.version).isEqualTo(before.version)

        userGroupRepo.setFields(UserGroupEntityUpdater.forPrimaryKey(after.id, after.version) {
            authorities(listOf(Authority("MAIA_PROPS_READ"), Authority("SOMETHING_ELSE")))
        })
        seeder.seed()

        assertThat(systemAdministrators().authorities.map { it.value })
            .containsExactlyInAnyOrder("MAIA_PROPS_READ", "SOMETHING_ELSE", "AMY_SYSADMIN", "MAIA_PROPS_WRITE", "MAIA_TOGGLES_READ", "MAIA_TOGGLES_WRITE")

    }


    @Test
    fun `the configured address is matched however it is written`() {

        jdbcOps.update("truncate table amy.user_group_membership_history, amy.user_group_membership, amy.user_group_history, amy.user_group cascade")

        SystemAdminSeeder(userRepo, passwordEncoder, userGroupRepo, membershipRepo, linkRepo, "  Admin@Amy.Test ", "x", "x").seed()

        assertThat(memberEmails(systemAdministrators())).containsExactly(ADMIN_EMAIL)

    }


    @Test
    fun `a system administrators group linked to a project is left alone and the log says why`(output: CapturedOutput) {

        if (allowlistRepo.findAllAsSequence().none { it.jiraProjectKey == "LA" }) {
            allowlistRepo.insert(org.maiaframework.amy.jira.JiraProjectAllowlistEntryEntity.newInstance(jiraProjectKey = "LA"))
        }

        // Linked to a project, the group would let that project's admins edit its members, so it must not be maintained
        val created = send(
            "POST", "/api/amy/projects", signedIn(ADMIN_EMAIL, ADMIN_PASSWORD),
            """{"name":"Linked seed ${System.nanoTime()}","jiraProjectKeys":["LA"],"jql":"issuetype = Bug","boardId":1,"startColumn":"In Progress","doneColumn":"Done"}"""
        )
        assertThat(created.response.status).describedAs(created.response.contentAsString).isEqualTo(201)
        val project = tools.jackson.databind.json.JsonMapper.builder().build().readTree(created.response.contentAsString).path("id").asString()

        jdbcOps.update("truncate table amy.user_group_membership_history, amy.user_group_membership, amy.user_group_history, amy.user_group cascade")
        val preExisting = org.maiaframework.amy.user.UserGroupEntity.newInstance(
            authorities = listOf(Authority("AMY_PROJECT_VIEW")), description = "pre-created", name = SystemAdminSeeder.GROUP_NAME
        )
        userGroupRepo.insert(preExisting)
        linkRepo.insert(org.maiaframework.amy.project.GroupProjectLinkEntity.newInstance(amyProject = java.util.UUID.fromString(project), userGroup = preExisting.id))

        seeder.seed()

        val group = systemAdministrators()
        assertThat(group.authorities.map { it.value }).containsExactly("AMY_PROJECT_VIEW")
        assertThat(membershipRepo.findByUserGroup(group.id)).isEmpty()
        assertThat(output.all).contains("is linked to a project").contains(SystemAdminSeeder.GROUP_NAME)

    }


    private fun systemAdministrators() = userGroupRepo.findOneOrNullByName(SystemAdminSeeder.GROUP_NAME)!!


    private fun memberEmails(group: org.maiaframework.amy.user.UserGroupEntity) =
        membershipRepo.findByUserGroup(group.id).map { userRepo.findByPrimaryKey(it.user).emailAddress.value }


    private fun signedInAuthorities(session: org.springframework.mock.web.MockHttpSession): List<String> {

        val reply = send("GET", "/api/current_user", session)
        val authorities = tools.jackson.databind.json.JsonMapper.builder().build()
            .readTree(reply.response.contentAsString).path("grantedAuthorities")
        return (0 until authorities.size()).map { authorities[it].asString() }

    }


    private fun userCount() = jdbcOps.queryForInt("select count(*) from amy.user")


    private fun emptyUserTables() {

        jdbcOps.update(
            "truncate table amy.user_group_membership_history, amy.user_group_membership, amy.user_group_history, " +
                    "amy.user_group, amy.user_history, amy.user cascade"
        )

    }


}
