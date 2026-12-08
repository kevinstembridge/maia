package org.maiaframework.props

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.props.repo.InMemoryPropsRepo
import org.maiaframework.webapp.MaiaValidationExceptionHandler
import org.springframework.core.env.StandardEnvironment
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.assertj.MockMvcTester
import org.springframework.test.web.servlet.setup.MockMvcBuilders


class MaiaPropsEndpointTest {


    private val mockMvc = MockMvcTester.create(
        MockMvcBuilders
            .standaloneSetup(MaiaPropsEndpoint(PropsManager(InMemoryPropsRepo(), StandardEnvironment())))
            .setControllerAdvice(MaiaValidationExceptionHandler())
            .build()
    )


    @Test
    fun `an invalid override is rejected with a 422 listing every field error`() {

        val tooLong = "x".repeat(2001)
        val tooLongComment = "y".repeat(201)

        assertThat(
            this.mockMvc.post()
                .uri("/api/ops/props/some.prop")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"propertyValue":"$tooLong","comment":"$tooLongComment","reviewDate":null}""")
        )
            .hasStatus(422)
            .bodyJson()
            .hasPathSatisfying("$.fieldErrors.propertyValue", { it.assertThat().isNotNull() })
            .hasPathSatisfying("$.fieldErrors.comment", { it.assertThat().isNotNull() })
            .extractingPath("$.violations.length()").isEqualTo(2)

    }


    @Test
    fun `a valid override is accepted`() {

        assertThat(
            this.mockMvc.post()
                .uri("/api/ops/props/some.prop")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"propertyValue":"abc","comment":null,"reviewDate":null}""")
        ).hasStatusOk()

    }


}
