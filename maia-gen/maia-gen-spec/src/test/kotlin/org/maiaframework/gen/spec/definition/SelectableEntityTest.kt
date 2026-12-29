package org.maiaframework.gen.spec.definition

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.builders.EntityDefBuilder
import org.maiaframework.gen.spec.definition.flags.Deletable
import org.maiaframework.gen.spec.definition.lang.FieldTypes


/** What an Entity must declare to be a Selectable Entity (ADR-0019). */
class SelectableEntityTest {


    private class ThingSpec(init: EntityDefBuilder.() -> Unit) : AbstractSpec(AppKey("Test")) {

        val thing = entity("com.example", "BigThing", recordVersionHistory = false) {
            field("name", FieldTypes.string) { fieldDisplayName("Name") }
            init()
        }

    }


    private fun thing(init: EntityDefBuilder.() -> Unit): EntityDef = ThingSpec(init).thing


    @Test
    fun `an Entity is not selectable unless it says so`() {

        val thing = thing {
            refDtoFieldNames("name")
            crud { create { api {} } }
        }

        assertThat(thing.selectOptionsDef).isNull()

    }


    @Test
    fun `the URL has the Entity name in kebab case and not its module`() {

        val thing = thing {
            moduleName("ops")
            refDtoFieldNames("name")
            selectable()
            crud { create { api {} } }
        }

        assertThat(thing.selectOptionsDef!!.endpointUrl).isEqualTo("/api/select-options/big-thing")

    }


    @Test
    fun `a Selectable Entity must declare its Entity ref fields`() {

        assertRejected("refDtoFieldNames") {
            selectable()
            crud { create { api {} } }
        }

    }


    @Test
    fun `a Selectable Entity must have a CRUD declaration`() {

        assertRejected("no crud {} declaration") {
            refDtoFieldNames("name")
            selectable()
        }

    }


    @Test
    fun `a Selectable Entity must not turn its CrudListener off`() {

        assertRejected("withCrudListener(false)") {
            refDtoFieldNames("name")
            selectable()
            crud {
                withCrudListener(false)
                create { api {} }
            }
        }

    }


    @Test
    fun `a Selectable Entity must not have a composite primary key`() {

        assertRejected("single UUID primary key named 'id'") {
            field("id", FieldTypes.uuid) {
                fieldDisplayName("Key")
                primaryKey()
            }
            field("other", FieldTypes.uuid) {
                fieldDisplayName("Key")
                primaryKey()
            }
            refDtoFieldNames("name")
            selectable()
            crud { create { api {} } }
        }

    }


    @Test
    fun `a Selectable Entity's primary key must be a UUID`() {

        assertRejected("single UUID primary key named 'id'") {
            field("id", FieldTypes.string) {
                fieldDisplayName("Key")
                primaryKey()
            }
            refDtoFieldNames("name")
            selectable()
            crud { create { api {} } }
        }

    }


    @Test
    fun `a Selectable Entity's primary key must be named id`() {

        assertRejected("single UUID primary key named 'id'") {
            field("code", FieldTypes.uuid) {
                fieldDisplayName("Key")
                primaryKey()
            }
            refDtoFieldNames("name")
            selectable()
            crud { create { api {} } }
        }

    }


    @ParameterizedTest
    @ValueSource(ints = [0, -1])
    fun `a Selectable Entity's maximum number of records must be positive`(maxRows: Int) {

        assertRejected("maxRows is $maxRows") {
            refDtoFieldNames("name")
            selectable(maxRows = maxRows)
            crud { create { api {} } }
        }

    }


    /** No CrudNotifier is generated for an abstract Entity, so nothing would refresh its list. */
    @Test
    fun `a Selectable Entity must not be abstract`() {

        assertRejected("it is abstract") {
            isAbstract = true
            refDtoFieldNames("name")
            selectable()
            crud { create { api {} } }
        }

    }


    @Test
    fun `a subtype of a Selectable Entity must have a CrudListener`() {

        assertSubtypeRejected("has no CrudListener", parentDeletable = true) {}
        assertSubtypeRejected("has no CrudListener", parentDeletable = true) { crud { withCrudListener(false) } }

    }


