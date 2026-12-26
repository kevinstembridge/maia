package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.mock.web.MockHttpSession


@ExtendWith(OutputCaptureExtension::class)
class LoginBlackBoxTest : AbstractBlackBoxTest() {


    @Test
    fun `the seeded admin can sign in and is the system admin`(output: CapturedOutput) {

        val result = login(ADMIN_EMAIL, ADMIN_PASSWORD)

        assertThat(result)
            .hasStatusOk()
            .bodyJson()
            .extractingPath("$.grantedAuthorities")
            .asList()
            .contains("AMY_SYSADMIN")

        assertThat(result).bodyJson().extractingPath("$.emailAddress").isEqualTo(ADMIN_EMAIL)

        val body = result.response.contentAsString
        assertThat(body).doesNotContain("password", "{bcrypt}", "encryptedPassword")
        assertThat(output.all).doesNotContain(ADMIN_PASSWORD).doesNotContain("{bcrypt}")

    }


    @Test
    fun `a wrong password is rejected with 401`() {

        assertThat(login(ADMIN_EMAIL, "not-the-password")).hasStatus(401)

    }


    @Test
    fun `an unknown email is rejected with 401`() {

        assertThat(login("nobody@amy.test", ADMIN_PASSWORD)).hasStatus(401)

    }


    @Test
    fun `the current user is available after sign in and not before`() {

        assertThat(mockMvc.get().uri("/api/current_user").exchange()).hasStatus(404)

        val session = MockHttpSession()
        assertThat(login(ADMIN_EMAIL, ADMIN_PASSWORD, session)).hasStatusOk()

        val current = mockMvc.get().uri("/api/current_user").session(session).exchange()

        assertThat(current).hasStatusOk()
        assertThat(current).bodyJson().extractingPath("$.emailAddress").isEqualTo(ADMIN_EMAIL)
        assertThat(current).bodyJson().extractingPath("$.grantedAuthorities").asList().contains("AMY_SYSADMIN")

    }


    @Test
    fun `signing in changes the id of an existing session, to prevent session fixation`() {

        val session = MockHttpSession()
        val sessionIdBeforeLogin = session.id

        assertThat(login(ADMIN_EMAIL, ADMIN_PASSWORD, session)).hasStatusOk()

        assertThat(session.id).isNotEqualTo(sessionIdBeforeLogin)

    }


    @Test
    fun `an unauthenticated request to a protected endpoint is refused`() {

        val status = mockMvc.get().uri("/api/amy/anything").exchange().response.status

        assertThat(status).isIn(401, 403)

    }


}
