package org.maiaframework.staging.csv

import java.util.UUID

data class CsvPersistableRecord(
    val fileStorageId: UUID,
    val lineNumber: Long,
    val fields: List<CsvPersistableField>
)
