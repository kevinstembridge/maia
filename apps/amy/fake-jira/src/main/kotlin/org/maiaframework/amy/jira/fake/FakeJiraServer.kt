package org.maiaframework.amy.jira.fake

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import tools.jackson.databind.JsonNode
import tools.jackson.databind.node.ArrayNode
import tools.jackson.databind.node.ObjectNode
import tools.jackson.module.kotlin.jacksonObjectMapper
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors


/** A response that replaces the normal answer to a request, for scripting failures such as 429 then success. */
class ScriptedResponse(
    val status: Int,
    val headers: Map<String, String> = emptyMap(),
    val body: String = "",
    /** Hold the answer this long first, to make a client time out. */
    val hangMillis: Long = 0,
    /** Close the connection without answering at all, like a network failure. */
    val dropConnection: Boolean = false
)


class RecordedRequest(val method: String, val path: String, val query: String?, val authorized: Boolean)


/**
 * Speaks the part of the Jira Cloud REST API that amy reads, over the data in a [FakeJiraSite]. It requires the same
 * Basic credentials a real site would, and it can be scripted to fail: see [script].
 *
 * Deliberately like the real thing in the ways that matter to amy: search and board issues page by token and carry
 * no total; `expand=changelog` returns only the newest [EXPAND_CHANGELOG_CAP] entries per issue; the bulk changelog
 * returns the complete history, filtered by `fieldIds`.
 */
