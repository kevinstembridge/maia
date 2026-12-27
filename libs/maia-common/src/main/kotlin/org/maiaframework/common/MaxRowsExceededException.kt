package org.maiaframework.common


/**
 * Thrown when the set held in a Hazelcast map has more rows than its declared `maxRows`. The set is never truncated:
 * population fails instead, and the web layer reports this message.
 */
abstract class MaxRowsExceededException(message: String) : RuntimeException(message)
