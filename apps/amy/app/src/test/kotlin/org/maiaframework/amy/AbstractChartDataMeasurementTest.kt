package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.springframework.mock.web.MockHttpSession
import tools.jackson.databind.json.JsonMapper
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.GZIPOutputStream


/**
 * The measurement code shared by every chart-data measurement: the one against a generated site (tagged, 5,000 issues),
 * the small one in the normal build that keeps it working, and the one against a real Jira site (opt-in).
 *
 * It records numbers only. Nothing it writes or prints contains issue titles, project names, a token or an email address.
 */
abstract class AbstractChartDataMeasurementTest : AbstractBlackBoxTest() {


    private val mapper = JsonMapper.builder().build()


    /** Creates an Amy project bound to [boardId] through the app's own endpoint, signed in as the seeded system admin, and returns its id. */
    protected fun createProject(
        session: MockHttpSession,
        boardId: Long,
        triageColumn: String,
        backlogColumns: List<String>,
        doneColumn: String,
        jiraFilterId: String? = null
    ): String {

        val created = send(
            "POST", "/api/amy/projects", session,
            """{"name":"Measured project",${jiraFilterId?.let { "\"jiraFilterId\":\"$it\"," } ?: ""}"boardId":$boardId,"triageColumn":"$triageColumn","backlogColumns":${backlogColumns.joinToString(",", "[", "]") { "\"$it\"" }},"doneColumn":"$doneColumn"}"""
        )
        assertThat(created).hasStatus(201)

        return mapper.readTree(created.response.contentAsString).path("id").asString()

    }


    /**
     * Loads the chart data once through the real endpoint and measures it. [jiraCalls] is how many calls the load made to
     * Jira, or null where that cannot be known (a real site).
     */
    protected fun measure(
        session: MockHttpSession,
        projectId: String,
        run: Int,
        delayMillis: Long = 0,
        jiraCalls: () -> Int? = { null }
    ): Measurement {

        val callsBefore = jiraCalls()

        val started = System.nanoTime()
        val result = send("GET", "/api/amy/projects/$projectId/chart-data", session)
        val millis = (System.nanoTime() - started) / 1_000_000

        assertThat(result).hasStatusOk()
        val body = result.response.contentAsByteArray

        val calls = callsBefore?.let { before -> jiraCalls()?.minus(before) }

        return Measurement(run, delayMillis, millis, body.size.toLong(), gzipSize(body), calls, mapper.readTree(body).path("issues").size())

    }


    private fun gzipSize(body: ByteArray): Long {

        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(body) }

        return out.size().toLong()

    }


    /**
     * Writes the numbers to [target] and prints them. [runs] are the plain loads, the first one cold; [extraRuns] are
     * loads made under other conditions (a delay on every Jira call).
     */
    protected fun record(target: Path, runs: List<Measurement>, extraRuns: List<Measurement> = emptyList()): Recorded {

        val first = runs.first()
        val steady = runs.drop(1).ifEmpty { runs }
        val warmMillis = steady.map { it.millis }.sorted()[steady.size / 2]
        val within30s = first.millis < BUDGET_MILLIS
        val within5MB = first.compressedBytes < BUDGET_BYTES
        val all = runs + extraRuns

        val json = buildString {
            appendLine("{")
            appendLine("  \"issues\": ${first.issues},")
            appendLine("  \"rawBytes\": ${first.rawBytes},")
            appendLine("  \"compressedBytes\": ${first.compressedBytes},")
            appendLine("  \"coldBackendMillis\": ${first.millis},")
            appendLine("  \"warmBackendMillis\": $warmMillis,")
            appendLine("  \"jiraCalls\": ${first.jiraCalls ?: "null"},")
            appendLine("  \"budgetMillis\": $BUDGET_MILLIS,")
            appendLine("  \"budgetCompressedBytes\": $BUDGET_BYTES,")
            appendLine("  \"within30Seconds\": $within30s,")
            appendLine("  \"within5MBCompressed\": $within5MB,")
            appendLine("  \"runs\": [")
            appendLine(all.joinToString(",\n") {
                "    {\"run\": ${it.run}, \"delayPerJiraCallMillis\": ${it.delayMillis}, \"millis\": ${it.millis}, " +
                        "\"rawBytes\": ${it.rawBytes}, \"compressedBytes\": ${it.compressedBytes}, \"jiraCalls\": ${it.jiraCalls ?: "null"}}"
            })
            appendLine("  ]")
            appendLine("}")
        }
        Files.createDirectories(target.parent)
        Files.writeString(target, json)

        all.forEach {
            println(
                "MEASUREMENT run ${it.run} (${it.delayMillis} ms per Jira call): ${it.millis} ms, ${it.rawBytes} bytes raw, " +
                        "${it.compressedBytes} bytes gzip, ${it.jiraCalls ?: "unknown"} Jira calls, ${it.issues} issues"
            )
        }
        println("MEASUREMENT budget: under $BUDGET_MILLIS ms and $BUDGET_BYTES bytes compressed: 30 s met $within30s, 5 MB met $within5MB")

        return Recorded(target, json)

    }


    data class Measurement(
        val run: Int,
        val delayMillis: Long,
        val millis: Long,
        val rawBytes: Long,
        val compressedBytes: Long,
        val jiraCalls: Int?,
        val issues: Int
    )


    /** What [record] wrote: where, and the text. */
    data class Recorded(val file: Path, val json: String)


    companion object {

        const val BUDGET_MILLIS = 30_000L

        const val BUDGET_BYTES = 5L * 1024 * 1024

    }


}
