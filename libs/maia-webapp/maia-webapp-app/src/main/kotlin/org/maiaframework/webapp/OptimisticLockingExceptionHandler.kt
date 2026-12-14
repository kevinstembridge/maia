package org.maiaframework.webapp

import org.maiaframework.jdbc.OptimisticLockingException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ControllerAdvice
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.ResponseBody
import org.springframework.web.bind.annotation.ResponseStatus


/**
 * Reports an update refused because its version is a Stale version as a 409 problem detail naming the table, the
 * primary key and the stale version, so the client knows its copy is out of date.
 */
@ControllerAdvice
class OptimisticLockingExceptionHandler {


    @ExceptionHandler(OptimisticLockingException::class)
    @ResponseStatus(HttpStatus.CONFLICT)
    @ResponseBody
    fun handle(e: OptimisticLockingException): ProblemDetail {

        return ProblemDetail.forStatusAndDetail(
            HttpStatus.CONFLICT,
            "The record has been changed by someone else. Reload it and try again."
        ).apply {
            title = "Stale version"
            setProperty("table", e.tableName.toString())
            setProperty("primaryKey", (e.primaryKey as? Map<*, *>)?.mapValues { it.value.toString() } ?: e.primaryKey.toString())
            setProperty("staleVersion", e.staleVersion)
        }

    }


}
