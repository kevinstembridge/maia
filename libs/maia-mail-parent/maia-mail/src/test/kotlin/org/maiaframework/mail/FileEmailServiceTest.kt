package org.maiaframework.mail

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.maiaframework.common.BlankStringException
import org.maiaframework.domain.contact.EmailAddress
import java.nio.file.Path
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText


class FileEmailServiceTest {


    @TempDir
    private lateinit var tempDir: Path


    @Test
    fun `creates the directory and names the file by time, recipient and subject`() {

        val baseDir = tempDir.resolve("not/there/yet")

        sendEmail(baseDir = baseDir, subject = "Verify: your / email!")

        assertThat(baseDir.listDirectoryEntries().single().name)
            .matches("""\d{4}-\d\d-\d\dT\d\d-\d\d-\d\d\.\d{3}_jane@example\.com_verify-your-email_[0-9a-f]{8}\.html""")

    }


    @Test
    fun `shows the headers just inside the body`() {

        sendEmail(
            ccAddress = EmailAddress("cc@example.com"),
            bccAddress = EmailAddress("bcc@example.com"),
            messageBody = "<html><head><title>x</title></head><body class=\"a\"><p>Café</p></body></html>"
        )

        assertThat(savedEmail())
            .startsWith("\uFEFF<html><head><title>x</title></head><body class=\"a\"><div ")
            .contains(
                "<b>From:</b> sender@example.com<",
                "<b>To:</b> jane@example.com<",
                "<b>Cc:</b> cc@example.com<",
                "<b>Bcc:</b> bcc@example.com<",
                "<b>Subject:</b> A subject<"
            )
            .endsWith("</div><p>Café</p></body></html>")

    }


    @Test
    fun `leaves out Cc and Bcc when there are none`() {

        sendEmail()

        assertThat(savedEmail()).doesNotContain("Cc:", "Bcc:")

    }


    @Test
    fun `puts the headers first when the email has no body element`() {

        sendEmail(messageBody = "<p>Hello</p>")

        assertThat(savedEmail()).startsWith("\uFEFF<div ").endsWith("</div><p>Hello</p>")

    }


    @Test
    fun `escapes the subject`() {

        sendEmail(subject = "<script>alert(1)</script> & more")

        assertThat(savedEmail())
            .contains("&lt;script&gt;alert(1)&lt;/script&gt; &amp; more")
            .doesNotContain("<script>")

    }


    @Test
    fun `escapes an email that is not HTML`() {

        sendEmail(contentType = "text/plain", messageBody = "1 < 2")

        assertThat(savedEmail()).endsWith("<pre>1 &lt; 2</pre>")

    }


    @Test
    fun `keeps every email, even with the same recipient and a very long subject`() {

        repeat(20) { sendEmail(subject = "long ".repeat(100)) }

        assertThat(tempDir.listDirectoryEntries()).hasSize(20)

    }


    @Test
    fun `rejects a blank subject or body, as SendGrid delivery does`() {

        assertThatThrownBy { sendEmail(subject = " ") }.isInstanceOf(BlankStringException::class.java)
        assertThatThrownBy { sendEmail(messageBody = " ") }.isInstanceOf(BlankStringException::class.java)
        assertThat(tempDir.listDirectoryEntries()).isEmpty()

    }


    private fun savedEmail(): String {

        return tempDir.listDirectoryEntries().single().readText()

    }


    private fun sendEmail(
        baseDir: Path = tempDir,
        ccAddress: EmailAddress? = null,
        bccAddress: EmailAddress? = null,
        subject: String = "A subject",
        contentType: String = "text/html",
        messageBody: String = "<body>A body</body>"
    ) {

        FileEmailService(baseDir).send(
            recipientEmailAddress = EmailAddress("jane@example.com"),
            fromAddress = EmailAddress("sender@example.com"),
            ccAddress = ccAddress,
            bccAddress = bccAddress,
            subject = subject,
            contentType = contentType,
            messageBody = messageBody
        )

    }


}
