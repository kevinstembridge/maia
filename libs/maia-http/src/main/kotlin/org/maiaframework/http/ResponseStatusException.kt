package org.maiaframework.http

class ResponseStatusException(
    val statusCode: Int,
    val reason: String,
    /** The response headers, lower-cased names, so callers can read e.g. `retry-after` after a non-2xx answer. */
    val headers: Map<String, String> = emptyMap(),
    val body: String = ""
) : RuntimeException("responseStatus=$statusCode, reason=$reason")
