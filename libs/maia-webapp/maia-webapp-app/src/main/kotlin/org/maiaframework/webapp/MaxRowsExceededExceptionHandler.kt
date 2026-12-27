package org.maiaframework.webapp

import org.maiaframework.common.MaxRowsExceededException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ControllerAdvice
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.ResponseBody
import org.springframework.web.bind.annotation.ResponseStatus


/**
 * Reports a Hazelcast-backed Blotter or a Selectable Entity whose set exceeds its `maxRows` as a problem detail
 * carrying the explicit message, so the page can show it.
 */
@ControllerAdvice
class MaxRowsExceededExceptionHandler {


    @ExceptionHandler(MaxRowsExceededException::class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    @ResponseBody
    fun handle(e: MaxRowsExceededException): ProblemDetail {

        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.message!!)

    }


}
