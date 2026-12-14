package org.maiaframework.jdbc

class OptimisticLockingException(
    val tableName: TableName,
    val primaryKey: Any,
    val staleVersion: Long
): MaiaDataAccessException(
    "OPTIMISTIC_LOCKING: table=$tableName, id=$primaryKey, staleVersion=$staleVersion"
)
