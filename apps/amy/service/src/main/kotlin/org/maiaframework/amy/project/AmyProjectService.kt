package org.maiaframework.amy.project

import org.maiaframework.amy.jira.JiraBoard
import org.maiaframework.amy.jira.JiraClient
import org.maiaframework.amy.user.UserGroupEntity
import org.maiaframework.amy.user.UserGroupEntityFilters
import org.maiaframework.amy.user.UserGroupMembershipEntity
import org.maiaframework.amy.user.UserGroupMembershipRepo
import org.maiaframework.amy.user.UserGroupRepo
import org.maiaframework.amy.jira.JiraProjectAllowlistEntryRepo
import org.maiaframework.common.logging.getLogger
import org.maiaframework.domain.auth.Authority
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID


/** The caller asked for something amy refuses: a message the person can act on. Maps to HTTP 400. */
class AmyProjectRequestException(message: String) : RuntimeException(message)


/** The request clashes with something that already exists (e.g. a project of the same name). Maps to HTTP 409. */
class AmyProjectConflictException(message: String) : RuntimeException(message)


data class BoardColumns(val columns: List<String>, val defaultStartColumn: String?)


data class ScopeSummary(val issuesInScope: Int, val issuesOnBoard: Int?)


data class AmyProjectSummary(val id: UUID, val name: String, val jiraProjectKeys: List<String>)


data class NewAmyProject(
    val name: String,
    val jiraProjectKeys: List<String>,
    val jql: String?,
    val boardId: Long,
    val startColumn: String,
    val doneColumn: String
)


/**
 * Everything the create-project page needs from Jira and the database. Jira is only ever asked for things inside the
 * Jira projects a system admin has allowlisted, and every request naming a key outside the allowlist is refused here,
 * whatever the browser sent.
 */
@Service
class AmyProjectService(
    private val jira: JiraClient,
    private val allowlistRepo: JiraProjectAllowlistEntryRepo,
    private val amyProjectRepo: AmyProjectRepo,
    private val writer: AmyProjectWriter,
    private val groupProjectLinkRepo: GroupProjectLinkRepo,
    private val userGroupMembershipRepo: UserGroupMembershipRepo
) {


    fun allowlistedKeys(): List<String> {

        return this.allowlistRepo.findAllAsSequence().map { it.jiraProjectKey }.sorted().toList()

    }


    fun boards(requestedKeys: List<String>): List<JiraBoard> {

        return this.jira.boards(checkedKeys(requestedKeys))

    }


    fun columns(boardId: Long): BoardColumns {

        val names = this.jira.boardConfiguration(boardId).columns
            .filter { it.statusIds.isNotEmpty() }
            .map { it.name }

        return BoardColumns(names, names.firstOrNull { it == DEFAULT_START_COLUMN })

    }


    fun scopeSummary(requestedKeys: List<String>, jql: String?, boardId: Long?): ScopeSummary {

        val inScope = this.jira.searchIssues(ScopeJql.of(checkedKeys(requestedKeys), jql)).map { it.id }.toSet()

        val onBoard = boardId?.let { id ->
            this.jira.boardIssues(id).count { it.id in inScope }
        }

        return ScopeSummary(inScope.size, onBoard)

    }


    /**
     * Creates the Amy project, an admin group named after it carrying AMY_PROJECT_ADMIN, the creator as that group's
     * first member, and the link between them. Everything Jira has to confirm is confirmed first, so a Jira failure
     * leaves nothing saved.
     */
    fun create(request: NewAmyProject, creator: UUID): AmyProjectSummary {

        val name = request.name.trim()
        if (name.isEmpty()) throw AmyProjectRequestException("Give the project a name.")
        if (this.amyProjectRepo.existsByName(name)) throw AmyProjectConflictException("A project named '$name' already exists.")

        val keys = checkedKeys(request.jiraProjectKeys)

        if (this.jira.boards(keys).none { it.id == request.boardId }) {
            throw AmyProjectRequestException("That board does not belong to the chosen Jira projects.")
        }

        val columns = columns(request.boardId).columns
        val start = columns.indexOf(request.startColumn)
        val done = columns.indexOf(request.doneColumn)
        if (start < 0) throw AmyProjectRequestException("The Start column '${request.startColumn}' is not a column of the board.")
        if (done < 0) throw AmyProjectRequestException("The Done column '${request.doneColumn}' is not a column of the board.")
        if (start >= done) throw AmyProjectRequestException("The Start column must come before the Done column.")

        val entity = AmyProjectEntity.newInstance(
            boardId = request.boardId,
            createdBy = creator,
            doneColumn = request.doneColumn,
            jiraProjectKeys = keys,
            jql = request.jql?.trim()?.ifEmpty { null },
            name = name,
            startColumn = request.startColumn
        )

        this.writer.save(entity, "$name admins")

        return AmyProjectSummary(entity.id, entity.name, entity.jiraProjectKeys)

    }


    /** A system admin may open any project; everyone else sees the projects linked to the groups they belong to. */
    fun projectsFor(userId: UUID, isSystemAdmin: Boolean): List<AmyProjectSummary> {

        val projects = if (isSystemAdmin) {
            this.amyProjectRepo.findAllAsSequence().toList()
        } else {
            val groupIds = this.userGroupMembershipRepo.findByUser(userId).map { it.userGroup }
            val projectIds = groupIds.flatMap { this.groupProjectLinkRepo.findByUserGroup(it) }.map { it.amyProject }.toSet()
            projectIds.mapNotNull { this.amyProjectRepo.findByPrimaryKeyOrNull(it) }
        }

        return projects.sortedBy { it.name.lowercase() }.map { AmyProjectSummary(it.id, it.name, it.jiraProjectKeys) }

    }


    private fun checkedKeys(requested: List<String>): List<String> {

        val keys = requested.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (keys.isEmpty()) throw AmyProjectRequestException("Choose at least one Jira project.")

        val allowed = allowlistedKeys().toSet()
        val refused = keys.filter { it !in allowed }
        if (refused.isNotEmpty()) {
            throw AmyProjectRequestException("Jira project ${refused.joinToString(", ")} is not on the allowlist.")
        }

        return keys

    }


    companion object {

        const val DEFAULT_START_COLUMN = "In Progress"

    }


}


