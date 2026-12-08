package org.maiaframework.gen.spec.definition.flags

/**
 * Opt-in flag: when true, the generator produces an Entity validator for the Entity.
 */
@JvmInline
value class WithEntityValidator(val value: Boolean) {


    companion object {

        val TRUE = WithEntityValidator(true)

        val FALSE = WithEntityValidator(false)

    }


}
