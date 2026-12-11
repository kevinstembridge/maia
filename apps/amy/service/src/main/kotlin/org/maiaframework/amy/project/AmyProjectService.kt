package org.maiaframework.amy.project

import org.maiaframework.amy.jira.JiraBoard
import org.maiaframework.amy.jira.JiraClient
import org.maiaframework.amy.jira.JiraFilter
import org.maiaframework.amy.jira.JiraIssue
import org.maiaframework.amy.jira.JiraRequestException
import org.maiaframework.amy.user.UserGroupEntity
import org.maiaframework.amy.user.UserGroupEntityFilters
import org.maiaframework.amy.user.UserGroupMembershipEntity
import org.maiaframework.amy.user.UserGroupMembershipRepo
import org.maiaframework.amy.user.UserGroupRepo
import org.maiaframework.domain.auth.Authority
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID


/** The caller asked for something amy refuses: a message the person can act on. Maps to HTTP 400. */
class AmyProjectRequestException(message: String) : RuntimeException(message)


/** The request clashes with something that already exists (e.g. a project of the same name). Maps to HTTP 409. */
class AmyProjectConflictException(message: String) : RuntimeException(message)


data class BoardColumns(val columns: List<String>, val defaultStartColumn: String?)


/** [usesCurrentUser]: the filter's JQL says `currentUser()`, which Jira resolves to amy's account, not the person's. */
data class ScopeSummary(val issuesInScope: Int, val issuesOnBoard: Int?, val usesCurrentUser: Boolean = false)


/** The filter is identified by id only: the list needs no live Jira lookup per project, and the name is on [AmyProjectDetails]. */
data class AmyProjectSummary(
    val id: UUID,
    val name: String,
    val canAdmin: Boolean,
    val jiraFilterId: String? = null
)


/**
 * A project as stored, for the settings page. The filter's name, owner and JQL are as Jira shows them now; each is
 * null when the project has no filter or Jira cannot show it.
 */
data class AmyProjectDetails(
    val id: UUID,
    val name: String,
    val jiraFilterId: String?,
    val jiraFilterName: String?,
    val jiraFilterOwner: String?,
    val jiraFilterJql: String?,
    val boardId: Long,
    val startColumn: String,
    val doneColumn: String
)


data class NewAmyProject(
    val name: String,
    val boardId: Long,
    val startColumn: String,
    val doneColumn: String,
    val jiraFilterId: String? = null
)


/**
 * Everything the create-project page needs from Jira and the database.
 */
