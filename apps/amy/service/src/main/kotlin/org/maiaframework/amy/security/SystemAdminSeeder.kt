package org.maiaframework.amy.security

import org.maiaframework.amy.account.EmailAddresses
import org.maiaframework.amy.account.PasswordPolicy
import org.maiaframework.amy.project.AmyAuthorities
import org.maiaframework.amy.project.GroupProjectLinkRepo
import org.maiaframework.amy.user.UserEntity
import org.maiaframework.amy.user.UserGroupEntity
import org.maiaframework.amy.user.UserGroupEntityUpdater
import org.maiaframework.amy.user.UserGroupMembershipEntity
import org.maiaframework.amy.user.UserGroupMembershipRepo
import org.maiaframework.amy.user.UserGroupRepo
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.common.logging.getLogger
import org.maiaframework.domain.auth.Authority
import org.maiaframework.domain.contact.EmailAddress
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component


/**
 * Looks after the system administrator at every start.
 *
 * The first admin is created only when no user exists yet, from `amy.admin.email` and `amy.admin.password`; there is
 * no default password, so with either missing (or the password too weak) nothing is created and the reason is logged.
 * Once any user exists, restarting never creates another admin and never touches an existing password.
 *
 * Whether or not the admin was just created, every start also ensures the [GROUP_NAME] group: it exists, it holds
 * AMY_SYSADMIN and the four Maia authorities (missing ones are added, nothing another admin added is ever removed),
 * and the admin, found by the configured address, is a member of it. So an amy deployed before the group existed is
 * brought up to date by its next start. The admin keeps their own AMY_SYSADMIN. The group is linked to no project, so
 * it never counts toward any project's last-admin rule. A pre-existing group of that name that is linked to a
 * project is refused: an error is logged and it is left exactly as it is.
 */
@Component
class SystemAdminSeeder(
    private val userRepo: UserRepo,
    private val passwordEncoder: PasswordEncoder,
    private val userGroupRepo: UserGroupRepo,
    private val userGroupMembershipRepo: UserGroupMembershipRepo,
    private val groupProjectLinkRepo: GroupProjectLinkRepo,
    @Value("\${amy.admin.email:}") private val email: String,
    @Value("\${amy.admin.password:}") private val password: String,
    @Value("\${amy.admin.name:System Administrator}") private val name: String
) : ApplicationRunner {


    private val logger = getLogger<SystemAdminSeeder>()


    override fun run(args: ApplicationArguments) {

        seed()

    }


    fun seed() {

        createFirstAdminIfNoUsersExist()
        ensureSystemAdministratorsGroup()

    }


    private fun createFirstAdminIfNoUsersExist() {

        if (this.userRepo.findAllPrimaryKeysAsSequence().any()) {
            logger.info("Users already exist; not seeding a system admin")
            return
        }

        if (this.email.isBlank() || this.password.isBlank()) {
            logger.warn(
                "No users exist and no system admin was created: set amy.admin.email and amy.admin.password " +
                        "(there is deliberately no default password), then restart"
            )
            return
        }

        if (this.password.length !in PasswordPolicy.LENGTH_RANGE) {
            logger.warn(
                "No users exist and no system admin was created: amy.admin.password must be " +
                        "${PasswordPolicy.MIN_LENGTH} to ${PasswordPolicy.MAX_LENGTH} characters long"
            )
            return
        }

        val admin = UserEntity.newInstance(
            authorities = listOf(Authority(AmyAuthorities.SYSADMIN)),
            emailAddress = EmailAddress(EmailAddresses.normalise(this.email)),
            encryptedPassword = this.passwordEncoder.encode(this.password),
            inviteExpiresTimestamp = null,
            name = this.name,
            state = UserState.ACTIVE
        )

        this.userRepo.insert(admin)

        logger.info("Created the first system admin ${admin.emailAddress}")

    }


    private fun ensureSystemAdministratorsGroup() {

        val required = listOf(AmyAuthorities.SYSADMIN) + AmyAuthorities.MAIA_AUTHORITIES

        val existing = this.userGroupRepo.findOneOrNullByName(GROUP_NAME)

        val group = if (existing == null) {
            UserGroupEntity.newInstance(
                authorities = required.map { Authority(it) },
                description = GROUP_DESCRIPTION,
                name = GROUP_NAME
            ).also {
                this.userGroupRepo.insert(it)
                logger.info("Created the '$GROUP_NAME' group")
            }
        } else {
            // Group names are unique, so a group already holding this name is adopted, but only while no project uses
            // it: a project admin can edit the members of a linked group, which would let them become system admin.
            if (this.groupProjectLinkRepo.findByUserGroup(existing.id).isNotEmpty()) {
                logger.error(
                    "The '$GROUP_NAME' group is linked to a project, so it is not maintained: unlink it or rename it. " +
                            "Nothing was added to it and the system admin was not made a member"
                )
                return
            }
            val missing = required.filter { r -> existing.authorities.none { it.value == r } }
            if (missing.isNotEmpty()) {
                this.userGroupRepo.setFields(UserGroupEntityUpdater.forPrimaryKey(existing.id, existing.version) {
                    authorities(existing.authorities + missing.map { Authority(it) })
                })
                logger.info("Added $missing to the '$GROUP_NAME' group")
            }
            existing
        }

        if (this.email.isBlank()) {
            return
        }

        val admin = this.userRepo.findOneOrNullByEmailAddress(EmailAddress(EmailAddresses.normalise(this.email)))

        if (admin == null) {
            logger.warn("The configured system admin ${this.email} does not exist; the '$GROUP_NAME' group has no member")
            return
        }

        if (this.userGroupMembershipRepo.findByUser(admin.id).none { it.userGroup == group.id }) {
            this.userGroupMembershipRepo.insert(UserGroupMembershipEntity.newInstance(user = admin.id, userGroup = group.id))
            logger.info("Added ${admin.emailAddress} to the '$GROUP_NAME' group")
        }

    }


    companion object {

        /** The group every start ensures: the seeded admin's way to the Maia authorities. Never linked to a project. */
        const val GROUP_NAME = "System administrators"

        private const val GROUP_DESCRIPTION = "Seeded by amy at every start: global administration and Maia's operations dashboards."

    }


}
