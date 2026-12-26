package org.maiaframework.storage

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.maiaframework.domain.types.ContentType
import org.maiaframework.domain.types.FileName
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.NoSuchBucketException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse.BodyHandlers
import java.util.UUID

class S3FileStorageTest : AbstractFileStorageContractTest() {


    private val bucket = "test-${UUID.randomUUID()}"


    private val s3Client = S3Client.builder()
        .endpointOverride(SingletonS3Container.endpoint)
        .region(Region.US_EAST_1)
        .credentialsProvider(
            StaticCredentialsProvider.create(
                AwsBasicCredentials.create(SingletonS3Container.ACCESS_KEY, SingletonS3Container.SECRET_KEY)
            )
        )
        .forcePathStyle(true)
        .build()
        .apply { createBucket { it.bucket(bucket) } }


    override val fileStorage by lazy { S3FileStorage(settings(bucket), database.dao) }


    override fun storedObjectCount(): Int = s3Client.listObjectsV2 { it.bucket(bucket) }.contents().size


    @AfterEach
    fun closeClients() {

        fileStorage.close()
        s3Client.close()

    }


    @Test
    fun `no entry is recorded when the upload is refused`() {

        S3FileStorage(settings(bucket = "no-such-bucket"), database.dao).use { misconfigured ->

            assertThatThrownBy {
                misconfigured.store(FileName("a.txt"), ContentType("text/plain"), "a".byteInputStream(), null)
            }.isInstanceOf(NoSuchBucketException::class.java)

        }

        assertThat(database.entryCount()).isZero()

    }


    private fun settings(bucket: String) = S3FileStorageSettings(
        endpoint = SingletonS3Container.endpoint,
        region = "us-east-1",
        bucket = bucket,
        accessKey = SingletonS3Container.ACCESS_KEY,
        secretKey = SingletonS3Container.SECRET_KEY,
        pathStyleAccess = true
    )


    @Test
    fun `stored objects cannot be read without credentials`() {

        val entry = store("hello")

        val response = HttpClient.newHttpClient().send(
            HttpRequest.newBuilder(URI("${SingletonS3Container.endpoint}/$bucket/${entry.id}")).build(),
            BodyHandlers.ofString()
        )

        assertThat(response.statusCode()).isEqualTo(403)

    }


}
