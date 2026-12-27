package org.maiaframework.gen.spec.definition

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.builders.EntityDefBuilder
import org.maiaframework.gen.spec.definition.flags.WithEntityValidator
import org.maiaframework.gen.spec.definition.lang.FieldTypes


/**
 * Seam: the Spec. A Shared reference rule that cannot work is refused when the Spec is built, naming the Entity and
 * the rule, so a mistake is found at generation time rather than as a validator that never fires.
 */
class SharedReferenceRuleTest {


    private fun specWith(
        withEntityValidator: WithEntityValidator = WithEntityValidator.TRUE,
        init: EntityDefBuilder.() -> Unit
    ) = object : AbstractSpec(AppKey("Test")) {

        val country = entity("com.example", "Country", recordVersionHistory = false) {
            field("name", FieldTypes.string)
        }

        val continent = entity("com.example", "Continent", recordVersionHistory = false) {
            field("name", FieldTypes.string)
        }

        val region = entity("com.example", "Region", recordVersionHistory = false) {
            foreignKey("country", country)
            foreignKey("zone", continent)
        }

        val place = entity("com.example", "Place", recordVersionHistory = false) {
            isAbstract = true
            foreignKey("country", country)
            foreignKey("region", region) {
                nullable()
            }
        }

        val city = entity("com.example", "City", recordVersionHistory = false, withEntityValidator = withEntityValidator) {
            field("name", FieldTypes.string)
            foreignKey("country", country)
            foreignKey("zone", country)
            foreignKey("continent", continent)
            foreignKey("region", region) {
                nullable()
            }
            init()
        }

        val town = entity("com.example", "Town", recordVersionHistory = false, withEntityValidator = WithEntityValidator.TRUE) {
            superclass(place)
            typeDiscriminator("TOWN")
            sameReference("region", "country")
        }

    }


    private fun assertSpecError(field: String, sharedField: String, reason: String) {

        assertThatThrownBy { specWith { sameReference(field, sharedField) } }
            .isInstanceOf(ModelDefinitionException::class.java)
            .hasMessageContaining("City")
            .hasMessageContaining("sameReference(\"$field\", \"$sharedField\")")
            .hasMessageContaining(reason)

    }


    private fun EntityDef.ruleFieldNames() =
        this.sharedReferenceRuleDefs.map { it.fieldDef.classFieldName.value to it.sharedFieldDef.classFieldName.value }


    @Test
    fun `a rule on two foreign keys that share a reference is accepted`() {

        val spec = specWith { sameReference("region", "country") }

        assertThat(spec.city.ruleFieldNames()).containsExactly("region" to "country")

    }


    @Test
    fun `a rule declared twice counts once`() {

        val spec = specWith {
            sameReference("region", "country")
            sameReference("region", "country")
        }

        assertThat(spec.city.ruleFieldNames()).containsExactly("region" to "country")

    }


    @Test
    fun `a rule may use inherited foreign keys`() {

        assertThat(specWith {}.town.ruleFieldNames()).containsExactly("region" to "country")

    }


    @Test
    fun `a rule may follow a Self-reference`() {

        val spec = object : AbstractSpec(AppKey("Test")) {

            val country = entity("com.example", "Country", recordVersionHistory = false) {
                field("name", FieldTypes.string)
            }

            val area = entity("com.example", "Area", recordVersionHistory = false, withEntityValidator = WithEntityValidator.TRUE) {
                foreignKey("country", country)
                foreignKeySelfReference("within")
                sameReference("within", "country")
            }

        }

        assertThat(spec.area.ruleFieldNames()).containsExactly("within" to "country")

    }


    @Test
    fun `a rule naming a field the entity does not have is refused`() {

        assertSpecError("missing", "country", "'missing', which does not exist")
        assertSpecError("region", "missing", "'missing', which does not exist")

    }


    @Test
    fun `a rule naming a field that is not a foreign key is refused`() {

        assertSpecError("name", "country", "'name', which is not a foreign key")
        assertSpecError("region", "name", "'name', which is not a foreign key")

    }


    @Test
    fun `a rule naming one field twice is refused`() {

        assertSpecError("region", "region", "names the same field twice")

    }


    @Test
    fun `a rule whose referenced entity has no foreign key with the shared name is refused`() {

        assertSpecError("region", "continent", "'Region' has no foreign key named 'continent'")

    }


    @Test
    fun `a rule whose shared foreign keys refer to different entities is refused`() {

        assertSpecError("region", "zone", "refers to 'Country' on 'City' but to 'Continent' on 'Region'")

    }


    @Test
    fun `a rule on an entity that has not opted in to the Entity validator is refused`() {

        assertThatThrownBy {
            specWith(WithEntityValidator.FALSE) { sameReference("region", "country") }
        }
            .isInstanceOf(ModelDefinitionException::class.java)
            .hasMessageContaining("City")
            .hasMessageContaining("sameReference(\"region\", \"country\")")
            .hasMessageContaining("Entity validator")

    }


}
