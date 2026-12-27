package org.maiaframework.common.entityvalidation

/**
 * The stable, machine-readable kind of a broken rule. The code (the enum name) and its
 * parameters are a contract; messages may change.
 */
enum class ConstraintKind {
    EMAIL,
    ENUM,
    FORBIDDEN_WHEN,
    FOREIGN_KEY,
    LENGTH,
    MAX,
    MIN,
    NOT_BLANK,
    NOT_EMPTY,
    NOT_NULL,
    PERIOD,
    REQUIRED,
    REQUIRED_UNLESS,
    SAME_REFERENCE,
    UNIQUE,
    URL
}
