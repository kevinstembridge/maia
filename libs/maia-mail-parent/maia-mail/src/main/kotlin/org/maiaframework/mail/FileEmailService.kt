package org.maiaframework.mail

import org.maiaframework.common.BlankStringException
import org.maiaframework.domain.contact.EmailAddress
import org.slf4j.LoggerFactory
import org.unbescape.html.HtmlEscape
import java.io.IOException
import java.io.UncheckedIOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID


/**
 * Saves each email as an HTML file instead of sending it, for use when running locally. Files are never deleted.
 */
class FileEmailService(baseDir: Path) : EmailService {


    private val logger = LoggerFactory.getLogger(javaClass)


    private val baseDir = baseDir.toAbsolutePath().normalize()


    override fun send(
        recipientEmailAddress: EmailAddress,
        fromAddress: EmailAddress,
        ccAddress: EmailAddress?,
        bccAddress: EmailAddress?,
        subject: String,
        contentType: String,
        messageBody: String
    ) {

        BlankStringException.throwIfBlank(subject, "subject")
        BlankStringException.throwIfBlank(messageBody, "body")

        val headers = listOfNotNull(
            "From" to fromAddress.value,
            "To" to recipientEmailAddress.value,
            ccAddress?.let { "Cc" to it.value },
            bccAddress?.let { "Bcc" to it.value },
            "Subject" to subject
        )

        val file = this.baseDir.resolve(fileNameFor(recipientEmailAddress, subject))
        writeFile(file, insertHeaderBlock(headers, toHtml(contentType, messageBody)))

        val headersForLog = headers.joinToString { (name, value) -> "$name: $value" }
        this.logger.info("Email saved to a file instead of being sent. {}, File: {}", headersForLog, file)

    }


    private fun writeFile(file: Path, html: String) {

        try {
            Files.createDirectories(this.baseDir)
            Files.writeString(file, BYTE_ORDER_MARK + html, StandardOpenOption.CREATE_NEW)
        } catch (e: IOException) {
            throw UncheckedIOException(e)
        }

    }


    private fun toHtml(contentType: String, messageBody: String): String {

        val isHtml = contentType.startsWith("text/html", ignoreCase = true)
        return if (isHtml) messageBody else "<pre>${escapeHtml(messageBody)}</pre>"

    }


    private fun fileNameFor(recipientEmailAddress: EmailAddress, subject: String): String {

        val timestamp = LocalDateTime.now().format(TIMESTAMP_FORMAT)
        val recipient = toFileNamePart(recipientEmailAddress.value)
        val subjectPart = toFileNamePart(subject.lowercase())
        val uniqueSuffix = UUID.randomUUID().toString().take(8)

        return "${timestamp}_${recipient}_${subjectPart}_$uniqueSuffix.html"

    }


    private fun toFileNamePart(value: String): String {

        return value.replace(UNSAFE_FILE_NAME_CHARACTERS, "-").take(MAX_FILE_NAME_PART_LENGTH).trim('-')

    }


    /** The block goes just inside the body element, so that the document stays valid and keeps its own styles. */
    private fun insertHeaderBlock(headers: List<Pair<String, String>>, html: String): String {

        val lines = headers.joinToString("") { (name, value) -> "<div><b>$name:</b> ${escapeHtml(value)}</div>" }
        val headerBlock = "<div style=\"$HEADER_BLOCK_STYLE\">$lines</div>"
        val insertAt = BODY_TAG.find(html)?.let { it.range.last + 1 } ?: 0

        return html.substring(0, insertAt) + headerBlock + html.substring(insertAt)

    }


    private fun escapeHtml(value: String): String {

        return HtmlEscape.escapeHtml4Xml(value)

    }


    companion object {

        /** Makes browsers read the file as UTF-8 even when the email doesn't declare its character set. */
        private const val BYTE_ORDER_MARK = "\uFEFF"

        private const val HEADER_BLOCK_STYLE =
            "padding:12px;border-bottom:2px solid #888;background:#eee;color:#000;font:14px sans-serif;text-align:left"

        private const val MAX_FILE_NAME_PART_LENGTH = 80

        private val BODY_TAG = Regex("<body(\\s[^>]*)?>", RegexOption.IGNORE_CASE)

        private val TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH-mm-ss.SSS")

        private val UNSAFE_FILE_NAME_CHARACTERS = Regex("[^A-Za-z0-9@._-]+")

    }


}
