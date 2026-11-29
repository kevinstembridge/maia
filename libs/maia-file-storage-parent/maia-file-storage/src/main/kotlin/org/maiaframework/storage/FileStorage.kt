package org.maiaframework.storage

import java.util.UUID
import org.maiaframework.domain.types.ContentType
import org.maiaframework.domain.types.FileName
import java.io.InputStream
import java.time.Instant

interface FileStorage {


    fun store(
        fileName: FileName,
        contentType: ContentType,
        inputStream: InputStream,
        description: String?,
        fileTimestamp: Instant = Instant.now()
    ): FileStorageEntryEntity


    fun fetch(storageEntryId: UUID): Pair<FileStorageEntryEntity, InputStream>


}