    /** The CrudListener of an Entity that cannot be deleted has no function to report the delete to. */
    @Test
    fun `a Selectable Entity with a deletable subtype must be deletable`() {

        assertSubtypeRejected("can be deleted", parentDeletable = false) { crud {} }

    }


    @Test
    fun `a Selectable Entity may have a subtype whose changes its list can follow`() {

        assertThat(SubtypeSpec(parentDeletable = true) { crud {} }.modelDef).isNotNull()

    }


    /** The Entities of an abstract subtype's own subtypes are checked, but no record is of the abstract one itself. */
    @Test
    fun `an abstract subtype of a Selectable Entity needs no CrudListener`() {

        assertThat(SubtypeSpec(parentDeletable = true) { isAbstract = true }.modelDef).isNotNull()

    }


    @Test
    fun `a Selectable Entity may be split by one of its foreign keys`() {

        assertThat(SplitSpec("country").thing.selectOptionsDef!!.splitByFieldDef!!.classFieldName.value).isEqualTo("country")

    }


    @Test
    fun `a Selectable Entity cannot be split by a field that does not exist`() {

        assertSplitRejected("county", "no such field")

    }


    @Test
    fun `a Selectable Entity cannot be split by a field that is not a foreign key`() {

        assertSplitRejected("name", "not a foreign key")

    }


    @Test
    fun `a Selectable Entity cannot be split by a nullable foreign key`() {

        assertSplitRejected("formerCountry", "nullable")

    }


    @Test
    fun `a Selectable Entity cannot be split by a foreign key that is not a UUID`() {

        assertSplitRejected("currency", "UUID")

    }


    private class SplitSpec(by: String) : AbstractSpec(AppKey("Test")) {

        val country = entity("com.example", "Country", recordVersionHistory = false) {
            field("name", FieldTypes.string) { fieldDisplayName("Name") }
        }

        val currency = entity("com.example", "Currency", recordVersionHistory = false) {
            field("code", FieldTypes.string) {
                fieldDisplayName("Code")
                primaryKey()
            }
        }

        val thing = entity("com.example", "BigThing", recordVersionHistory = false) {
            field("name", FieldTypes.string) { fieldDisplayName("Name") }
            foreignKey("country", country) { fieldDisplayName("Country") }
            foreignKey("currency", currency) { fieldDisplayName("Currency") }
            foreignKey("formerCountry", country) {
                fieldDisplayName("Former country")
                nullable()
            }
            refDtoFieldNames("name")
            selectable(by = by)
            crud { create { api {} } }
        }

    }


    private fun assertSplitRejected(by: String, reason: String) {

        assertThatThrownBy { SplitSpec(by) }
            .isInstanceOf(ModelDefinitionException::class.java)
            .hasMessageContaining("BigThing")
            .hasMessageContaining("'$by'")
            .hasMessageContaining(reason)

    }


    private class SubtypeSpec(parentDeletable: Boolean, init: EntityDefBuilder.() -> Unit) : AbstractSpec(AppKey("Test")) {

        val parent = entity("com.example", "BigThing", recordVersionHistory = false, deletable = if (parentDeletable) Deletable.TRUE else Deletable.FALSE) {
            typeDiscriminator("BIG")
            field("name", FieldTypes.string) { fieldDisplayName("Name") }
            refDtoFieldNames("name")
            selectable()
            crud {}
        }

        val subtype = entity("com.example", "HugeThing", recordVersionHistory = false, deletable = Deletable.TRUE) {
            superclass(parent)
            typeDiscriminator("HUGE")
            init()
        }

    }


    private fun assertSubtypeRejected(reason: String, parentDeletable: Boolean, init: EntityDefBuilder.() -> Unit) {

        assertThatThrownBy { SubtypeSpec(parentDeletable, init).modelDef }
            .isInstanceOf(ModelDefinitionException::class.java)
            .hasMessageContaining("BigThing")
            .hasMessageContaining("HugeThing")
            .hasMessageContaining(reason)

    }


    private fun assertRejected(reason: String, init: EntityDefBuilder.() -> Unit) {

        assertThatThrownBy { thing(init) }
            .isInstanceOf(ModelDefinitionException::class.java)
            .hasMessageContaining("BigThing")
            .hasMessageContaining(reason)

    }


}
