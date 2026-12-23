package org.maiaframework.showcase.upsert_hierarchy

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.maiaframework.testing.domain.Anys.anyString
import org.springframework.beans.factory.annotation.Autowired


class UpsertHierarchyDaoTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var modifiableBaseDao: UpsertModifiableBaseDao


    @Autowired
    private lateinit var fixedBaseDao: UpsertFixedBaseDao


    @Autowired
    private lateinit var modifiableSubDao: UpsertModifiableSubDao


    @Autowired
    private lateinit var fixedSubDao: UpsertFixedSubDao


    @Autowired
    private lateinit var modifiableLeafDao: UpsertModifiableLeafDao


    @BeforeEach
    fun beforeEach() {

        this.modifiableBaseDao.deleteAll()
        this.fixedBaseDao.deleteAll()

    }


    @Test
    fun `the DAOs of an abstract root with subclasses offer no upsert`() {

        val rootDaos = listOf(UpsertModifiableBaseDao::class.java, UpsertFixedBaseDao::class.java)

        assertThat(rootDaos.flatMap { it.methods.toList() }.map { it.name }).noneMatch { it.startsWith("upsert") }

    }


    @Test
    fun `a subclass upsert stores the subclass and updates it on a clash`() {

        val code = anyString()
        val first = UpsertModifiableSubEntity.newInstance(code, "first label", "first note")

        this.modifiableSubDao.upsertByCode(first)
        val actual = this.modifiableSubDao.upsertByCode(UpsertModifiableSubEntity.newInstance(code, "second label", "second note"))

        assertThat(actual.id).isEqualTo(first.id)
        assertThat(actual.label).isEqualTo("second label")
        assertThat(this.modifiableBaseDao.findByPrimaryKey(first.id)).isInstanceOf(UpsertModifiableSubEntity::class.java)

    }


    @Test
    fun `an unmodifiable subclass upsert stores the subclass and keeps it on a clash`() {

        val code = anyString()
        val first = UpsertFixedSubEntity.newInstance(code, "first note")

        this.fixedSubDao.upsertByCode(first)
        val id = this.fixedSubDao.upsertByCode(UpsertFixedSubEntity.newInstance(code, "second note"))

        assertThat(id).isEqualTo(first.id)
        assertThat(this.fixedBaseDao.findByPrimaryKey(id)).isInstanceOf(UpsertFixedSubEntity::class.java)

    }


    @Test
    fun `a parent upsert rejects a subclass instance and writes nothing`() {

        val leaf = UpsertModifiableLeafEntity.newInstance(code = anyString(), label = "label", note = "note", extra = "extra")

        assertThatThrownBy { this.modifiableSubDao.upsertByCode(leaf) }.isInstanceOf(IllegalArgumentException::class.java)
        assertThat(this.modifiableBaseDao.findByPrimaryKeyOrNull(leaf.id)).isNull()

    }


    @Test
    fun `an unmodifiable parent upsert rejects a subclass instance and writes nothing`() {

        val leaf = UpsertFixedLeafEntity.newInstance(code = anyString(), note = "note", extra = "extra")

        assertThatThrownBy { this.fixedSubDao.upsertByCode(leaf) }.isInstanceOf(IllegalArgumentException::class.java)
        assertThat(this.fixedBaseDao.findByPrimaryKeyOrNull(leaf.id)).isNull()

    }


    @Test
    fun `the DAO of the subclass upserts it`() {

        val code = anyString()
        val first = UpsertModifiableLeafEntity.newInstance(code = code, label = "first label", note = "note", extra = "extra")

        this.modifiableLeafDao.upsertByCode(first)
        val actual = this.modifiableLeafDao.upsertByCode(UpsertModifiableLeafEntity.newInstance(code = code, label = "second label", note = "note", extra = "extra"))

        assertThat(actual.id).isEqualTo(first.id)
        assertThat(actual.label).isEqualTo("second label")
        assertThat((this.modifiableBaseDao.findByPrimaryKey(first.id) as UpsertModifiableLeafEntity).extra).isEqualTo("extra")

    }


}
