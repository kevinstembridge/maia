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
import java.time.Instant
import java.util.UUID


/** The caller asked for something amy refuses: a message the person can act on. Maps to HTTP 400. */
class AmyProjectRequestException(message: String) : RuntimeException(message)


/** The request clashes with something that already exists (e.g. a project of the same name). Maps to HTTP 409. */
class AmyProjectConflictException(message: String) : RuntimeException(message)


data class BoardColumns(val columns: List<String>, val defaultStartColumn: String?)


data class ScopeSummary(val issuesInScope: Int, val issuesOnBoard: Int?)


data class AmyProjectSummary(val id: UUID, val name: String, val jiraProjectKeys: List<String>, val canAdmin: Boolean)


/** A project as stored, for the settings page. Keys that have left the allowlist are listed apart so the page can say so. */
data class AmyProjectDetails(
    val id: UUID,
    val name: String,
    val jiraProjectKeys: List<String>,
    val disallowedJiraProjectKeys: List<String>,
    val jql: String?,
    val boardId: Long,
    val startColumn: String,
    val doneColumn: String
)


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
    private val projectAccessService: ProjectAccessService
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

        val valid = validated(request, existingId = null)

        val entity = AmyProjectEntity.newInstance(
            boardId = valid.boardId,
            createdBy = creator,
            doneColumn = valid.doneColumn,
            jiraProjectKeys = valid.jiraProjectKeys,
            jql = valid.jql,
            name = valid.name,
            startColumn = valid.startColumn
        )

        this.writer.save(entity, "${valid.name} admins")

        return AmyProjectSummary(entity.id, entity.name, entity.jiraProjectKeys, canAdmin = true)

    }


    /** The project as stored, with the keys that have left the allowlist listed apart. */
    fun details(projectId: UUID): AmyProjectDetails {

        val project = findProject(projectId)
        val allowed = allowlistedKeys().toSet()

        return AmyProjectDetails(
            id = project.id,
            name = project.name,
            jiraProjectKeys = project.jiraProjectKeys.filter { it in allowed },
            disallowedJiraProjectKeys = project.jiraProjectKeys.filter { it !in allowed },
            jql = project.jql,
            boardId = project.boardId,
            startColumn = project.startColumn,
            doneColumn = project.doneColumn
        )

    }


    /** Saves changed details after the same checks as creation. Keys no longer on the allowlist must be dropped to save. */
    fun update(projectId: UUID, request: NewAmyProject): AmyProjectSummary {

        val project = findProject(projectId)
        val valid = validated(request, existingId = projectId)

        this.writer.update(project, valid)

        return AmyProjectSummary(project.id, valid.name, valid.jiraProjectKeys, canAdmin = true)

    }


    /** Deletes the project, its links, and the groups linked only to it with their memberships. */
    fun delete(projectId: UUID) {

        findProject(projectId)
        this.writer.delete(projectId)

    }


    private fun findProject(projectId: UUID): AmyProjectEntity {

        return this.amyProjectRepo.findByPrimaryKeyOrNull(projectId)
            ?: throw AmyProjectNotFoundException(ProjectAccessService.NOT_FOUND_MESSAGE)

    }


    /** Everything Jira has to confirm, and every rule a saved project must meet, whether it is new or being edited. */
    private fun validated(request: NewAmyProject, existingId: UUID?): NewAmyProject {

        val name = request.name.trim()
        if (name.isEmpty()) throw AmyProjectRequestException("Give the project a name.")
        val sameName = this.amyProjectRepo.findOneOrNullByName(name)
        if (sameName != null && sameName.id != existingId) throw AmyProjectConflictException("A project named '$name' already exists.")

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

        return NewAmyProject(name, keys, request.jql?.trim()?.ifEmpty { null }, request.boardId, request.startColumn, request.doneColumn)

    }


    /** A system admin may open and administer any project; everyone else sees the projects their linked groups give access to. */
    fun projectsFor(userId: UUID, isSystemAdmin: Boolean): List<AmyProjectSummary> {

        if (isSystemAdmin) {
            return this.amyProjectRepo.findAllAsSequence().toList().sortedBy { it.name.lowercase() }
                .map { AmyProjectSummary(it.id, it.name, it.jiraProjectKeys, canAdmin = true) }
        }

        return this.projectAccessService.accessByProject(userId).mapNotNull { (projectId, access) ->
            this.amyProjectRepo.findByPrimaryKeyOrNull(projectId)?.let {
                AmyProjectSummary(it.id, it.name, it.jiraProjectKeys, access.canAdmin)
            }
        }.sortedBy { it.name.lowercase() }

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
    fun update(project: AmyProjectEntity, details: NewAmyProject) {

        this.amyProjectRepo.setFields(AmyProjectEntityUpdater.forPrimaryKey(project.id, project.version) {
            name(details.name)
            jiraProjectKeys(details.jiraProjectKeys)
            jql(details.jql)
            boardId(details.boardId)
            startColumn(details.startColumn)
            doneColumn(details.doneColumn)
            lastModifiedTimestamp(Instant.now())
        })

        logger.info("Updated Amy project '{}'", details.name)

    }


    /** Removes the project and its links; a linked group goes too (with its memberships) unless another project also uses it. */
    @Transactional
    fun delete(projectId: UUID) {

        val links = this.groupProjectLinkRepo.findByAmyProject(projectId)

        links.forEach { this.groupProjectLinkRepo.deleteByPrimaryKey(it.id) }

        links.map { it.userGroup }.distinct()
            .filter { !this.groupProjectLinkRepo.existsByUserGroup(it) }
            .forEach { groupId ->
                this.userGroupMembershipRepo.findByUserGroup(groupId).forEach { this.userGroupMembershipRepo.deleteByPrimaryKey(it.id) }
                this.userGroupRepo.deleteByPrimaryKey(groupId)
            }

        this.amyProjectRepo.deleteByPrimaryKey(projectId)

        logger.info("Deleted Amy project {}", projectId)

    }


    @Transactional
    fun save(project: AmyProjectEntity, adminGroupName: String) {

        if (this.userGroupRepo.findAllBy(UserGroupEntityFilters().name `eq` adminGroupName).isNotEmpty()) {
            throw AmyProjectConflictException("A user group named '$adminGroupName' already exists.")
        }

        this.amyProjectRepo.insert(project)

        val group = UserGroupEntity.newInstance(
            authorities = listOf(Authority(AmyAuthorities.PROJECT_ADMIN)),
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
