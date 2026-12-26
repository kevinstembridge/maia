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


    /** The caller must close the returned stream. */
    fun fetch(storageEntryId: UUID): Pair<FileStorageEntryEntity, InputStream>


    /**
     * Removes the stored bytes and the entry. Does nothing if there is no such entry.
     *
     * The bytes are removed first and are not restored if a surrounding transaction rolls back,
     * so remove anything that references the entry before calling this.
     */
    fun delete(storageEntryId: UUID)


}
