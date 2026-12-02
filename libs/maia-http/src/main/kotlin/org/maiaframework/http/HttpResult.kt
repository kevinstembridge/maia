package org.maiaframework.http

/**
 * What came back from [HttpClientFacade.exchange]: any HTTP status, with its headers and body, so the caller decides
 * what a non-2xx answer means. Header names are lower-cased.
 */
class HttpResult(
    val status: Int,
    val reason: String,
    val headers: Map<String, String>,
    val body: String
) {


    val isSuccess: Boolean get() = status in 200..299


    fun header(name: String): String? = this.headers[name.lowercase()]


    fun toException(): ResponseStatusException {

        return ResponseStatusException(this.status, this.reason, this.headers, this.body)

    }


}
