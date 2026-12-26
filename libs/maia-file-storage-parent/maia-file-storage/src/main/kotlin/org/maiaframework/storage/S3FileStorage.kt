package org.maiaframework.storage

import org.maiaframework.domain.types.ContentType
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation
import software.amazon.awssdk.core.sync.RequestBody
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import java.io.InputStream
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

class S3FileStorageSettings(
    /** Leave null for AWS itself. */
    val endpoint: URI?,
    val region: String,
    val bucket: String,
    val accessKey: String,
    val secretKey: String,
    /** Address objects as `endpoint/bucket/key` rather than `bucket.endpoint/key`. */
    val pathStyleAccess: Boolean = false
)

/**
 * Stores files as objects in an S3-compatible bucket, keyed by storage entry id.
 *
 * Objects are uploaded without an ACL, so they are private unless the bucket says otherwise.
 */
class S3FileStorage(
    settings: S3FileStorageSettings,
    fileStorageEntryDao: FileStorageEntryDao
) : AbstractFileStorage(fileStorageEntryDao), AutoCloseable {


    private val bucket = settings.bucket


    private val s3Client = S3Client.builder()
        .apply { settings.endpoint?.let { endpointOverride(it) } }
        .region(Region.of(settings.region))
        .credentialsProvider(
            StaticCredentialsProvider.create(AwsBasicCredentials.create(settings.accessKey, settings.secretKey))
        )
        .forcePathStyle(settings.pathStyleAccess)
        // The newer default checksums are not understood by every S3-compatible service
        .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
        .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
        .build()


    override fun writeBytes(storageEntryId: UUID, contentType: ContentType, inputStream: InputStream) {

        // S3 needs the length up front, so spool to disk rather than holding the file in memory
        val spoolFile = Files.createTempFile("s3-upload-", null)

        try {

            Files.copy(inputStream, spoolFile, StandardCopyOption.REPLACE_EXISTING)

            this.s3Client.putObject(
                { it.bucket(this.bucket).key(storageEntryId.toString()).contentType(contentType.value) },
                RequestBody.fromFile(spoolFile)
            )

        } finally {

            Files.deleteIfExists(spoolFile)

        }

    }


    override fun readBytes(storageEntryId: UUID): InputStream {

        return this.s3Client.getObject { it.bucket(this.bucket).key(storageEntryId.toString()) }

    }


    override fun deleteBytes(storageEntryId: UUID) {

        this.s3Client.deleteObject { it.bucket(this.bucket).key(storageEntryId.toString()) }

    }


    override fun close() {

        this.s3Client.close()

    }


}
