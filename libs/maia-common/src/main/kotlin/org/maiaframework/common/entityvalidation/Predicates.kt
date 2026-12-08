package org.maiaframework.common.entityvalidation

import java.net.MalformedURLException
import java.net.URL
import java.time.Period
import java.time.format.DateTimeParseException
import kotlin.reflect.KClass

/*
 * Plain predicates, no Jakarta. Like the Jakarta validators they replace, null and blank
 * values are valid: whether a value is required is a separate rule.
 */


private const val EMAIL_MAX_LENGTH = 254

private val EMAIL_LABEL = Regex("[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?")


/**
 * Pragmatic email rule: exactly one '@', a non-empty local part without whitespace,
 * a domain of at least two dot-separated non-empty labels, total length at most 254.
 */
fun isValidEmail(value: String?): Boolean {

    if (value.isNullOrBlank()) {
        return true
    }

    if (value.length > EMAIL_MAX_LENGTH) {
        return false
    }

    val at = value.indexOf('@')
    if (at < 1 || at != value.lastIndexOf('@')) {
        return false
    }

    val local = value.substring(0, at)
    if (local.any { it.isWhitespace() }) {
        return false
    }

    val labels = value.substring(at + 1).split('.')
    return labels.size >= 2 && labels.all { EMAIL_LABEL.matches(it) }

}


/**
 * Valid if [java.net.URL] can parse it: the same answers as the old Jakarta-based UrlConstraintValidator.
 *
 * The deprecated `URL(String)` constructor is used on purpose. The non-deprecated route, `URI(value).toURL()`, is
 * stricter (it rejects spaces, braces and a bare percent sign, which `URL(String)` accepts), and Url keeps the
 * behaviour it had before the Entity validator.
 */
@Suppress("DEPRECATION")
fun isValidUrl(value: String?): Boolean {

    if (value.isNullOrBlank()) {
        return true
    }

    return try {
        URL(value)
        true
    } catch (_: MalformedURLException) {
        false
    }

}


/** Valid if [java.time.Period.parse] can parse it. */
fun isValidPeriod(value: String?): Boolean {

    if (value.isNullOrBlank()) {
        return true
    }

    return try {
        Period.parse(value)
        true
    } catch (_: DateTimeParseException) {
        false
    }

}


/** Valid if [value] is the name of a constant of [enumClass]. */
fun <E : Enum<E>> isValidEnum(
    value: String?,
    enumClass: KClass<E>,
    ignoreCase: Boolean = false
): Boolean {

    if (value.isNullOrBlank()) {
        return true
    }

    return enumClass.java.enumConstants.any { constant ->
        if (ignoreCase) {
            constant.name.equals(value, ignoreCase = true)
        } else {
            constant.name == value
        }
    }

}
