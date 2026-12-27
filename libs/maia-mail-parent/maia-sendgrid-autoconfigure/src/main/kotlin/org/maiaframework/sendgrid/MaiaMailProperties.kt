package org.maiaframework.sendgrid

import org.springframework.boot.context.properties.ConfigurationProperties
import java.io.File

@ConfigurationProperties("maia.mail")
data class MaiaMailProperties(
    val delivery: Delivery = Delivery.SENDGRID,
    val file: FileDelivery = FileDelivery()
) {

    enum class Delivery {

        /** Sends emails through SendGrid. */
        SENDGRID,

        /** Saves emails as HTML files in [FileDelivery.baseDir] instead of sending them. */
        FILE

    }

    data class FileDelivery(
        val baseDir: File? = null
    )

}
