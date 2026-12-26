package org.maiaframework.storage

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.maiaframework.domain.types.ContentType
import org.maiaframework.domain.types.FileName
import org.maiaframework.jdbc.EntityNotFoundException
import java.io.IOException
import java.io.InputStream
import java.io.SequenceInputStream
import java.util.UUID

/** The behaviour every [FileStorage] implementation must have. */
abstract class AbstractFileStorageContractTest {


    protected val database = FileStorageDatabase()


    protected abstract val fileStorage: FileStorage


    /** The number of objects (files, S3 objects...) physically held by the storage. */
    protected abstract fun storedObjectCount(): Int


    @Test
    fun `stored bytes and their details can be fetched`() {

        val entry = store("hello")

        val (fetchedEntry, inputStream) = fileStorage.fetch(entry.id)

        assertThat(inputStream.use { it.readBytes().decodeToString() }).isEqualTo("hello")
        assertThat(fetchedEntry.fileName).isEqualTo(FileName("greeting.txt"))
        assertThat(fetchedEntry.contentType).isEqualTo(ContentType("text/plain"))
        assertThat(fetchedEntry.description).isEqualTo("A greeting")
        assertThat(fetchedEntry.lengthInBytes).isEqualTo(5)
        assertThat(fetchedEntry.md5.value).isEqualToIgnoringCase("5d41402abc4b2a76b9719d911017c592")

    }


    @Test
    fun `delete removes the stored bytes and the entry`() {

        val entry = store("hello")
        val otherEntry = store("other")

        fileStorage.delete(entry.id)

        assertThatThrownBy { fileStorage.fetch(entry.id) }.isInstanceOf(EntityNotFoundException::class.java)
        assertThat(database.entryCount()).isEqualTo(1)
        assertThat(storedObjectCount()).isEqualTo(1)
        assertThat(fileStorage.fetch(otherEntry.id).second.use { it.readBytes().decodeToString() }).isEqualTo("other")

    }


    @Test
    fun `deleting an entry that does not exist does nothing`() {

        store("hello")

        fileStorage.delete(UUID.randomUUID())

        assertThat(database.entryCount()).isEqualTo(1)
        assertThat(storedObjectCount()).isEqualTo(1)

    }


    @Test
    fun `nothing is left behind when reading the content fails part way`() {

        val failingStream = SequenceInputStream(
            "x".repeat(100_000).byteInputStream(),
            object : InputStream() {
                override fun read(): Int = throw IOException("connection lost")
            }
        )

        assertThatThrownBy { store(failingStream) }.hasStackTraceContaining("connection lost")
        assertThat(database.entryCount()).isZero()
        assertThat(storedObjectCount()).isZero()

    }


    @Test
    fun `nothing is left behind when recording the entry fails`() {

        database.refuseInserts()

        assertThatThrownBy { store("hello") }.hasStackTraceContaining("refuse_inserts")
        assertThat(database.entryCount()).isZero()
        assertThat(storedObjectCount()).isZero()

    }


    protected fun store(content: String): FileStorageEntryEntity = store(content.byteInputStream())


    private fun store(inputStream: InputStream): FileStorageEntryEntity {

        return fileStorage.store(
            FileName("greeting.txt"),
            ContentType("text/plain"),
            inputStream,
            "A greeting"
        )

    }


}
