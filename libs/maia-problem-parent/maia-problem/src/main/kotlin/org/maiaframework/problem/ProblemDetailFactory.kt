package org.maiaframework.problem


import org.maiaframework.common.entityvalidation.ValidationResult
import org.maiaframework.common.entityvalidation.Violation
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail


/**
 * Maps a failing [ValidationResult] to the one error body used for every validation failure (HTTP 422).
 *
 * The body keeps the `fieldErrors` and `globalErrors` keys that the Jakarta (400) path already returns, so existing
 * form handling keeps working, and adds a machine-readable `violations` list. The constraint-kind `code`, `field`
 * and `parameters` of each violation are the contract; `message` is a convenience and may change.
 */
class ProblemDetailFactory {


    fun validationFailure(result: ValidationResult): ProblemDetail {

        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, DETAIL).apply {
            title = TITLE
            setProperty("fieldErrors", fieldErrorsFrom(result))
            setProperty("globalErrors", globalErrorsFrom(result))
            setProperty("violations", result.violations.map { violationToMap(it) })
        }

    }


    private fun fieldErrorsFrom(result: ValidationResult): Map<String, List<String>> {

        return result.fieldViolations
            .groupBy { it.field!! }
            .mapValues { (_, violations) -> violations.map { it.message }.sorted() }
            .toSortedMap()

    }


    private fun globalErrorsFrom(result: ValidationResult): List<String> {

        return result.objectViolations.map { it.message }.sorted()

    }


    private fun violationToMap(violation: Violation): Map<String, Any?> {

        return linkedMapOf(
            "code" to violation.code.name,
            "field" to violation.field,
            "parameters" to violation.parameters,
            "message" to violation.message
        )

    }


    private companion object {

        const val TITLE = "Validation failed"

        const val DETAIL = "Invalid request content."

    }


}
