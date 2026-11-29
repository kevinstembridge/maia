package org.maiaframework.staging.csv

import java.util.UUID
import org.maiaframework.jdbc.SchemaAndTableName

data class StagedFieldMeta(
    val id: UUID,
    val value: String?,
    val schemaAndTableName: SchemaAndTableName,
    val tableColumnName: String,
    val csvHeaderName: String,
    val classFieldName: String,
    val fieldClass: Class<*>,
    val lineNumber: Long,
    val fileStorageId: UUID
)
