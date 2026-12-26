package org.maiaframework.storage

import org.maiaframework.jdbc.JdbcOps
import org.maiaframework.testing.postgresql.SingletonPostgresqlContainer
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.jdbc.datasource.DriverManagerDataSource
import java.io.File

/** A Postgres database with an empty file storage entry table. */
class FileStorageDatabase {


    private val jdbcTemplate: JdbcTemplate


    val dao: FileStorageEntryDao


    init {

        val postgres = SingletonPostgresqlContainer.instance.apply { start() }
        val dataSource = DriverManagerDataSource(postgres.jdbcUrl, postgres.username, postgres.password)

        jdbcTemplate = JdbcTemplate(dataSource)
        jdbcTemplate.execute("drop schema if exists storage cascade")
        jdbcTemplate.execute("create schema storage")
        jdbcTemplate.execute(File("../maia-file-storage-dao/src/generated/sql/create_entity_tables.sql").readText())

        dao = FileStorageEntryDao(FileStorageEntryEntityFieldConverter(), JdbcOps(NamedParameterJdbcTemplate(dataSource)))

    }


    fun entryCount(): Long = dao.count()


    /** Makes every later insert of a file storage entry fail. */
    fun refuseInserts() {

        jdbcTemplate.execute("alter table storage.file_storage_entry add constraint refuse_inserts check (false)")

    }


}
