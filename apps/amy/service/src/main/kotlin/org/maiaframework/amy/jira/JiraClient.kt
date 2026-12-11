package org.maiaframework.amy.jira

import org.maiaframework.http.HttpClientFacade
import org.maiaframework.http.HttpRetryPolicy
import org.maiaframework.http.HttpTimeouts
import org.maiaframework.json.JsonFacade
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component
import tools.jackson.databind.JsonNode
import java.io.UncheckedIOException
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.util.Base64


/**
 * Reads from a Jira Cloud site: the only code in amy that calls Jira. Read-only. Throttled calls (429) are retried
 * with backoff; credential failures (401, 403) are raised once as [JiraCredentialException] with no retry.
 * The token is sent only in the Authorization header and is never logged or put in an exception message.
 */
@Component
class JiraClient(
    private val http: HttpClientFacade,
    // The toggles library registers a JsonFacade of its own, so name the application one
    @param:Qualifier("jsonFacade") private val json: JsonFacade,
    private val properties: JiraProperties,
    retrySleeper: (Duration) -> Unit = { Thread.sleep(it.toMillis()) }
) {


    private val logger = LoggerFactory.getLogger(javaClass)


    private val retryPolicy = HttpRetryPolicy(
        maxRetries = properties.maxRetries,
        baseDelay = properties.retryBaseDelay,
        maxDelay = properties.retryMaxDelay,
        sleeper = retrySleeper
    )


    private val timeouts = HttpTimeouts(properties.connectTimeout, properties.responseTimeout)


    /**
     * Asks Jira who amy is signed in as: one cheap call, no retries and a short timeout, for the health check. Returns
     * normally when Jira answers; throws [JiraCredentialException] on 401/403 and [JiraRequestException] otherwise.
     */
    fun myself() {

        call(
            "GET",
            "/rest/api/3/myself",
            emptyList(),
            null,
            HttpTimeouts(properties.healthTimeout, properties.healthTimeout),
            null
        )

    }


    /** Every issue the JQL matches, following the paging token to the end. The JQL must be bounded (e.g. by project). */
    fun searchIssues(jql: String): List<JiraIssue> {

        val issues = mutableListOf<JiraIssue>()
        var nextPageToken: String? = null

        do {
            val page = get(
                "/rest/api/3/search/jql",
                listOf("jql" to jql, "fields" to ISSUE_FIELDS, "maxResults" to "${properties.pageSize}") + tokenParam(nextPageToken)
            )
            page.path("issues").forEach { issues.add(issue(it)) }
            nextPageToken = page.path("nextPageToken").asString(null)
        } while (nextPageToken != null)

        return issues

    }


    /**
     * The complete status history of the given issues (the bulk changelog, filtered to the status field), oldest first
     * per issue. Not `expand=changelog` on search, which is capped and drops the oldest entries.
     */
    fun statusHistory(issueIds: Collection<String>): Map<String, List<JiraStatusTransition>> {

        val transitions = mutableListOf<JiraStatusTransition>()

        issueIds.chunked(BULK_CHANGELOG_BATCH).forEach { batch ->

            var nextPageToken: String? = null

            do {
                val body = json.writeValueAsString(
                    buildMap {
                        put("issueIdsOrKeys", batch)
                        put("fieldIds", listOf("status"))
                        put("maxResults", BULK_CHANGELOG_PAGE)
                        nextPageToken?.let { put("nextPageToken", it) }
                    }
                )
                val page = post("/rest/api/3/changelog/bulkfetch", body)

                page.path("issueChangeLogs").forEach { log ->
                    val issueId = log.path("issueId").asString()
                    log.path("changeHistories").forEach { history ->
                        val at = JiraTimestamps.parse(history.path("created").asString())
                        history.path("items").forEach { item ->
                            if (item.path("fieldId").asString("") == "status" || item.path("field").asString("") == "status") {
                                transitions.add(
                                    JiraStatusTransition(
                                        issueId, at,
                                        item.path("from").asString(null),
                                        item.path("to").asString()
                                    )
                                )
                            }
                        }
                    }
                }

                nextPageToken = page.path("nextPageToken").asString(null)
            } while (nextPageToken != null)

        }

        return transitions.groupBy { it.issueId }.mapValues { (_, list) -> list.sortedBy { it.at } }

    }


    fun boardConfiguration(boardId: Long): JiraBoardConfiguration {

        val node = get("/rest/agile/1.0/board/$boardId/configuration")

        val columns = node.path("columnConfig").path("columns").items().map { column ->
            JiraBoardColumn(
                column.path("name").asString(),
                column.path("statuses").items().map { it.path("id").asString() }
            )
        }

        return JiraBoardConfiguration(
            node.path("id").asLong(boardId),
            node.path("name").asString(""),
            columns
        )

    }


    /**
     * The issues the board returns: those whose status is mapped to a board column and that the board's filter lets
     * through. Uses the software endpoint (token paging); falls back to the older agile endpoint (offset paging) if
     * the site does not have it.
     */
    fun boardIssues(boardId: Long): List<JiraIssue> {

        val issues = mutableListOf<JiraIssue>()
        var nextPageToken: String? = null

        do {
            val path = "/rest/software/1.0/board/$boardId/issue"
            val query = listOf("fields" to ISSUE_FIELDS, "maxResults" to "${properties.pageSize}") + tokenParam(nextPageToken)
            val page = try {
                get(path, query)
            } catch (e: JiraRequestException) {
                if (e.message?.contains("HTTP 404") == true && issues.isEmpty()) return boardIssuesFromAgileEndpoint(boardId)
                throw e
            }
            page.path("issues").forEach { issues.add(issue(it)) }
            nextPageToken = page.path("nextPageToken").asString(null)
        } while (nextPageToken != null)

        return issues

    }


    /** The releases (versions) of the board's project, dated or not, in Jira's order. Only a board that supports versions has any. */
    fun boardVersions(boardId: Long): List<JiraVersion> {

        val versions = mutableListOf<JiraVersion>()
        var startAt = 0

        do {
            val page = get("/rest/agile/1.0/board/$boardId/version", listOf("startAt" to "$startAt", "maxResults" to "50"))
            val values = page.path("values")
            values.forEach {
                versions.add(
                    JiraVersion(
                        it.path("name").asString(""),
                        it.path("releaseDate").asString(null)?.let { date -> java.time.LocalDate.parse(date) },
                        it.path("released").asBoolean(false)
                    )
                )
            }
            startAt += values.size()
        } while (!page.path("isLast").asBoolean(true) && values.size() > 0)

        return versions

    }


    private fun boardIssuesFromAgileEndpoint(boardId: Long): List<JiraIssue> {

        val issues = mutableListOf<JiraIssue>()
        var startAt = 0

        while (true) {
            val page = get(
                "/rest/agile/1.0/board/$boardId/issue",
                listOf("fields" to ISSUE_FIELDS, "startAt" to "$startAt", "maxResults" to "${properties.pageSize}")
            )
            val received = page.path("issues")
            received.forEach { issues.add(issue(it)) }
            startAt += received.size()
            if (received.size() == 0 || startAt >= page.path("total").asInt(0)) return issues
        }

    }


    /** Every board the token can see, without duplicates. */
    fun boards(): List<JiraBoard> {

        val boards = linkedMapOf<Long, JiraBoard>()

        var startAt = 0
        do {
            val page = get("/rest/agile/1.0/board", listOf("startAt" to "$startAt", "maxResults" to "50"))
            val values = page.path("values")
            values.forEach {
                val board = JiraBoard(it.path("id").asLong(), it.path("name").asString(""), it.path("type").asString(""))
                boards.putIfAbsent(board.id, board)
            }
            startAt += values.size()
        } while (!page.path("isLast").asBoolean(true) && values.size() > 0)

        return boards.values.toList()

    }


    /**
     * The saved filters the credential can see whose name contains [name] (all when blank), in name order, paged
     * until Jira has no more or [MAX_FILTER_PAGES] pages are read. The picker is searched by name, so a site with
     * more filters than the cap is narrowed by typing rather than by loading them all.
     */
    fun filters(name: String? = null): List<JiraFilter> {

        val filters = linkedMapOf<String, JiraFilter>()

        var startAt = 0
        var pages = 0
        do {
            val query = listOf("expand" to "jql", "orderBy" to "name", "startAt" to "$startAt", "maxResults" to "50") +
                (name?.trim()?.takeIf { it.isNotEmpty() }?.let { listOf("filterName" to it) } ?: emptyList())
            val page = get("/rest/api/3/filter/search", query)
            val values = page.path("values")
            values.forEach {
                val filter = filter(it)
                filters.putIfAbsent(filter.id, filter)
            }
            startAt += values.size()
            pages++
            val more = !page.path("isLast").asBoolean(true) && values.size() > 0
            if (more && pages >= MAX_FILTER_PAGES) {
                logger.warn("Jira has more than {} filters matching '{}'; showing the first {}", filters.size, name ?: "", filters.size)
                break
            }
        } while (more)

        return filters.values.toList()

    }


    /** One filter with its current JQL; a [JiraRequestException] with status 404 when it is gone or not visible. */
    fun filter(id: String): JiraFilter {

        return filter(get("/rest/api/3/filter/${encode(id)}"))

    }


    private fun filter(node: JsonNode): JiraFilter {

        return JiraFilter(
            node.path("id").asString(),
            node.path("name").asString(""),
            node.path("owner").path("displayName").asString(""),
            node.path("jql").asString("")
        )

    }


    private fun JsonNode.items(): List<JsonNode> {

        val out = mutableListOf<JsonNode>()
        this.forEach { out.add(it) }
        return out

    }


    private fun tokenParam(nextPageToken: String?): List<Pair<String, String>> {

        return nextPageToken?.let { listOf("nextPageToken" to it) } ?: emptyList()

    }


    private fun issue(node: JsonNode): JiraIssue {

        val fields = node.path("fields")
        val status = fields.path("status")

        return JiraIssue(
            id = node.path("id").asString(),
            key = node.path("key").asString(),
            summary = fields.path("summary").asString(""),
            issueType = fields.path("issuetype").path("name").asString(""),
            statusId = status.path("id").asString(),
            statusName = status.path("name").asString(""),
            created = JiraTimestamps.parse(fields.path("created").asString()),
            resolved = fields.path("resolutiondate").asString(null)?.let { JiraTimestamps.parse(it) }
        )

    }


    private fun get(path: String, query: List<Pair<String, String>> = emptyList()): JsonNode {

        return call("GET", path, query, null)

    }


    private fun post(path: String, body: String): JsonNode {

        return call("POST", path, emptyList(), body)

    }


    private fun call(
        method: String,
        path: String,
        query: List<Pair<String, String>>,
        body: String?,
        callTimeouts: HttpTimeouts = timeouts,
        callRetryPolicy: HttpRetryPolicy? = retryPolicy
    ): JsonNode {

        check(properties.baseUrl.isNotBlank()) { "amy.jira.base-url is not set" }

        val queryString = query.joinToString("&") { (name, value) -> "${encode(name)}=${encode(value)}" }
        val uri = URI.create(properties.baseUrl.trimEnd('/') + path + if (queryString.isEmpty()) "" else "?$queryString")

        val result = try {
            http.exchange(method, uri, headers(), body, callTimeouts, callRetryPolicy)
        } catch (e: UncheckedIOException) {
            throw JiraRequestException("Could not reach Jira at ${properties.baseUrl} (${e.cause?.javaClass?.simpleName})", e)
        }

        return when {
            result.isSuccess -> json.readTree(result.body)
            result.status == 401 || result.status == 403 -> {
                logger.error(
                    "Jira rejected amy's credentials: HTTP {} from {} {} signing in as {}. Check amy.jira.email and the AMY_JIRA_TOKEN secret.",
                    result.status, method, path, properties.email
                )
                throw JiraCredentialException(result.status, properties.email)
            }
            result.status == 429 -> throw JiraRequestException(
                "Jira is throttling amy (HTTP 429 from $method $path) and the retries are used up",
                status = 429
            )
            result.status == 400 -> {
                val explanation = errorMessages(result.body)
                throw JiraRequestException(
                    "Jira refused the request (HTTP 400 from $method $path): $explanation",
                    status = 400,
                    jiraMessage = explanation
                )
            }
            else -> throw JiraRequestException("Jira answered HTTP ${result.status} to $method $path", status = result.status)
        }

    }


    /** Jira's own explanation of a 400: its `errorMessages` (and per-field `errors`), or a fallback. */
    private fun errorMessages(body: String?): String {

        val node = try {
            json.readTree(body ?: "")
        } catch (e: RuntimeException) {
            return "no explanation given"
        }
        val messages = mutableListOf<String>()
        node.path("errorMessages").forEach { messages.add(it.asString()) }
        node.path("errors").forEach { messages.add(it.asString()) }

        return messages.joinToString(" ").ifBlank { "no explanation given" }

    }


    private fun headers(): Map<String, String> {

        val credentials = "${properties.email}:${properties.token}".toByteArray(StandardCharsets.UTF_8)

        return mapOf(
            "Authorization" to "Basic " + Base64.getEncoder().encodeToString(credentials),
            "Accept" to "application/json"
        )

    }


    private fun encode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8)


    companion object {

        private const val ISSUE_FIELDS = "summary,issuetype,status,created,resolutiondate"

        private const val MAX_FILTER_PAGES = 20

        private const val BULK_CHANGELOG_BATCH = 1000

        private const val BULK_CHANGELOG_PAGE = 1000

    }


}
