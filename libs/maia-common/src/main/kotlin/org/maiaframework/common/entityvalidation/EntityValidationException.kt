package org.maiaframework.common.entityvalidation

class EntityValidationException(val result: ValidationResult) : RuntimeException(messageOf(result)) {


    init {
        require(!result.isValid) { "EntityValidationException requires a failing ValidationResult" }
    }


    private companion object {

        fun messageOf(result: ValidationResult) = result.violations.joinToString("; ") { v ->
            if (v.field != null) "${v.field}: ${v.message}" else v.message
        }

    }


}
