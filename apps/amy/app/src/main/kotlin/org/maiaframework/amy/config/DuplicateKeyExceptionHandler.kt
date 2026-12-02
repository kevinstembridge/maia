package org.maiaframework.amy.config

import org.springframework.dao.DuplicateKeyException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice


/**
 * The generated create and update endpoints let a unique-constraint violation escape as a [DuplicateKeyException].
 * Without this it surfaces as an opaque 500; with it the caller gets a 409 that names the value already taken.
 */
@RestControllerAdvice
class DuplicateKeyExceptionHandler {


    @ExceptionHandler(DuplicateKeyException::class)
    fun onDuplicateKey(e: DuplicateKeyException): ProblemDetail {

        // PostgreSQL's detail reads: Key (jira_project_key)=(DUP) already exists.
        val value = KEY_VALUE.find(e.mostSpecificCause.message ?: "")?.groupValues?.get(1)

        val detail = if (value != null) {
            "A record with the value '$value' already exists."
        } else {
            "A record with that value already exists."
        }

        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, detail).apply { title = "Already exists" }

    }


    private companion object {

        val KEY_VALUE = Regex("""Key \([^)]*\)=\((.*)\) already exists""")

    }


}
