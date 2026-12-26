package org.maiaframework.storage

import org.junit.jupiter.api.io.TempDir
import java.io.File

class LocalFileStorageTest : AbstractFileStorageContractTest() {


    @TempDir
    private lateinit var baseDir: File


    override val fileStorage: FileStorage by lazy { LocalFileStorage(baseDir, database.dao) }


    override fun storedObjectCount(): Int = baseDir.listFiles()!!.size


}
