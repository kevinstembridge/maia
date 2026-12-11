package org.maiaframework.amy.project

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.maiaframework.amy.AbstractPlaywrightTest
import org.maiaframework.amy.user.UserEntity
import org.maiaframework.amy.user.UserGroupEntity
import org.maiaframework.amy.user.UserGroupRepo
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.auth.Authority
import org.maiaframework.domain.contact.EmailAddress
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.crypto.password.PasswordEncoder
import tools.jackson.databind.json.JsonMapper
import java.util.UUID


/** The system admin edits a group shared between projects from a project's settings. */
class AdminAccessPlaywrightTest : AbstractPlaywrightTest() {


    @Autowired
    private lateinit var userRepo: UserRepo

    @Autowired
    private lateinit var userGroupRepo: UserGroupRepo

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
    fun `a system admin edits a group shared between projects from a project's settings`() {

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


    private fun createProject(name: String): String {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val result = send(
            "POST", "/api/amy/projects", session,
            """{"name":"$name","boardId":1,"triageColumn":"Triage","backlogColumns":["Feature Backlog","Tech Backlog"],"doneColumn":"Done"}"""
        )
        assertEquals(201, result.response.status)
        return mapper.readTree(result.response.contentAsString).path("id").asString()

    }


    private fun user(name: String): UUID {

        val entity = UserEntity.newInstance(
            authorities = listOf(),
            emailAddress = EmailAddress("${name.replace(' ', '.')}-${UUID.randomUUID().toString().take(6)}@amy.test".lowercase()),
            encryptedPassword = passwordEncoder.encode("a-playwright-password-123"),
            name = name,
            state = UserState.ACTIVE
        )
        userRepo.insert(entity)
        return entity.id

    }


}
