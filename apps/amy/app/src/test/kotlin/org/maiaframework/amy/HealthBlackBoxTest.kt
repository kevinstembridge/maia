package org.maiaframework.amy

import org.junit.jupiter.api.Test


class HealthBlackBoxTest : AbstractBlackBoxTest() {


    @Test
    fun `the app boots against Postgres and reports UP`() {

        val result = mockMvc.get().uri("/actuator/health")

        org.assertj.core.api.Assertions.assertThat(result)
            .hasStatusOk()
            .bodyJson()
            .extractingPath("$.status")
            .isEqualTo("UP")

    }


}
