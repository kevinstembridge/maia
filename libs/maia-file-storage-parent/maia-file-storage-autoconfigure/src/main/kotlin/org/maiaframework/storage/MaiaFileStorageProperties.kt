package org.maiaframework.storage

import org.springframework.boot.context.properties.ConfigurationProperties
import java.io.File
import java.net.URI

@ConfigurationProperties("maia.file-storage")
data class MaiaFileStorageProperties(
    val local: Local = Local(),
    val s3: S3 = S3()
) {

    data class Local(
        val baseDir: File? = null
    )

    /** Not a data class, so that the secret key cannot end up in a `toString()`. */
    class S3(
        val endpoint: URI? = null,
        val region: String? = null,
        val bucket: String? = null,
        val accessKey: String? = null,
        val secretKey: String? = null,
        val pathStyleAccess: Boolean = false
    )

}
