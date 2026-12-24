package org.maiaframework.gen.spec.definition

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.builders.EntityDefBuilder
import org.maiaframework.gen.spec.definition.flags.WithEntityValidator
import org.maiaframework.gen.spec.definition.lang.FieldTypes


/**
 * Seam: the Spec. A Conditional presence rule that cannot work is refused when the Spec is built, naming the
 * Entity and the rule, so a mistake is found at generation time rather than as a validator that never fires.
 */
class ConditionalPresenceRuleTest {


    private fun specWith(
        withEntityValidator: WithEntityValidator = WithEntityValidator.TRUE,
        init: EntityDefBuilder.() -> Unit
    ) = object : AbstractSpec(AppKey("Test")) {

        val kindDef = enumDef("com.example.Kind") {
            value("COUNTRY")
            value("CITY")
        }

        val place = entity("com.example", "Place", recordVersionHistory = false, withEntityValidator = withEntityValidator) {
            field("name", FieldTypes.string)
            field("kind", FieldTypes.enum(kindDef))
            field("parent", FieldTypes.string) {
                nullable()
            }
            init()
        }

    }


    private fun assertSpecError(vararg messageParts: String, init: EntityDefBuilder.() -> Unit) {

        val assertion = assertThatThrownBy { specWith(init = init) }.isInstanceOf(ModelDefinitionException::class.java)

        (listOf("Place") + messageParts).forEach { assertion.hasMessageContaining(it) }

    }


    @Test
    fun `a rule on a nullable field that depends on an enum field is accepted`() {

        val spec = specWith { requiredUnless("parent", "kind", "COUNTRY") }

        assertThat(spec.place.conditionalPresenceRuleDefs).hasSize(1)

        val rule = spec.place.conditionalPresenceRuleDefs.single()

        assertThat(rule.kind).isEqualTo(ConditionalPresenceKind.REQUIRED_UNLESS)
        assertThat(rule.dependentFieldDef.classFieldName.value).isEqualTo("parent")
        assertThat(rule.whenFieldDef.classFieldName.value).isEqualTo("kind")
        assertThat(rule.values).containsExactly("COUNTRY")

    }


    @Test
    fun `a rule whose when field is not an enum is refused`() {

        assertSpecError("requiredUnless", "parent", "name", "not an enum") {
            requiredUnless("parent", "name", "COUNTRY")
        }

    }


    @Test
    fun `a rule naming a value the enum does not have is refused`() {

        assertSpecError("requiredUnless", "parent", "kind", "VILLAGE") {
            requiredUnless("parent", "kind", "VILLAGE")
        }

    }


    @Test
    fun `a rule with no values is refused`() {

        assertSpecError("requiredUnless", "parent", "kind", "no values") {
            requiredUnless("parent", "kind")
        }

    }


    @Test
    fun `a rule on a field that is not nullable is refused`() {

        assertSpecError("requiredUnless", "name", "nullable") {
            requiredUnless("name", "kind", "COUNTRY")
        }

    }


    @Test
    fun `a rule whose field depends on itself is refused`() {

        assertSpecError("requiredUnless", "parent", "itself") {
            requiredUnless("parent", "parent", "COUNTRY")
        }

    }


    @Test
    fun `a rule naming a field the entity does not have is refused`() {

        assertSpecError("requiredUnless", "missing", "does not exist") {
            requiredUnless("missing", "kind", "COUNTRY")
        }

    }


    @Test
    fun `a rule on an entity that has not opted in to the Entity validator is refused`() {

        assertThatThrownBy {
            specWith(WithEntityValidator.FALSE) { requiredUnless("parent", "kind", "COUNTRY") }
        }
            .isInstanceOf(ModelDefinitionException::class.java)
            .hasMessageContaining("Place")
            .hasMessageContaining("requiredUnless")
            .hasMessageContaining("Entity validator")

    }


    @Test
    fun `a forbiddenWhen rule is accepted, and both rules may be on one field`() {

        val spec = specWith {
            requiredUnless("parent", "kind", "COUNTRY")
            forbiddenWhen("parent", "kind", "COUNTRY")
        }

        assertThat(spec.place.conditionalPresenceRuleDefs.map { it.kind })
            .containsExactly(ConditionalPresenceKind.REQUIRED_UNLESS, ConditionalPresenceKind.FORBIDDEN_WHEN)
        assertThat(spec.place.conditionalPresenceRuleDefs.map { it.values }).containsOnly(listOf("COUNTRY"))

    }


    @Test
    fun `a forbiddenWhen rule that cannot work is refused, naming forbiddenWhen`() {

        assertSpecError("forbiddenWhen", "parent", "name", "not an enum") { forbiddenWhen("parent", "name", "COUNTRY") }
        assertSpecError("forbiddenWhen", "parent", "kind", "VILLAGE") { forbiddenWhen("parent", "kind", "VILLAGE") }
        assertSpecError("forbiddenWhen", "parent", "kind", "no values") { forbiddenWhen("parent", "kind") }
        assertSpecError("forbiddenWhen", "name", "nullable") { forbiddenWhen("name", "kind", "COUNTRY") }
        assertSpecError("forbiddenWhen", "parent", "itself") { forbiddenWhen("parent", "parent", "COUNTRY") }
        assertSpecError("forbiddenWhen", "missing", "does not exist") { forbiddenWhen("missing", "kind", "COUNTRY") }

        assertThatThrownBy { specWith(WithEntityValidator.FALSE) { forbiddenWhen("parent", "kind", "COUNTRY") } }
            .isInstanceOf(ModelDefinitionException::class.java)
            .hasMessageContaining("forbiddenWhen")
            .hasMessageContaining("Entity validator")

    }


}
