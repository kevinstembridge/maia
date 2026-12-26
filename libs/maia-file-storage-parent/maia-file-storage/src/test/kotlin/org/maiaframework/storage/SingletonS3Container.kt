package org.maiaframework.storage

import org.testcontainers.containers.GenericContainer
import org.testcontainers.containers.wait.strategy.Wait
import java.net.URI

/** An S3-compatible server (versitygw), which refuses unsigned requests to private buckets. */
object SingletonS3Container {


    const val ACCESS_KEY = "test-access-key"


    const val SECRET_KEY = "test-secret-key"


    private const val PORT = 7070


    private val container = GenericContainer("versity/versitygw:v1.12.0")
        .withEnv("ROOT_ACCESS_KEY", ACCESS_KEY)
        .withEnv("ROOT_SECRET_KEY", SECRET_KEY)
        .withCreateContainerCmdModifier { it.withEntrypoint("sh") }
        .withCommand("-c", "mkdir -p /tmp/s3 && exec versitygw posix /tmp/s3")
        .withExposedPorts(PORT)
        .waitingFor(Wait.forListeningPort())


    val endpoint: URI by lazy {
        container.start()
        URI("http://${container.host}:${container.getMappedPort(PORT)}")
    }


}
