package org.maiaframework.contact.showcase

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.flywaydb.core.Flyway
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.maiaframework.contact.GeographicBoundaryEntity
import org.maiaframework.contact.GeographicBoundaryRepo
import org.maiaframework.contact.GeographicBoundaryType
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.datasource.DriverManagerDataSource
import java.nio.file.Path
import java.util.UUID
import kotlin.io.path.readText
import kotlin.io.path.writeText


class ReferenceDataBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var geographicBoundaryRepo: GeographicBoundaryRepo


    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate


    @Test
    fun `every ISO 3166-1 country is preloaded`() {

        val countries = geographicBoundaryRepo.findAllAsSequence()
            .filter { it.type == GeographicBoundaryType.COUNTRY }
            .toList()

        // The number of officially assigned ISO 3166-1 codes.
        assertThat(countries).hasSize(249)
        assertThat(countries.map { it.code }).doesNotHaveDuplicates().contains("NZL", "ALA", "ZWE")

    }


    @Test
    fun `no state name carries an annotation, and no two states of a country share a name`() {

        val states = geographicBoundaryRepo.findAllAsSequence()
            .filter { it.type == GeographicBoundaryType.STATE_OR_PROVINCE }
            .toList()

        assertThat(states.map { it.name }).noneMatch { it.contains('[') || it.contains("(EH") }
        assertThat(states.map { it.withinId to it.name.lowercase() }).doesNotHaveDuplicates()
        assertThat(states.single { it.code == "GB-WLS" }.name).isEqualTo("Wales")
        assertThat(states.single { it.code == "UZ-TO" }.name).isEqualTo("Toshkent (Region)")
        // The id is derived from the ISO code alone, so cleaning a name leaves it as it was.
        assertThat(states.single { it.code == "GB-WLS" }.id).isEqualTo(UUID.fromString("ca9d8d9c-fe77-578d-a22f-f25cac26ca7c"))

    }


    @Test
    fun `a boundary cannot lie within one that does not exist`() {

        val orphan = GeographicBoundaryEntity.newInstance(
            abbreviation = null,
            code = null,
            name = "Nowhere",
            type = GeographicBoundaryType.CITY,
            withinId = UUID.randomUUID(),
        )

        assertThatThrownBy { geographicBoundaryRepo.insert(orphan) }
            .isInstanceOf(DataIntegrityViolationException::class.java)

    }


    @Test
    fun `reference data applies on first migration, not again when unchanged, and again when changed`(
        @TempDir directory: Path,
    ) {

        val shipped = javaClass.getResource("/db/contact/$REFERENCE_DATA")!!.readText()
        val referenceData = directory.resolve(REFERENCE_DATA).apply { writeText(shipped) }

        jdbcTemplate.execute("CREATE DATABASE reference_data_test")
        val url = postgresqlContainer.jdbcUrl.replace("/${postgresqlContainer.databaseName}", "/reference_data_test")
        val dataSource = DriverManagerDataSource(url, postgresqlContainer.username, postgresqlContainer.password)
        val database = JdbcTemplate(dataSource)
        val flyway = Flyway.configure()
            .dataSource(dataSource)
            .locations("classpath:db/migration", "filesystem:$directory")
            .load()

        fun newZealandName() = database.queryForObject(
            "SELECT name FROM contact.geographic_boundary WHERE code = 'NZL'",
            String::class.java,
        )

        flyway.migrate()
        assertThat(newZealandName()).isEqualTo("New Zealand")

        assertThat(flyway.migrate().migrationsExecuted).isZero()

        referenceData.writeText(referenceData.readText().replace("'New Zealand'", "'Aotearoa New Zealand'"))

        assertThat(flyway.migrate().migrationsExecuted).isOne()
        assertThat(newZealandName()).isEqualTo("Aotearoa New Zealand")

    }


    companion object {


        private const val REFERENCE_DATA = "R__contact_reference_data.sql"


    }


}
