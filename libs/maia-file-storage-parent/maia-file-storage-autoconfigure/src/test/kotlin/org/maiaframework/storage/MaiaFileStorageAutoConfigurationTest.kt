package org.maiaframework.storage

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import javax.sql.DataSource
import org.springframework.jdbc.datasource.DriverManagerDataSource

class MaiaFileStorageAutoConfigurationTest {


    private val contextRunner = ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(MaiaFileStorageAutoConfiguration::class.java))
        .withBean(DataSource::class.java, { DriverManagerDataSource() })


    private val s3Properties = arrayOf(
        "maia.file-storage.s3.region=us-east-1",
        "maia.file-storage.s3.bucket=a-bucket",
        "maia.file-storage.s3.access-key=an-access-key",
        "maia.file-storage.s3.secret-key=a-secret-key"
    )


    @Test
    fun `the fileStorage_local profile stores files on local disk`() {

        contextRunner
            .withPropertyValues("spring.profiles.active=fileStorage_local", "maia.file-storage.local.base-dir=/tmp")
            .run { assertThat(it).getBean(FileStorage::class.java).isInstanceOf(LocalFileStorage::class.java) }

    }


    @Test
    fun `the fileStorage_s3 profile stores files in S3`() {

        contextRunner
            .withPropertyValues("spring.profiles.active=fileStorage_s3", *s3Properties)
            .withPropertyValues("maia.file-storage.s3.endpoint=https://lon1.digitaloceanspaces.com")
            .run { assertThat(it).getBean(FileStorage::class.java).isInstanceOf(S3FileStorage::class.java) }

    }


    @Test
    fun `no file storage is configured without a profile`() {

        contextRunner.run { assertThat(it).doesNotHaveBean(FileStorage::class.java) }

    }


    @Test
    fun `startup fails naming the missing S3 property`() {

        contextRunner
            .withPropertyValues("spring.profiles.active=fileStorage_s3", *s3Properties)
            .withPropertyValues("maia.file-storage.s3.bucket=")
            .run { assertThat(it).hasFailed().failure.hasStackTraceContaining("maia.file-storage.s3.bucket") }

    }


}
