package org.maiaframework.amy.project

import org.maiaframework.webapp.domain.auth.MaiaUserDetails


/** The authority strings amy's access rules are built on; the one place they are spelled. */
object AmyAuthorities {

    const val PROJECT_ADMIN = "AMY_PROJECT_ADMIN"

    const val PROJECT_VIEW = "AMY_PROJECT_VIEW"

    const val SYSADMIN = "AMY_SYSADMIN"

    /** Granted per project by group links, so never carried by the session. */
    val PROJECT_AUTHORITIES = setOf(PROJECT_VIEW, PROJECT_ADMIN)

}


/** True when the signed-in user is a system admin. */
fun MaiaUserDetails.isSystemAdmin(): Boolean = this.authorities.any { it.authority == AmyAuthorities.SYSADMIN }
