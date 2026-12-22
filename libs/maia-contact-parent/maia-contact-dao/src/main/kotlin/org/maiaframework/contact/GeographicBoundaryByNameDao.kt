package org.maiaframework.contact

import org.maiaframework.jdbc.JdbcOps
import org.maiaframework.jdbc.SqlParams
import java.util.UUID


/**
 * Finds a Geographic Boundary by its name, ignoring case. Hand-written, as the generated DAO can
 * only compare text exactly.
 */
class GeographicBoundaryByNameDao(private val jdbcOps: JdbcOps) {


    private val rowMapper = GeographicBoundaryEntityRowMapper()


    /**
     * Makes any other transaction that asks for the same name wait until this one ends, so that
     * only one of them can find it missing and create it.
     */
    fun lockName(type: GeographicBoundaryType, withinId: UUID, name: String) {

        jdbcOps.queryForList(
            "SELECT pg_advisory_xact_lock(hashtextextended(:prefix || lower(:name), 0))",
            SqlParams()
                .apply {
                    addValue("prefix", "geographic_boundary:$type:$withinId:")
                    addValue("name", name)
                },
        ) { }

    }


    fun findByNameOrNull(type: GeographicBoundaryType, withinId: UUID, name: String): GeographicBoundaryEntity? {

        return jdbcOps.queryForList(
            """
            SELECT * FROM contact.geographic_boundary
            WHERE within_id = :withinId AND type = :type AND lower(name) = lower(:name)
            """,
            SqlParams()
                .apply {
                    addValue("withinId", withinId)
                    addValue("type", type.name)
                    addValue("name", name)
                },
            rowMapper,
        ).singleOrNull()

    }


}