@Service
class AmyProjectService(
    private val jira: JiraClient,
    private val amyProjectRepo: AmyProjectRepo,
    private val writer: AmyProjectWriter,
    private val projectAccessService: ProjectAccessService,
    private val filterScopes: FilterScopeResolver
) {


    fun boards(): List<JiraBoard> {

        return this.jira.boards()

    }


    fun jiraFilters(name: String?): List<JiraFilter> {

        return this.jira.filters(name)

    }


    fun columns(boardId: Long): BoardColumns {

        val names = this.jira.boardConfiguration(boardId).columns
            .filter { it.statusIds.isNotEmpty() }
            .map { it.name }

        return BoardColumns(names, names.firstOrNull { it == DEFAULT_START_COLUMN })

    }


    fun scopeSummary(jiraFilterId: String?, boardId: Long?): ScopeSummary {

        val boardIssues = boardId?.let { this.jira.boardIssues(it) }

        val filter = FilterScopeResolver.normalised(jiraFilterId)?.let { resolveFilterScope(it) }

        // No filter: the scope is the board itself
        val inScope = filter?.let { searchOrExplain(it.jql) }
            ?: boardIssues
            ?: emptyList()
        val inScopeIds = inScope.map { it.id }.toSet()

        return ScopeSummary(inScopeIds.size, boardIssues?.count { it.id in inScopeIds }, filter?.usesCurrentUser ?: false)

    }


    /** The filter's current scope; a filter Jira has no usable scope for is refused with a message the person can act on. */
    private fun resolveFilterScope(filterId: String): FilterScope {

        return this.filterScopes.resolve(filterId) { AmyProjectRequestException(it) }

    }


    /** Saving validates the filter by running it; no filter scopes the project by its board alone. */
    private fun requireRunnable(filterId: String?) {

        if (filterId != null) searchOrExplain(resolveFilterScope(filterId).jql)

    }


    /** Runs the JQL; a query Jira refuses (invalid, unbounded) is reported with Jira's own message. */
    private fun searchOrExplain(jql: String): List<JiraIssue> {

        try {
            return this.jira.searchIssues(jql)
        } catch (e: JiraRequestException) {
            if (e.status == 400) throw AmyProjectRequestException("Jira cannot run this filter: ${e.jiraMessage ?: e.message}")
            throw e
        }

    }


    /**
     * Creates the Amy project, an admin group named after it carrying AMY_PROJECT_ADMIN, the creator as that group's
     * first member, and the link between them. Everything Jira has to confirm is confirmed first, so a Jira failure
     * leaves nothing saved.
     */
    fun create(request: NewAmyProject, creator: UUID): AmyProjectSummary {

        val valid = validated(request, existingId = null)
        requireRunnable(valid.jiraFilterId)

        val entity = AmyProjectEntity.newInstance(
            boardId = valid.boardId,
            createdBy = creator,
            doneColumn = valid.doneColumn,
            jiraFilterId = valid.jiraFilterId,
            name = valid.name,
            startColumn = valid.startColumn
        )

        this.writer.save(entity, "${valid.name} admins")

        return AmyProjectSummary(entity.id, entity.name, canAdmin = true, entity.jiraFilterId)

    }


    /** The project as stored. */
    fun details(projectId: UUID): AmyProjectDetails {

        val project = findProject(projectId)
        val filter = this.filterScopes.find(project.jiraFilterId)
        return AmyProjectDetails(
            id = project.id,
            name = project.name,
            jiraFilterId = project.jiraFilterId,
            jiraFilterName = filter?.name,
            jiraFilterOwner = filter?.owner,
            jiraFilterJql = filter?.jql,
            boardId = project.boardId,
            startColumn = project.startColumn,
            doneColumn = project.doneColumn
        )

    }


    /** Saves changed details after the same checks as creation. */
    fun update(projectId: UUID, request: NewAmyProject): AmyProjectSummary {

        val project = findProject(projectId)
        val valid = validated(request, existingId = projectId)
        requireRunnable(valid.jiraFilterId)

        this.writer.update(project, valid)

        return AmyProjectSummary(project.id, valid.name, canAdmin = true, valid.jiraFilterId)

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

        if (this.jira.boards().none { it.id == request.boardId }) {
            throw AmyProjectRequestException("Choose one of the Jira boards.")
        }

        val columns = columns(request.boardId).columns
        val start = columns.indexOf(request.startColumn)
        val done = columns.indexOf(request.doneColumn)
        if (start < 0) throw AmyProjectRequestException("The Start column '${request.startColumn}' is not a column of the board.")
        if (done < 0) throw AmyProjectRequestException("The Done column '${request.doneColumn}' is not a column of the board.")
        if (start >= done) throw AmyProjectRequestException("The Start column must come before the Done column.")

        return NewAmyProject(
            name,
            request.boardId,
            request.startColumn,
            request.doneColumn,
            FilterScopeResolver.normalised(request.jiraFilterId)
        )

    }


    /** A system admin may open and administer any project; everyone else sees the projects their linked groups give access to. */
    fun projectsFor(userId: UUID, isSystemAdmin: Boolean): List<AmyProjectSummary> {

        if (isSystemAdmin) {
            return this.amyProjectRepo.findAllAsSequence().toList().sortedBy { it.name.lowercase() }
                .map { summary(it, canAdmin = true) }
        }

        return this.projectAccessService.accessByProject(userId).mapNotNull { (projectId, access) ->
            this.amyProjectRepo.findByPrimaryKeyOrNull(projectId)?.let { summary(it, access.canAdmin) }
        }.sortedBy { it.name.lowercase() }

    }


    private fun summary(project: AmyProjectEntity, canAdmin: Boolean): AmyProjectSummary {

        return AmyProjectSummary(project.id, project.name, canAdmin, project.jiraFilterId)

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
    private val groupProjectLinkRepo: GroupProjectLinkRepo,
    private val ageThresholdService: AgeThresholdService,
    private val projectMarkerService: ProjectMarkerService
) {


    private val logger = LoggerFactory.getLogger(javaClass)


    @Transactional
    fun update(project: AmyProjectEntity, details: NewAmyProject) {

        this.amyProjectRepo.setFields(AmyProjectEntityUpdater.forPrimaryKey(project.id, project.version) {
            name(details.name)
            jiraFilterId(details.jiraFilterId)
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

        this.ageThresholdService.deleteAllFor(projectId)
        this.projectMarkerService.deleteAllFor(projectId)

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
