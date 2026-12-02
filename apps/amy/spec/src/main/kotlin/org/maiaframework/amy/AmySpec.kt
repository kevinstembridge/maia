package org.maiaframework.amy

import org.maiaframework.domain.persist.SchemaName
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.AppKey


/**
 * amy's entities. The entities arrive with the tickets that need them: User (login and seeded system admin), then
 * the allowlist, user group, group membership, Amy project and group-to-project link entities.
 */
@Suppress("unused")
class AmySpec : AbstractSpec(appKey = AppKey("amy"), defaultSchemaName = SchemaName("amy"))
