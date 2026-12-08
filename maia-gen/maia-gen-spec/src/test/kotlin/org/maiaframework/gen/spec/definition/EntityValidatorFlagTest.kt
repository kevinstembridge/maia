package org.maiaframework.gen.spec.definition

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.flags.WithEntityValidator
import org.maiaframework.gen.spec.definition.lang.FieldTypes


class EntityValidatorFlagTest {


    private class ValidatorSpec : AbstractSpec(AppKey("Test")) {

        val optedIn = entity("com.example", "OptedIn", recordVersionHistory = false, withEntityValidator = WithEntityValidator.TRUE) {
            field("name", FieldTypes.string)
        }

        val notOptedIn = entity("com.example", "NotOptedIn", recordVersionHistory = false) {
            field("name", FieldTypes.string)
        }

    }


    private class AbstractOptInSpec : AbstractSpec(AppKey("Test")) {

        init {
            entity("com.example", "Base", recordVersionHistory = false, withEntityValidator = WithEntityValidator.TRUE) {
                isAbstract = true
                field("name", FieldTypes.string)
            }
        }

    }


    @Test
    fun `an opted-in concrete entity has a validator class def and others do not`() {

        val spec = ValidatorSpec()

        assertThat(spec.optedIn.hasEntityValidator).isTrue()
        assertThat(spec.notOptedIn.hasEntityValidator).isFalse()
        assertThat(spec.optedIn.entityValidatorClassDef.uqcn.value).isEqualTo("OptedInValidator")

    }


    @Test
    fun `opting in an abstract entity fails at generation time`() {

        assertThatThrownBy { AbstractOptInSpec() }
            .hasMessageContaining("Base")
            .hasMessageContaining("abstract")

    }


    private class NotEmptyOnIntSpec : AbstractSpec(AppKey("Test")) {

        init {
            entity("com.example", "Counted", recordVersionHistory = false) {
                field("count", FieldTypes.int) {
                    notEmptyConstraint()
                }
            }
        }

    }


    private class NotBlankOnIntSpec : AbstractSpec(AppKey("Test")) {

        init {
            entity("com.example", "Counted", recordVersionHistory = false) {
                field("count", FieldTypes.int) {
                    notBlankConstraint()
                }
            }
        }

    }


    @Test
    fun `notEmptyConstraint and notBlankConstraint both reject a non-string field naming the entity and field`() {

        assertThatThrownBy { NotEmptyOnIntSpec() }
            .hasMessageContaining("notEmptyConstraint")
            .hasMessageContaining("count")
            .hasMessageContaining("Counted")

        assertThatThrownBy { NotBlankOnIntSpec() }
            .hasMessageContaining("notBlankConstraint")
            .hasMessageContaining("count")
            .hasMessageContaining("Counted")

    }


}
