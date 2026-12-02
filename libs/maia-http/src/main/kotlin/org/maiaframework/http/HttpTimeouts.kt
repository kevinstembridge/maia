package org.maiaframework.http

import java.time.Duration

data class HttpTimeouts(
    val connect: Duration = Duration.ofSeconds(10),
    val response: Duration = Duration.ofSeconds(60)
)
