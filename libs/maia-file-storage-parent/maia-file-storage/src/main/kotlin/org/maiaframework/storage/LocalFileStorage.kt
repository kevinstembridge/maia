package org.maiaframework.storage

import org.apache.commons.io.FileUtils
import org.maiaframework.domain.types.ContentType
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.nio.file.Files
import java.util.UUID

class LocalFileStorage(
    private val baseDir: File,
    fileStorageEntryDao: FileStorageEntryDao
) : AbstractFileStorage(fileStorageEntryDao) {


    override fun writeBytes(storageEntryId: UUID, contentType: ContentType, inputStream: InputStream) {

        FileUtils.copyToFile(inputStream, fileFor(storageEntryId))

    }


    override fun readBytes(storageEntryId: UUID): InputStream {

        return FileInputStream(fileFor(storageEntryId))

    }


    override fun deleteBytes(storageEntryId: UUID) {

        Files.deleteIfExists(fileFor(storageEntryId).toPath())

    }


    private fun fileFor(storageEntryId: UUID) = File(this.baseDir, storageEntryId.toString())


}
