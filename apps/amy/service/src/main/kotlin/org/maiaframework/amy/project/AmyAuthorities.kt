package org.maiaframework.amy.project

import org.maiaframework.webapp.domain.auth.MaiaUserDetails


/** The authority strings amy's access rules are built on; the one place they are spelled. */
object AmyAuthorities {

    const val PROJECT_ADMIN = "AMY_PROJECT_ADMIN"

    const val PROJECT_VIEW = "AMY_PROJECT_VIEW"

    const val SYSADMIN = "AMY_SYSADMIN"

    const val MAIA_PROPS_READ = "MAIA_PROPS_READ"

    const val MAIA_PROPS_WRITE = "MAIA_PROPS_WRITE"

    const val MAIA_TOGGLES_READ = "MAIA_TOGGLES_READ"

    const val MAIA_TOGGLES_WRITE = "MAIA_TOGGLES_WRITE"

    /** What the system administrators group (see the V005 migration) holds, besides AMY_SYSADMIN. */
    val MAIA_AUTHORITIES = listOf(MAIA_PROPS_READ, MAIA_PROPS_WRITE, MAIA_TOGGLES_READ, MAIA_TOGGLES_WRITE)

    /** Granted per project by group links, so never carried by the session. */
    val PROJECT_AUTHORITIES = setOf(PROJECT_VIEW, PROJECT_ADMIN)

}


/** True when the signed-in user is a system admin. */
fun MaiaUserDetails.isSystemAdmin(): Boolean = this.authorities.any { it.authority == AmyAuthorities.SYSADMIN }
