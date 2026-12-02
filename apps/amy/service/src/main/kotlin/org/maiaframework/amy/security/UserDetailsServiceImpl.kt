package org.maiaframework.amy.security

import org.maiaframework.amy.account.EmailAddresses
import org.maiaframework.amy.project.AmyAuthorities
import org.maiaframework.amy.user.UserEntity
import org.maiaframework.amy.user.UserGroupEntityFilters
import org.maiaframework.amy.user.UserGroupMembershipRepo
import org.maiaframework.amy.user.UserGroupRepo
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.contact.EmailAddress
import org.maiaframework.webapp.domain.auth.MaiaUserDetails
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service
import java.util.SortedSet


/**
 * Loads an amy [UserEntity] for Spring Security. The granted authorities are the user's own authorities unioned with
 * those of every user group the user belongs to, less AMY_PROJECT_VIEW and AMY_PROJECT_ADMIN, which the project access
 * service applies per project (ADR-0011). Only ACTIVE users can sign in: invited and deactivated users load as
 * locked, so the login endpoint answers 423 without ever checking a password.
 */
@Service
class UserDetailsServiceImpl(
    private val userRepo: UserRepo,
    private val userGroupMembershipRepo: UserGroupMembershipRepo,
    private val userGroupRepo: UserGroupRepo
) : UserDetailsService {


    @Throws(UsernameNotFoundException::class)
    override fun loadUserByUsername(username: String): UserDetails {

        // Addresses are stored lower case, so the typed address is matched without regard to case or spaces; the exact
        // text is tried first so an older, mixed-case address still signs in
        val userEntity = this.userRepo.findOneOrNullByEmailAddress(EmailAddress(username))
            ?: this.userRepo.findOneOrNullByEmailAddress(EmailAddress(EmailAddresses.normalise(username)))
            ?: throw UsernameNotFoundException.fromUsername(username)

        val allGrantedAuthorities: SortedSet<GrantedAuthority> =
            (userAuthorities(userEntity) + userGroupAuthorities(userEntity))
                .filter { it.authority !in PROJECT_AUTHORITIES }
                .toSortedSet(Comparator.comparing { it.authority ?: "" })

        return MaiaUserDetails(
            userEntity.emailAddress.value,
            userEntity.encryptedPassword ?: "",
            enabled = true,
            accountNonExpired = true,
            credentialsNonExpired = true,
            accountNonLocked = userEntity.state == UserState.ACTIVE,
            grantedAuthorities = allGrantedAuthorities,
            userId = userEntity.id,
            firstName = userEntity.name,
            lastName = null
        )

    }


    // Project authorities apply only to the projects a group is linked to, so the session never carries them
    private val PROJECT_AUTHORITIES = AmyAuthorities.PROJECT_AUTHORITIES


    private fun userAuthorities(userEntity: UserEntity): Set<GrantedAuthority> {

        return userEntity.authorities.map { SimpleGrantedAuthority(it.value) }.toSet()

    }


    private fun userGroupAuthorities(userEntity: UserEntity): Set<GrantedAuthority> {

        val userGroupIds = this.userGroupMembershipRepo.findByUser(userEntity.id).map { it.userGroup }

        if (userGroupIds.isEmpty()) {
            return emptySet()
        }

        val filter = UserGroupEntityFilters().id `in` userGroupIds

        return this.userGroupRepo.findAllBy(filter)
            .flatMap { it.authorities }
            .map { SimpleGrantedAuthority(it.value) }
            .toSet()

    }


}