class FakeJiraServer(
    @Volatile var site: FakeJiraSite,
    private val email: String = DEFAULT_EMAIL,
    private val token: String = DEFAULT_TOKEN,
    /** 0 picks a free port, which is what tests want; a fixed port lets an app be configured to point at it. */
    port: Int = 0
) : AutoCloseable {


    private val mapper = jacksonObjectMapper()


    private val server: HttpServer = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0)


    private val scripts = LinkedHashMap<String, ArrayDeque<ScriptedResponse>>()


    val requests = CopyOnWriteArrayList<RecordedRequest>()


    /** Held before every answer, so a test can make two requests overlap. */
    @Volatile
    var responseDelayMillis = 0L


    /**
     * When set, a filter id the site does not define is answered as a filter with this JQL instead of a 404. For running
     * the app by hand against data that was set up against a real Jira, whose filter ids the fake cannot know. Tests
     * leave it null so an unknown filter is still a 404.
     */
    @Volatile
    var unknownFilterJql: String? = null


    /** When false the software board-issues endpoint answers 404, so a client must fall back to the agile one. */
    @Volatile
    var softwareBoardIssueEndpointEnabled = true


    val baseUrl: String get() = "http://127.0.0.1:${server.address.port}"


    init {
        server.createContext("/") { exchange -> handleSafely(exchange) }
        server.executor = Executors.newFixedThreadPool(4)
        server.start()
    }


    /** The next requests whose path starts with [pathPrefix] get these responses, in order; then normal service resumes. */
    fun script(pathPrefix: String, vararg responses: ScriptedResponse) {

        synchronized(scripts) {
            scripts.getOrPut(pathPrefix) { ArrayDeque() }.addAll(responses)
        }

    }


    /** Drops any scripted responses not yet used, so one test's failure script cannot leak into the next. */
    fun clearScripts() {

        synchronized(scripts) {
            scripts.clear()
        }

    }


    fun requestsTo(pathPrefix: String): List<RecordedRequest> = requests.filter { it.path.startsWith(pathPrefix) }


    override fun close() {

        server.stop(0)
        (server.executor as? java.util.concurrent.ExecutorService)?.shutdownNow()

    }


    private fun handleSafely(exchange: HttpExchange) {

        try {
            handle(exchange)
        } catch (e: Exception) {
            respond(exchange, 500, mapOf("errorMessages" to listOf("fake jira failed: ${e.javaClass.simpleName}: ${e.message}")))
        } finally {
            exchange.close()
        }

    }


    private fun handle(exchange: HttpExchange) {

        val method = exchange.requestMethod
        val path = exchange.requestURI.path
        val query = exchange.requestURI.rawQuery
        val authorized = exchange.requestHeaders.getFirst("Authorization") == expectedAuthorization()
        val body = exchange.requestBody.readBytes().toString(StandardCharsets.UTF_8)

        requests.add(RecordedRequest(method, path, query, authorized))

        if (responseDelayMillis > 0) Thread.sleep(responseDelayMillis)

        scriptedResponseFor(path)?.let { scripted ->
            if (scripted.hangMillis > 0) Thread.sleep(scripted.hangMillis)
            if (scripted.dropConnection) return
            scripted.headers.forEach { (name, value) -> exchange.responseHeaders.add(name, value) }
            respondRaw(exchange, scripted.status, scripted.body)
            return
        }

        if (!authorized) {
            respond(exchange, 401, mapOf("errorMessages" to listOf("You are not authenticated.")))
            return
        }

        val params = parseQuery(query)

        when {
            method == "GET" && path == "/rest/api/3/myself" -> respond(exchange, 200, mapOf("accountId" to "fake-account", "displayName" to "Amy"))
            method == "GET" && path == "/rest/api/3/search/jql" -> respond(exchange, 200, search(params))
            method == "POST" && path == "/rest/api/3/changelog/bulkfetch" -> respond(exchange, 200, bulkChangelog(mapper.readTree(body)))
            method == "GET" && path == "/rest/api/3/filter/search" -> respond(exchange, 200, filterSearch(params))
            method == "GET" && FILTER_BY_ID.matches(path) -> {
                val id = path.substringAfterLast('/')
                val found = site.filters.firstOrNull { it.id == id }
                    ?: unknownFilterJql?.let { FakeFilter(id, "Filter $id", "Amy (fake)", it) }
                if (found == null) respond(exchange, 404, mapOf("errorMessages" to listOf("The filter was not found or you do not have permission to see it.")))
                else respond(exchange, 200, filterNode(found))
            }
            method == "GET" && path == "/rest/agile/1.0/board" -> respond(exchange, 200, boards(params))
            method == "GET" && BOARD_CONFIGURATION.matches(path) -> boardOr404(exchange, path) { respond(exchange, 200, boardConfiguration(it)) }
            method == "GET" && SOFTWARE_BOARD_ISSUES.matches(path) ->
                if (softwareBoardIssueEndpointEnabled) boardOr404(exchange, path) { respond(exchange, 200, softwareBoardIssues(it, params)) }
                else respond(exchange, 404, mapOf("errorMessages" to listOf("Not found")))
            method == "GET" && BOARD_VERSIONS.matches(path) -> boardOr404(exchange, path) { respond(exchange, 200, boardVersions(it, params)) }
            method == "GET" && AGILE_BOARD_ISSUES.matches(path) -> boardOr404(exchange, path) { respond(exchange, 200, agileBoardIssues(it, params)) }
            else -> respond(exchange, 404, mapOf("errorMessages" to listOf("No such endpoint: $method $path")))
        }

    }


    private fun scriptedResponseFor(path: String): ScriptedResponse? {

        synchronized(scripts) {
            val entry = scripts.entries.firstOrNull { path.startsWith(it.key) && it.value.isNotEmpty() } ?: return null
            return entry.value.removeFirst()
        }

    }


    private fun expectedAuthorization(): String {

        return "Basic " + Base64.getEncoder().encodeToString("$email:$token".toByteArray(StandardCharsets.UTF_8))

    }


    private fun boardOr404(exchange: HttpExchange, path: String, action: (FakeBoard) -> Unit) {

        val boardId = Regex("/board/(\\d+)").find(path)!!.groupValues[1].toLong()
        val board = site.boards.firstOrNull { it.id == boardId }

        if (board == null) {
            respond(exchange, 404, mapOf("errorMessages" to listOf("Board does not exist or you do not have permission to see it.")))
        } else {
            action(board)
        }

    }


    // ---- search ------------------------------------------------------------------------------------------------


    private fun search(params: Map<String, String>): JsonNode {

        val matching = issuesMatching(params["jql"] ?: "")
        val expandChangelog = params["expand"]?.split(',')?.contains("changelog") == true

        return pageByToken(matching, params) { issue ->
            issueNode(issue).also { node ->
                if (expandChangelog) {
                    val newest = histories(issue).takeLast(EXPAND_CHANGELOG_CAP)
                    val changelog = node.putObject("changelog")
                    val array = changelog.putArray("histories")
                    newest.forEach { array.add(it) }
                }
            }
        }

    }


    private fun issuesMatching(jql: String): List<FakeIssue> {

        val projectKeys = valuesOf("project", jql)
        val issueTypes = valuesOf("issuetype", jql)

        return site.issues
            .filter { projectKeys == null || it.projectKey in projectKeys }
            .filter { issueTypes == null || it.issueType in issueTypes }
            .sortedBy { it.id.toLong() }

    }


    /** Reads `field = X` or `field in (X, Y)` out of the JQL; null when the JQL does not mention the field. */
    private fun valuesOf(field: String, jql: String): Set<String>? {

        val match = Regex("$field\\s*(?:=|in)\\s*\\(?([^)]*?)\\)?(?:\\s+(?:and|or|order)\\b|$)", RegexOption.IGNORE_CASE)
            .find(jql) ?: return null

        return match.groupValues[1].split(',').map { it.trim().trim('"', '\'') }.filter { it.isNotEmpty() }.toSet()

    }


    private fun pageByToken(
        all: List<FakeIssue>,
        params: Map<String, String>,
        render: (FakeIssue) -> ObjectNode
    ): ObjectNode {

        val maxResults = (params["maxResults"]?.toIntOrNull() ?: 50).coerceIn(1, 5000)
        val offset = params["nextPageToken"]?.removePrefix("p:")?.toIntOrNull() ?: 0
        val page = all.drop(offset).take(maxResults)
        val isLast = offset + page.size >= all.size

        return mapper.createObjectNode().also { result ->
            val issues = result.putArray("issues")
            page.forEach { issues.add(render(it)) }
            if (!isLast) result.put("nextPageToken", "p:${offset + page.size}")
            result.put("isLast", isLast)
        }

    }


    private fun issueNode(issue: FakeIssue): ObjectNode {

        return mapper.createObjectNode().also { node ->
            node.put("id", issue.id)
            node.put("key", issue.key)
            node.putObject("fields").also { fields ->
                fields.put("summary", issue.summary)
                fields.putObject("issuetype").put("name", issue.issueType)
                fields.putObject("status").also { it.put("id", issue.statusId); it.put("name", site.statusName(issue.statusId)) }
                fields.put("created", jiraTimestamp(issue.created))
                fields.put("resolutiondate", issue.resolved?.let { jiraTimestamp(it) })
            }
        }

    }


    // ---- changelog ---------------------------------------------------------------------------------------------


    private class History(val issue: FakeIssue, val node: ObjectNode, val isStatus: Boolean)


    private fun allHistories(issue: FakeIssue): List<History> {

        // Like real Jira, the changelog does not record creation: the first transition (from no status) is the
        // issue's initial status, which is known from `created` and the first real change's `from`.
        val statusEntries = issue.transitions.filter { it.fromStatusId != null }.mapIndexed { index, transition ->
            History(issue, historyNode("${issue.id}-s$index", transition.at, statusItem(transition)), isStatus = true)
        }

        val lastAt = issue.transitions.lastOrNull()?.at ?: issue.created
        val otherEntries = (1..issue.otherChangelogEntries).map { n ->
            History(issue, historyNode("${issue.id}-o$n", lastAt.plusSeconds(60L * n), labelItem(n)), isStatus = false)
        }

        return statusEntries + otherEntries

    }


    private fun histories(issue: FakeIssue): List<ObjectNode> = allHistories(issue).map { it.node }


    private fun historyNode(id: String, at: Instant, item: ObjectNode): ObjectNode {

        return mapper.createObjectNode().also { node ->
            node.put("id", id)
            node.putObject("author").put("displayName", "Test User")
            node.put("created", jiraTimestamp(at))
            node.putArray("items").add(item)
        }

    }


    private fun statusItem(transition: FakeTransition): ObjectNode {

        return mapper.createObjectNode().also { item ->
            item.put("field", "status")
            item.put("fieldId", "status")
            item.put("from", transition.fromStatusId)
            item.put("fromString", transition.fromStatusId?.let { site.statusName(it) })
            item.put("to", transition.toStatusId)
            item.put("toString", site.statusName(transition.toStatusId))
        }

    }


    private fun labelItem(n: Int): ObjectNode {

        return mapper.createObjectNode().also { item ->
            item.put("field", "labels")
            item.put("fieldId", "labels")
            item.put("fromString", "label-${n - 1}")
            item.put("toString", "label-$n")
        }

    }


    private fun stringsAt(node: JsonNode, name: String): List<String> {

        val out = mutableListOf<String>()
        node.path(name).forEach { out.add(it.asString()) }
        return out

    }


    private fun bulkChangelog(request: JsonNode): JsonNode {

        val requested = stringsAt(request, "issueIdsOrKeys")
        val fieldIds = stringsAt(request, "fieldIds").toSet()
        val maxResults = request.path("maxResults").asInt(1000).coerceIn(1, 10000)
        val offset = request.path("nextPageToken").asString("").removePrefix("p:").toIntOrNull() ?: 0

        val entries = requested
            .mapNotNull { idOrKey -> site.issues.firstOrNull { it.id == idOrKey || it.key == idOrKey } }
            .flatMap { allHistories(it) }
            .filter { fieldIds.isEmpty() || (it.isStatus && "status" in fieldIds) }

        val page = entries.drop(offset).take(maxResults)
        val isLast = offset + page.size >= entries.size

        return mapper.createObjectNode().also { result ->
            val logs = result.putArray("issueChangeLogs")
            page.groupBy { it.issue }.forEach { (issue, histories) ->
                logs.addObject().also { log ->
                    log.put("issueId", issue.id)
                    log.putArray("changeHistories").also { array ->
                        // Like real Jira, the bulk changelog gives `created` as epoch milliseconds, not ISO text
                        histories.forEach { history ->
                            val copy = history.node.deepCopy()
                            copy.put("created", java.time.OffsetDateTime.parse(copy.path("created").asString(), JIRA_TIMESTAMP).toInstant().toEpochMilli())
                            array.add(copy)
                        }
                    }
                }
            }
            if (!isLast) result.put("nextPageToken", "p:${offset + page.size}")
        }

    }


    // ---- filters -----------------------------------------------------------------------------------------------


    private fun filterSearch(params: Map<String, String>): JsonNode {

        val name = params["filterName"]?.trim().orEmpty()
        val matching = site.filters.filter { name.isEmpty() || it.name.contains(name, ignoreCase = true) }
        val startAt = params["startAt"]?.toIntOrNull() ?: 0
        val maxResults = (params["maxResults"]?.toIntOrNull() ?: 50).coerceIn(1, 50)
        val page = matching.drop(startAt).take(maxResults)

        return mapper.createObjectNode().also { result ->
            result.put("maxResults", maxResults)
            result.put("startAt", startAt)
            result.put("total", matching.size)
            result.put("isLast", startAt + page.size >= matching.size)
            val values = result.putArray("values")
            page.forEach { values.add(filterNode(it)) }
        }

    }


    private fun filterNode(filter: FakeFilter): ObjectNode {

        return mapper.createObjectNode().also {
            it.put("id", filter.id)
            it.put("name", filter.name)
            it.putObject("owner").put("displayName", filter.owner)
            it.put("jql", filter.jql)
        }

    }


    // ---- boards ------------------------------------------------------------------------------------------------


    private fun boards(params: Map<String, String>): JsonNode {

        val projectKeys = params["projectKeyOrId"]?.split(',')?.map { it.trim() }?.toSet()
        val matching = site.boards.filter { projectKeys == null || it.projectKeys.any { key -> key in projectKeys } }
        val startAt = params["startAt"]?.toIntOrNull() ?: 0
        val maxResults = (params["maxResults"]?.toIntOrNull() ?: 50).coerceIn(1, 50)
        val page = matching.drop(startAt).take(maxResults)

        return mapper.createObjectNode().also { result ->
            result.put("maxResults", maxResults)
            result.put("startAt", startAt)
            result.put("isLast", startAt + page.size >= matching.size)
            val values = result.putArray("values")
            page.forEach { board ->
                values.addObject().also {
                    it.put("id", board.id)
                    it.put("name", board.name)
                    it.put("type", board.type)
                }
            }
        }

    }


    private fun boardConfiguration(board: FakeBoard): JsonNode {

        return mapper.createObjectNode().also { result ->
            result.put("id", board.id)
            result.put("name", board.name)
            result.put("type", board.type)
            result.putObject("filter").put("id", "10000")
            val config = result.putObject("columnConfig")
            config.put("constraintType", "none")
            val columns = config.putArray("columns")
            board.columns.forEach { column ->
                columns.addObject().also { node ->
                    node.put("name", column.name)
                    val statuses = node.putArray("statuses")
                    column.statusIds.forEach { statuses.addObject().put("id", it).put("self", "$baseUrl/rest/api/3/status/$it") }
                }
            }
        }

    }


    private fun boardVersions(board: FakeBoard, params: Map<String, String>): JsonNode {

        val startAt = params["startAt"]?.toIntOrNull() ?: 0
        val maxResults = (params["maxResults"]?.toIntOrNull() ?: 50).coerceIn(1, 50)
        val page = board.versions.drop(startAt).take(maxResults)

        return mapper.createObjectNode().also { result ->
            result.put("maxResults", maxResults)
            result.put("startAt", startAt)
            result.put("isLast", startAt + page.size >= board.versions.size)
            val values = result.putArray("values")
            page.forEach { version ->
                values.addObject().also {
                    it.put("name", version.name)
                    it.put("released", version.released)
                    version.releaseDate?.let { date -> it.put("releaseDate", date) }
                }
            }
        }

    }


    private fun issuesOnBoard(board: FakeBoard): List<FakeIssue> {

        val mappedStatusIds = board.columns.flatMap { it.statusIds }.toSet()

        return site.issues
            .filter { it.projectKey in board.projectKeys }
            .filter { it.statusId in mappedStatusIds }
            .filter { it.issueType !in board.excludedIssueTypes }
            .sortedBy { it.id.toLong() }

    }


    private fun softwareBoardIssues(board: FakeBoard, params: Map<String, String>): JsonNode {

        return pageByToken(issuesOnBoard(board), params) { issueNode(it) }

    }


    private fun agileBoardIssues(board: FakeBoard, params: Map<String, String>): JsonNode {

        val all = issuesOnBoard(board)
        val startAt = params["startAt"]?.toIntOrNull() ?: 0
        val maxResults = (params["maxResults"]?.toIntOrNull() ?: 50).coerceIn(1, 1000)
        val page = all.drop(startAt).take(maxResults)

        return mapper.createObjectNode().also { result ->
            result.put("startAt", startAt)
            result.put("maxResults", maxResults)
            result.put("total", all.size)
            val issues = result.putArray("issues")
            page.forEach { issues.add(issueNode(it)) }
        }

    }


    // ---- plumbing ----------------------------------------------------------------------------------------------


    private fun parseQuery(rawQuery: String?): Map<String, String> {

        if (rawQuery.isNullOrEmpty()) return emptyMap()

        return rawQuery.split('&').filter { it.isNotEmpty() }.associate { pair ->
            val name = URLDecoder.decode(pair.substringBefore('='), StandardCharsets.UTF_8)
            val value = URLDecoder.decode(pair.substringAfter('=', ""), StandardCharsets.UTF_8)
            name to value
        }

    }


    private fun respond(exchange: HttpExchange, status: Int, body: Any) {

        respondRaw(exchange, status, mapper.writeValueAsString(body))

    }


    private fun respondRaw(exchange: HttpExchange, status: Int, body: String) {

        val bytes = body.toByteArray(StandardCharsets.UTF_8)
        exchange.responseHeaders.add("Content-Type", "application/json")
        exchange.sendResponseHeaders(status, if (bytes.isEmpty()) -1 else bytes.size.toLong())
        if (bytes.isNotEmpty()) exchange.responseBody.write(bytes)

    }


    companion object {

        const val DEFAULT_EMAIL = "amy@example.test"
        const val DEFAULT_TOKEN = "fake-token-not-a-secret"

        /** Jira caps the changelog that comes back with `expand=changelog`; the current cap is documented as 40. */
        const val EXPAND_CHANGELOG_CAP = 40

        private val FILTER_BY_ID = Regex("/rest/api/3/filter/\\d+")
        private val BOARD_CONFIGURATION = Regex("/rest/agile/1\\.0/board/\\d+/configuration")
        private val SOFTWARE_BOARD_ISSUES = Regex("/rest/software/1\\.0/board/\\d+/issue")
        private val BOARD_VERSIONS = Regex("/rest/agile/1\\.0/board/\\d+/version")
        private val AGILE_BOARD_ISSUES = Regex("/rest/agile/1\\.0/board/\\d+/issue")

        private val JIRA_TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSxx").withZone(ZoneOffset.UTC)

        fun jiraTimestamp(instant: Instant): String = JIRA_TIMESTAMP.format(instant)

    }


}
