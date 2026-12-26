package org.maiaframework.storage

import jakarta.xml.bind.DatatypeConverter
import org.apache.commons.io.input.BoundedInputStream
import org.maiaframework.domain.UUIDFactory
import org.maiaframework.domain.types.ContentType
import org.maiaframework.domain.types.FileName
import org.maiaframework.domain.types.Md5Checksum
import org.slf4j.LoggerFactory
import java.io.InputStream
import java.security.DigestInputStream
import java.security.MessageDigest
import java.time.Instant
import java.util.UUID

/**
 * Keeps a [FileStorageEntryEntity] for each stored file, leaving subclasses to hold the bytes.
 */
sealed class AbstractFileStorage(
    private val fileStorageEntryDao: FileStorageEntryDao
) : FileStorage {


    private val logger = LoggerFactory.getLogger(javaClass)


    protected abstract fun writeBytes(storageEntryId: UUID, contentType: ContentType, inputStream: InputStream)


    protected abstract fun readBytes(storageEntryId: UUID): InputStream


    /** Must succeed if there are no bytes for this id. */
    protected abstract fun deleteBytes(storageEntryId: UUID)


    override fun store(
        fileName: FileName,
        contentType: ContentType,
        inputStream: InputStream,
        description: String?,
        fileTimestamp: Instant
    ): FileStorageEntryEntity {

        val messageDigest = MessageDigest.getInstance("MD5")
        val digestInputStream = DigestInputStream(inputStream, messageDigest)
        val countingInputStream = BoundedInputStream.builder().setInputStream(digestInputStream).get()

        val storageEntryId = UUIDFactory.newId()

        try {

            writeBytes(storageEntryId, contentType, countingInputStream)

            val entryEntity = FileStorageEntryEntity(
                contentType,
                Instant.now(),
                description,
                fileName,
                fileTimestamp,
                storageEntryId,
                countingInputStream.count,
                Md5Checksum(DatatypeConverter.printHexBinary(messageDigest.digest()))
            )

            logger.info("Recording file storage entry with id $storageEntryId for file named $fileName")

            this.fileStorageEntryDao.insert(entryEntity)

            return entryEntity

        } catch (e: Throwable) {

            try {
                deleteBytes(storageEntryId)
            } catch (cleanupFailure: Throwable) {
                logger.warn("Unable to remove the bytes of file storage entry $storageEntryId after it failed to store")
                e.addSuppressed(cleanupFailure)
            }

            throw e

        }

    }


    override fun fetch(storageEntryId: UUID): Pair<FileStorageEntryEntity, InputStream> {

        val entryEntity = this.fileStorageEntryDao.findByPrimaryKey(storageEntryId)

        return Pair(entryEntity, readBytes(storageEntryId))

    }


    override fun delete(storageEntryId: UUID) {

        // Bytes first: if this fails the entry survives, so the delete can be retried.
        deleteBytes(storageEntryId)

        this.fileStorageEntryDao.deleteByPrimaryKey(storageEntryId)

    }


}
