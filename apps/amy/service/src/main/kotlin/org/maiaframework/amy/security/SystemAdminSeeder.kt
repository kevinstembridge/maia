package org.maiaframework.amy.security

import org.maiaframework.amy.account.EmailAddresses
import org.maiaframework.amy.account.PasswordPolicy
import org.maiaframework.amy.project.AmyAuthorities
import org.maiaframework.amy.user.UserEntity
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
 * Creates the first system admin at startup, but only when no user exists yet. The credentials come from
 * `amy.admin.email` and `amy.admin.password`; there is no default password, so with either missing (or the password
 * too weak) nothing is created and the reason is logged. Once any user exists, restarting never creates another admin
 * and never touches an existing password.
 */
@Component
class SystemAdminSeeder(
    private val userRepo: UserRepo,
    private val passwordEncoder: PasswordEncoder,
    @Value("\${amy.admin.email:}") private val email: String,
    @Value("\${amy.admin.password:}") private val password: String,
    @Value("\${amy.admin.name:System Administrator}") private val name: String
) : ApplicationRunner {


    private val logger = getLogger<SystemAdminSeeder>()


    override fun run(args: ApplicationArguments) {

        seed()

    }


    fun seed() {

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


}
