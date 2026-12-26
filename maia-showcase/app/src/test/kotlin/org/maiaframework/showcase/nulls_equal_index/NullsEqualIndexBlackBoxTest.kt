package org.maiaframework.showcase.nulls_equal_index

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.maiaframework.showcase.partial_index.PartialIndexType
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DuplicateKeyException
import org.springframework.http.HttpStatus
import org.springframework.test.web.servlet.assertj.MvcTestResultAssert


/**
 * Seam: the generated endpoints and repos against real Postgres. A unique Database Index that treats nulls as equal rejects
 * two rows that both lack a value, and its lookups match null to null. See SubtypeNullsEqualIndexBlackBoxTest for the option
 * combined with both a lowercased field and the limit to a subtype.
 */
class NullsEqualIndexBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var sampleRepo: NullsEqualSampleRepo


    @Autowired
    private lateinit var singleRepo: NullsEqualSingleRepo


    @Autowired
    private lateinit var fixedOneRepo: NullsEqualFixedOneRepo


    @Autowired
    private lateinit var fixedTwoRepo: NullsEqualFixedTwoRepo


    @BeforeEach
    fun setUp() {

        truncateTable(NullsEqualSampleEntityMeta.SCHEMA_AND_TABLE_NAME)
        truncateTable(NullsEqualSingleEntityMeta.SCHEMA_AND_TABLE_NAME)
        truncateTable(NullsEqualFixedOneEntityMeta.SCHEMA_AND_TABLE_NAME)

    }


    @Test
    fun `the database rejects two rows with a null in the same field, but not a null and a value`() {

        sampleRepo.insert(sample(code = "a", type = null, alias = "one"))
        sampleRepo.insert(sample(code = "a", type = PartialIndexType.CITY, alias = "one"))
        sampleRepo.insert(sample(code = "b", type = null, alias = "two"))

        assertThatThrownBy { sampleRepo.insert(sample(code = "a", type = null, alias = "three")) }
            .isInstanceOf(DuplicateKeyException::class.java)
            .hasMessageContaining("nulls_equal_sample_code_type_key")

    }


    @Test
    fun `the database rejects two rows with a null in the same lowercased field`() {

        sampleRepo.insert(sample(code = "a", type = PartialIndexType.CITY, alias = null))
        sampleRepo.insert(sample(code = "b", type = PartialIndexType.CITY, alias = "One"))

        assertThatThrownBy { sampleRepo.insert(sample(code = "c", type = PartialIndexType.CITY, alias = null)) }
            .isInstanceOf(DuplicateKeyException::class.java)
            .hasMessageContaining("nulls_equal_sample_type_alias_key")

    }


    @Test
    fun `the Entity validator reports two rows with a null in the same field`() {

        create("sample", "code" to "a", "type" to null, "alias" to "one").hasStatus(HttpStatus.CREATED)
        create("sample", "code" to "a", "type" to "CITY", "alias" to null).hasStatus(HttpStatus.CREATED)

        create("sample", "code" to "a", "type" to null, "alias" to "two").hasUniqueViolationOn("code", "type")
        create("sample", "code" to "b", "type" to "CITY", "alias" to null).hasUniqueViolationOn("type", "alias")

    }


    @Test
    fun `the exists checks match a null only with a null`() {

        sampleRepo.insert(sample(code = "a", type = null, alias = null))
        sampleRepo.insert(sample(code = "b", type = PartialIndexType.CITY, alias = "One"))

        assertExists("sample/exists_by_code_and_type", true, "code" to "a", "type" to null)
        assertExists("sample/exists_by_code_and_type", false, "code" to "a", "type" to "CITY")
        assertExists("sample/exists_by_code_and_type", false, "code" to "b", "type" to null)
        assertExists("sample/exists_by_type_and_alias_ignore_case", true, "type" to null, "alias" to null)
        assertExists("sample/exists_by_type_and_alias_ignore_case", false, "type" to "CITY", "alias" to null)
        assertExists("sample/exists_by_type_and_alias_ignore_case", true, "type" to "CITY", "alias" to "ONE")

    }


    @Test
    fun `the finders match a null only with a null`() {

        val withNulls = sample(code = "a", type = null, alias = null)
        val withValues = sample(code = "a", type = PartialIndexType.CITY, alias = "One")
        sampleRepo.insert(withNulls)
        sampleRepo.insert(withValues)

        assertThat(sampleRepo.findOneByCodeAndType("a", null).id).isEqualTo(withNulls.id)
        assertThat(sampleRepo.findOneByCodeAndType("a", PartialIndexType.CITY).id).isEqualTo(withValues.id)
        assertThat(sampleRepo.findOneOrNullByCodeAndType("a", PartialIndexType.REGION)).isNull()
        assertThat(sampleRepo.findOneByTypeAndAliasIgnoreCase(null, null).id).isEqualTo(withNulls.id)
        assertThat(sampleRepo.findOneByTypeAndAliasIgnoreCase(PartialIndexType.CITY, "ONE").id).isEqualTo(withValues.id)
        assertThat(sampleRepo.findOneOrNullByTypeAndAliasIgnoreCase(PartialIndexType.CITY, null)).isNull()

    }


    @Test
    fun `a second upsert with a null updates the row`() {

        val first = sampleRepo.upsertByCodeAndType(sample(code = "a", type = null, alias = "one", label = "first"))
        val second = sampleRepo.upsertByCodeAndType(sample(code = "a", type = null, alias = "one", label = "second"))

        assertThat(second.id).isEqualTo(first.id)
        assertThat(second.label).isEqualTo("second")

        val third = sampleRepo.upsertByTypeAndAliasIgnoreCase(sample(code = "b", type = PartialIndexType.CITY, alias = null, label = "third"))
        val fourth = sampleRepo.upsertByTypeAndAliasIgnoreCase(sample(code = "c", type = PartialIndexType.CITY, alias = null, label = "fourth"))

        assertThat(fourth.id).isEqualTo(third.id)
        assertThat(fourth.label).isEqualTo("fourth")
        assertThat(sampleRepo.findAllAsSequence().toList()).hasSize(2)

    }


    @Test
    fun `delete with a null removes only the row that has null`() {

        val withValue = sample(code = "a", type = PartialIndexType.CITY, alias = "one")
        sampleRepo.insert(withValue)

        assertThat(sampleRepo.deleteByCodeAndType("a", null)).isFalse()
        assertThat(sampleRepo.deleteByTypeAndAliasIgnoreCase(PartialIndexType.CITY, null)).isFalse()

        sampleRepo.insert(sample(code = "a", type = null, alias = null))

        assertThat(sampleRepo.deleteByCodeAndType("a", null)).isTrue()
        assertThat(sampleRepo.findAllAsSequence().map { it.id }.toList()).containsExactly(withValue.id)

    }


    @Test
    fun `only one row may lack the value of a single-field index`() {

        create("single", "key" to "a").hasStatus(HttpStatus.CREATED)
        assertExists("single/exists_by_key", false, "key" to null)
        create("single", "key" to null).hasStatus(HttpStatus.CREATED)

        assertExists("single/exists_by_key", true, "key" to null)
        create("single", "key" to null)
            .hasStatus(422)
            .bodyJson()
            .isLenientlyEqualTo("""{ "violations": [ { "code": "UNIQUE", "field": "key" } ] }""")
        assertThatThrownBy { singleRepo.insert(NullsEqualSingleEntity.newInstance(key = null)) }
            .isInstanceOf(DuplicateKeyException::class.java)

        assertThat(singleRepo.findOneByKey(null).key).isNull()
        assertThat(singleRepo.deleteByKey(null)).isTrue()
        assertThat(singleRepo.findAllAsSequence().map { it.key }.toList()).containsExactly("a")

    }


    @Test
    fun `upsert of an unmodifiable entity returns the existing row that has null`() {

        val first = NullsEqualFixedOneEntity.newInstance(code = "a", note = null)

        assertThat(fixedOneRepo.upsertByCodeAndNote(first)).isEqualTo(first.id)
        assertThat(fixedOneRepo.upsertByCodeAndNote(NullsEqualFixedOneEntity.newInstance(code = "a", note = null))).isEqualTo(first.id)
        assertThat(fixedOneRepo.findAllAsSequence().toList()).hasSize(1)

    }


    @Test
    fun `an index limited to its own subtype treats nulls as equal in that subtype only`() {

        fixedTwoRepo.insert(NullsEqualFixedTwoEntity.newInstance(code = "a", note = null))
        fixedTwoRepo.insert(NullsEqualFixedTwoEntity.newInstance(code = "a", note = null))

        assertThat(fixedOneRepo.findOneOrNullByCodeAndNote("a", null)).isNull()
        assertThat(fixedOneRepo.deleteByCodeAndNote("a", null)).isFalse()

        val one = NullsEqualFixedOneEntity.newInstance(code = "a", note = null)
        fixedOneRepo.insert(one)
        fixedOneRepo.insert(NullsEqualFixedOneEntity.newInstance(code = "a", note = "b"))

        assertThatThrownBy { fixedOneRepo.insert(NullsEqualFixedOneEntity.newInstance(code = "a", note = null)) }
            .isInstanceOf(DuplicateKeyException::class.java)
        assertThat(fixedOneRepo.findOneByCodeAndNote("a", null).id).isEqualTo(one.id)
        assertThat(fixedOneRepo.deleteByCodeAndNote("a", null)).isTrue()
        assertThat(fixedTwoRepo.findAllAsSequence().toList()).hasSize(2)

    }


    private fun sample(code: String, type: PartialIndexType?, alias: String?, label: String? = null) =
        NullsEqualSampleEntity.newInstance(alias = alias, code = code, label = label, type = type)


    private fun create(entity: String, vararg fields: Pair<String, Any?>) =
        assertThat_POST("/api/nulls-equal-$entity/create", asJson(mapOf(*fields)))


    private fun MvcTestResultAssert.hasUniqueViolationOn(vararg fields: String) {

        hasStatus(422)
            .bodyJson()
            .extractingPath("$.violations[*]['code','parameters']").asList()
            .containsExactly(mapOf("code" to "UNIQUE", "parameters" to mapOf("fields" to fields.toList())))

    }


    private fun assertExists(path: String, expected: Boolean, vararg fields: Pair<String, Any?>) {

        assertThat_POST("/api/nulls_equal_$path", asJson(mapOf(*fields)))
            .hasStatus(HttpStatus.OK)
            .bodyJson()
            .isLenientlyEqualTo("""{ "invalid": $expected }""")

    }


}
