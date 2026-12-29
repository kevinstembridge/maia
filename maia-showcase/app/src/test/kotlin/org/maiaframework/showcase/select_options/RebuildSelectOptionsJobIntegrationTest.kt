package org.maiaframework.showcase.select_options

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.maiaframework.showcase.selectable.SelectableCountryEntityMeta
import org.maiaframework.showcase.subtype_link.SubtypeLinkCountryDao
import org.maiaframework.showcase.subtype_link.SubtypeLinkCountryEntity
import org.maiaframework.showcase.subtype_link.SubtypeLinkRegionEntityMeta
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.time.Duration
import java.time.Instant
import java.util.UUID


/**
 * Black-box test of the job that rebuilds the list of a Selectable Entity (ADR-0019) after its table was changed by
 * direct SQL. The job is started as an operator starts it, through the job endpoint, and the list is read from its own.
 */
class RebuildSelectOptionsJobIntegrationTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var jsonMapper: JsonMapper


    @Autowired
    private lateinit var subtypeCountryDao: SubtypeLinkCountryDao


    @BeforeEach
    fun startWithEmptyList() {

        emptyTableAndList()

    }


    @AfterEach
    fun leaveEmptyList() {

        emptyTableAndList()

    }


    @Test
    fun `a record inserted by direct SQL is missing from the list until the job has run`() {

        insertBySql("France", "FRA")
        runRebuildJob()
        insertBySql("Peru", "PER")

        assertThat(displayNames()).containsExactly("France")

        runRebuildJob()

        assertThat(displayNames()).containsExactly("France", "Peru")

    }


    @Test
    fun `a record deleted by direct SQL is gone from the list after the job has run`() {

        insertBySql("France", "FRA")
        insertBySql("Peru", "PER")
        runRebuildJob()
        jdbcOps.update("delete from ${SelectableCountryEntityMeta.SCHEMA_AND_TABLE_NAME} where name = 'France'")

        assertThat(displayNames()).containsExactly("France", "Peru")

        runRebuildJob()

        assertThat(displayNames()).containsExactly("Peru")

    }


    /** `SubtypeLinkRegion` is split by its country (ADR-0020). */
    @Test
    fun `the job refills split lists after direct SQL`() {

        val finland = SubtypeLinkCountryEntity.newInstance(name = "Finland").also { subtypeCountryDao.insert(it) }.id
        insertRegionBySql("Uusimaa", finland)
        runRebuildJob(REGION_JOB_NAME)
        insertRegionBySql("Lapland", finland)

        assertThat(regionNames(finland)).containsExactly("Uusimaa")

        runRebuildJob(REGION_JOB_NAME)
        assertThat(regionNames(finland)).containsExactly("Lapland", "Uusimaa")

        jdbcOps.update("delete from ${SubtypeLinkRegionEntityMeta.SCHEMA_AND_TABLE_NAME} where type_discriminator = 'REGION'")
        runRebuildJob(REGION_JOB_NAME)
        assertThat(regionNames(finland)).isEmpty()

    }


    private fun insertRegionBySql(name: String, country: UUID) {

        jdbcOps.update(
            """
            insert into ${SubtypeLinkRegionEntityMeta.SCHEMA_AND_TABLE_NAME} (type_discriminator, country_id, created_timestamp, id, name)
            values ('REGION', '$country', now(), '${UUID.randomUUID()}', '$name')
            """.trimIndent()
        )

    }


    private fun regionNames(country: UUID) = displayNames("/api/select-options/subtype-link-region?country=$country")


    private fun insertBySql(name: String, code: String) {

        jdbcOps.update(
            """
            insert into ${SelectableCountryEntityMeta.SCHEMA_AND_TABLE_NAME} (code, created_timestamp, id, name)
            values ('$code', now(), '${UUID.randomUUID()}', '$name')
            """.trimIndent()
        )

    }


    private fun emptyTableAndList() {

        jdbcOps.update("truncate table ${SelectableCountryEntityMeta.SCHEMA_AND_TABLE_NAME} cascade")
        jdbcOps.update("truncate table ${SubtypeLinkRegionEntityMeta.SCHEMA_AND_TABLE_NAME} cascade")
        runRebuildJob()
        runRebuildJob(REGION_JOB_NAME)

    }


    /** Jobs run on another thread, so this waits for the execution to end, and fails if the job did. */
    private fun runRebuildJob(jobName: String = JOB_NAME) {

        val csrfCookie = `fetch CSRF cookie`()

        val started = mockMvc.post().uri("/api/ops/job/run/$jobName")
            .header("X-XSRF-TOKEN", csrfCookie.value)
            .cookie(csrfCookie)
            .with(operator())
            .exchange()

        assertThat(started.response.status).isEqualTo(200)

        val execution = awaitEndOfExecution(jobName, jsonMapper.readTree(started.response.contentAsString)["jobExecutionId"].asString())

        assertThat(execution["errorMessage"]?.takeUnless { it.isNull }?.asString()).isNull()

    }


    private fun awaitEndOfExecution(jobName: String, jobExecutionId: String): JsonNode {

        val deadline = Instant.now().plus(JOB_TIMEOUT)

        while (Instant.now().isBefore(deadline)) {

            val body = mockMvc.get().uri("/api/ops/job/execution_detail/$jobExecutionId").with(operator()).exchange()
                .response.contentAsString

            // The body is empty until the job's thread has recorded the execution.
            val execution = body.takeIf { it.isNotBlank() }?.let { jsonMapper.readTree(it) }

            if (execution?.get("endTimestamp")?.isNull == false) {
                return execution
            }

            Thread.sleep(50)

        }

        throw AssertionError("Execution $jobExecutionId of job $jobName did not end within $JOB_TIMEOUT")

    }


    private fun operator() = user("olive")
        .authorities(SimpleGrantedAuthority("MAIA_JOB_READ"), SimpleGrantedAuthority("MAIA_JOB_WRITE"))


    private fun displayNames(url: String = "/api/select-options/selectable-country"): List<String> {

        val result = mockMvc.get().uri(url).with(user("nigel").authorities(SimpleGrantedAuthority("WRITE"))).exchange()

        assertThat(result.response.status).isEqualTo(200)

        return jsonMapper.readTree(result.response.getContentAsString(Charsets.UTF_8)).toList().map { it["displayName"].asString() }

    }


    private companion object {

        const val JOB_NAME = "rebuildSelectableCountrySelectOptions"

        const val REGION_JOB_NAME = "rebuildSubtypeLinkRegionSelectOptions"

        val JOB_TIMEOUT: Duration = Duration.ofSeconds(30)

    }


}
