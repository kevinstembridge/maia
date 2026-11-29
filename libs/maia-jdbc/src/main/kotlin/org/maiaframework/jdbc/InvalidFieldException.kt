package org.maiaframework.jdbc


import java.util.UUID


class InvalidFieldException(
    val id: UUID,
    val tableName: TableName?,
    val dbColumn: DbColumn,
    val classFieldName: String,
    cause: Throwable
) : RuntimeException("Invalid value in field: collection = $tableName, dbColumn = $dbColumn, id = $id, classField = $classFieldName.", cause)