/** The database half of creating a project, in one transaction. */
@Service
class AmyProjectWriter(
    private val amyProjectRepo: AmyProjectRepo,
    private val userGroupRepo: UserGroupRepo,
    private val userGroupMembershipRepo: UserGroupMembershipRepo,
    private val groupProjectLinkRepo: GroupProjectLinkRepo
) {


    private val logger = getLogger<AmyProjectWriter>()


    @Transactional
    fun save(project: AmyProjectEntity, adminGroupName: String) {

        if (this.userGroupRepo.findAllBy(UserGroupEntityFilters().name `eq` adminGroupName).isNotEmpty()) {
            throw AmyProjectConflictException("A user group named '$adminGroupName' already exists.")
        }

        this.amyProjectRepo.insert(project)

        val group = UserGroupEntity.newInstance(
            authorities = listOf(Authority("AMY_PROJECT_ADMIN")),
            description = "Administrators of the project '${project.name}'",
            name = adminGroupName
        )
        this.userGroupRepo.insert(group)
        this.userGroupMembershipRepo.insert(UserGroupMembershipEntity.newInstance(user = project.createdBy, userGroup = group.id))
        this.groupProjectLinkRepo.insert(GroupProjectLinkEntity.newInstance(amyProject = project.id, userGroup = group.id))

        logger.info("Created Amy project '{}' with admin group '{}'", project.name, adminGroupName)

    }


}


/** The JQL that bounds an Amy project: its Jira projects, plus the optional JQL with any ORDER BY removed. */
object ScopeJql {


    private val ORDER_BY = Regex("\\border\\s+by\\b.*$", RegexOption.IGNORE_CASE)


    fun of(keys: List<String>, jql: String?): String {

        val projects = "project in (${keys.joinToString(", ") { "\"$it\"" }})"
        val extra = jql?.replace(ORDER_BY, "")?.trim().orEmpty()

        return if (extra.isEmpty()) projects else "$projects AND ($extra)"

    }


}
