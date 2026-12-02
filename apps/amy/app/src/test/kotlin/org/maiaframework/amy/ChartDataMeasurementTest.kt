package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.maiaframework.amy.jira.JiraProjectAllowlistEntryEntity
import org.maiaframework.amy.jira.JiraProjectAllowlistEntryRepo
import org.maiaframework.amy.jira.fake.FakeJiraSites
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.mock.web.MockHttpSession
import tools.jackson.databind.json.JsonMapper
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.GZIPOutputStream


/**
 * Measures the chart-data endpoint against a generated 5,000-issue Jira project and checks it against the budget:
 * a first load under 30 seconds and a payload under 5 MB compressed (ADR-0009). Not part of the default build:
 * run `./gradlew :apps:amy:app:measureChartData`. The numbers are written to `build/measurements/chart-data.json`.
 *
 * The fake Jira is on loopback, so the "backend time" is amy's own cost (paging, parsing, deriving, serializing)
 * plus the fake's, with no network latency. The scenario with a delay per Jira call adds a latency of that size to every
 * call, to show how the real Jira's response time would stack up, since amy's calls are sequential.
 */
@Tag("measurement")
class ChartDataMeasurementTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var allowlistRepo: JiraProjectAllowlistEntryRepo


    private val mapper = JsonMapper.builder().build()


    private lateinit var session: MockHttpSession


    private lateinit var projectId: String


    @BeforeAll
    fun createProjectOnTheLargeSite() {

        fakeJira.site = FakeJiraSites.large(ISSUES)

        if (allowlistRepo.findAllAsSequence().none { it.jiraProjectKey == "LA" }) {
            allowlistRepo.insert(JiraProjectAllowlistEntryEntity.newInstance(jiraProjectKey = "LA"))
        }

        session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val created = send(
            "POST", "/api/amy/projects", session,
            """{"name":"Measured project","jiraProjectKeys":["LA"],"jql":null,"boardId":1,"startColumn":"In Progress","doneColumn":"Done"}"""
        )
        assertThat(created).hasStatus(201)
        projectId = mapper.readTree(created.response.contentAsString).path("id").asString()

    }


    @AfterAll
    fun restoreTheLaSite() {

        fakeJira.responseDelayMillis = 0
        fakeJira.site = FakeJiraSites.la()

    }


    @Test
    fun `chart data for 5000 issues is inside the payload and time budget`() {

        // Run 1 is cold (JIT warm-up, first connections); the rest are the steady state a user would see on a refresh
        val runs = (1..RUNS).map { measure(it, delayMillis = 0) }
        val steady = runs.drop(1)

        // The same pull with a latency on every Jira call, to see what a real Jira's response time adds
        val withLatency = measure(RUNS + 1, delayMillis = SIMULATED_JIRA_LATENCY_MILLIS)

        val first = runs.first()
        report(runs, withLatency)

        // The budget is for a first load, so the cold run counts
        assertThat(first.compressedBytes).`as`("compressed payload").isLessThan(BUDGET_BYTES)
        assertThat(first.millis).`as`("first load, no Jira latency").isLessThan(BUDGET_MILLIS)
        assertThat(withLatency.millis).`as`("first load with ${SIMULATED_JIRA_LATENCY_MILLIS} ms per Jira call").isLessThan(BUDGET_MILLIS)
        // The response differs between runs only by its fetch time, so the size is steady to within a few bytes
        assertThat(steady.maxOf { it.compressedBytes } - steady.minOf { it.compressedBytes }).isLessThan(first.compressedBytes / 100)

    }


    private fun measure(run: Int, delayMillis: Long): Measurement {

        fakeJira.responseDelayMillis = delayMillis
        val callsBefore = fakeJira.requests.size

        val started = System.nanoTime()
        val result = send("GET", "/api/amy/projects/$projectId/chart-data", session)
        val millis = (System.nanoTime() - started) / 1_000_000

        assertThat(result).hasStatusOk()
        val body = result.response.contentAsByteArray

        val issues = mapper.readTree(body).path("issues").size()
        assertThat(issues).isEqualTo(ISSUES)

        return Measurement(run, delayMillis, millis, body.size.toLong(), gzipSize(body), fakeJira.requests.size - callsBefore, issues)

    }


    private fun gzipSize(body: ByteArray): Long {

        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(body) }

        return out.size().toLong()

    }


    private fun report(runs: List<Measurement>, withLatency: Measurement) {

        val all = runs + withLatency
        val lines = all.map {
            "run ${it.run} (${it.delayMillis} ms per Jira call): ${it.millis} ms, ${it.rawBytes} bytes raw, " +
                    "${it.compressedBytes} bytes gzip, ${it.jiraCalls} Jira calls, ${it.issues} issues"
        }

        println("MEASUREMENT chart data for $ISSUES generated issues")
        lines.forEach { println("MEASUREMENT $it") }
        println("MEASUREMENT budget: under ${BUDGET_MILLIS} ms and ${BUDGET_BYTES} bytes compressed")

        val json = buildString {
            appendLine("{")
            appendLine("  \"issues\": $ISSUES,")
            appendLine("  \"budgetMillis\": $BUDGET_MILLIS,")
            appendLine("  \"budgetCompressedBytes\": $BUDGET_BYTES,")
            appendLine("  \"runs\": [")
            appendLine(all.joinToString(",\n") {
                "    {\"run\": ${it.run}, \"delayPerJiraCallMillis\": ${it.delayMillis}, \"millis\": ${it.millis}, " +
                        "\"rawBytes\": ${it.rawBytes}, \"compressedBytes\": ${it.compressedBytes}, \"jiraCalls\": ${it.jiraCalls}}"
            })
            appendLine("  ]")
            appendLine("}")
        }
        val target = Path.of("build/measurements/chart-data.json")
        Files.createDirectories(target.parent)
        Files.writeString(target, json)

    }


    private data class Measurement(
        val run: Int,
        val delayMillis: Long,
        val millis: Long,
        val rawBytes: Long,
        val compressedBytes: Long,
        val jiraCalls: Int,
        val issues: Int
    )


    companion object {

        const val ISSUES = 5_000

        const val RUNS = 4

        const val SIMULATED_JIRA_LATENCY_MILLIS = 150L

        const val BUDGET_MILLIS = 30_000L

        const val BUDGET_BYTES = 5L * 1024 * 1024

    }


}
