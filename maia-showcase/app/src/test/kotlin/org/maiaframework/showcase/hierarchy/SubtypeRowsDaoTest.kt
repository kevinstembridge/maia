package org.maiaframework.showcase.hierarchy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.jdbc.SqlParams
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.maiaframework.testing.domain.Anys
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import java.util.UUID


/**
 * Seam: the generated DAOs against real Postgres. A subtype's DAO covers the rows of that subtype and its descendants,
 * and leaves those of its siblings alone. ParentOne is a concrete parent, ChildOne its descendant and ParentTwo its
 * sibling. All are stored in the table of the abstract Grandparent.
 */
class SubtypeRowsDaoTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var grandparentDao: GrandparentDao


    @Autowired
    private lateinit var parentOneDao: ParentOneDao


    @Autowired
    private lateinit var parentTwoDao: ParentTwoDao


    @Autowired
    private lateinit var childOneDao: ChildOneDao


    private val parentOne = ParentOneEntityTestBuilder(someString = "one", someUniqueString = "shared").build()


    private val childOne = ChildOneEntityTestBuilder(someString = "child", someUniqueString = "shared").build()


    private val parentTwo = ParentTwoEntityTestBuilder(someUniqueString = "shared").build()


    private val filters = ParentOneEntityFilters()


    private val anyCreator = filters.createdBy eq Anys.defaultCreatedById


    @BeforeEach
    fun setUp() {

        grandparentDao.deleteAll()
        parentOneDao.insert(parentOne)
        childOneDao.insert(childOne)
        parentTwoDao.insert(parentTwo)

    }


    @Test
    fun `lists and counts hold a concrete parent's own rows and its descendants', each as its own type`() {

        val all = parentOneDao.findAllAsSequence().toList()

        assertThat(all.map { it.id }).containsExactlyInAnyOrder(parentOne.id, childOne.id)
        assertThat(all.single { it.id == parentOne.id }).isExactlyInstanceOf(ParentOneEntity::class.java)
        assertThat(all.single { it.id == childOne.id }).isExactlyInstanceOf(ChildOneEntity::class.java)
        assertThat((all.single { it.id == childOne.id } as ChildOneEntity).someInt).isEqualTo(childOne.someInt)
        assertThat(parentOneDao.findAllPrimaryKeysAsSequence().toList()).containsExactlyInAnyOrder(parentOne.id, childOne.id)
        assertThat(parentOneDao.count()).isEqualTo(2)

        assertThat(childOneDao.findAllAsSequence().map { it.id }.toList()).containsExactly(childOne.id)
        assertThat(childOneDao.count()).isEqualTo(1)
        assertThat(parentTwoDao.findAllAsSequence().map { it.id }.toList()).containsExactly(parentTwo.id)

    }


    @Test
    fun `the root of the hierarchy covers every row, each as its own type`() {

        assertThat(grandparentDao.findAllAsSequence().associate { it.id to it::class }.toMap()).isEqualTo(
            mapOf(
                parentOne.id to ParentOneEntity::class,
                childOne.id to ChildOneEntity::class,
                parentTwo.id to ParentTwoEntity::class
            )
        )
        assertThat(grandparentDao.count()).isEqualTo(3)
        assertThat(grandparentDao.existsByPrimaryKey(parentTwo.id)).isTrue()

    }


    @Test
    fun `every use of a filter leaves out siblings, also when the filter is a disjunction`() {

        val eitherWay = filters.or(anyCreator, filters.id eq parentTwo.id)
        val expected = arrayOf(parentOne.id, childOne.id)

        listOf(anyCreator, eitherWay).forEach { filter ->
            assertThat(parentOneDao.findAllBy(filter).map { it.id }).containsExactlyInAnyOrder(*expected)
            assertThat(parentOneDao.findPrimaryKeysAsSequence(filter).toList()).containsExactlyInAnyOrder(*expected)
            assertThat(parentOneDao.count(filter)).isEqualTo(2)
            assertThat(parentOneDao.findAllBy(filter, PageRequest.of(0, 10, Sort.by("id"))).map { it.id })
                .containsExactlyInAnyOrder(*expected)
        }

    }


    @Test
    fun `a sibling's primary key finds nothing, and a descendant's finds the descendant`() {

        assertThat(parentOneDao.findByPrimaryKeyOrNull(parentTwo.id)).isNull()
        assertThat(parentOneDao.existsByPrimaryKey(parentTwo.id)).isFalse()
        assertThat(parentOneDao.findAllByPrimaryKeys(listOf(parentOne.id, childOne.id, parentTwo.id)).map { it.id })
            .containsExactlyInAnyOrder(parentOne.id, childOne.id)

        assertThat(parentOneDao.findByPrimaryKeyOrNull(childOne.id)).isExactlyInstanceOf(ChildOneEntity::class.java)
        assertThat(parentOneDao.existsByPrimaryKey(childOne.id)).isTrue()

        assertThat(childOneDao.findByPrimaryKeyOrNull(parentOne.id)).isNull()
        assertThat(childOneDao.existsByPrimaryKey(parentOne.id)).isFalse()

    }


    @Test
    fun `an exists check for a foreign key leaves out siblings`() {

        childOneDao.deleteByPrimaryKey(childOne.id)
        assertThat(childOneDao.existsByCreatedBy(Anys.defaultCreatedById)).isFalse()
        assertThat(parentTwoDao.existsByCreatedBy(Anys.defaultCreatedById)).isTrue()

    }


    @Test
    fun `an update aimed at a sibling changes nothing, and one aimed at a descendant works`() {

        fun updaterFor(id: UUID) = ParentOneEntityUpdater.forPrimaryKey(id) { someString("changed") }

        assertThat(parentOneDao.setFields(updaterFor(parentTwo.id))).isZero()
        parentOneDao.bulkSetFields(listOf(updaterFor(parentTwo.id)))
        assertThat(storedSomeStringOf(parentTwo.id)).isNull()

        assertThat(parentOneDao.setFields(updaterFor(childOne.id))).isEqualTo(1)
        assertThat(childOneDao.findByPrimaryKey(childOne.id).someString).isEqualTo("changed")

    }


    @Test
    fun `a delete aimed at a sibling changes nothing, and one aimed at a descendant works`() {

        assertThat(parentOneDao.deleteByPrimaryKey(parentTwo.id)).isFalse()
        assertThat(parentOneDao.removeByPrimaryKey(parentTwo.id)).isNull()
        assertThat(parentTwoDao.existsByPrimaryKey(parentTwo.id)).isTrue()

        assertThat(parentOneDao.deleteByPrimaryKey(childOne.id)).isTrue()
        assertThat(childOneDao.existsByPrimaryKey(childOne.id)).isFalse()

    }


    @Test
    fun `delete all leaves siblings`() {

        parentOneDao.deleteAll()

        assertThat(grandparentDao.findAllAsSequence().map { it.id }.toList()).containsExactly(parentTwo.id)

    }


    @Test
    fun `a unique Database Index lookup matches its exact type, as the Database Index allows each type the value`() {

        assertThat(parentOneDao.findOneBySomeUniqueString("shared").id).isEqualTo(parentOne.id)
        assertThat(childOneDao.findOneBySomeUniqueString("shared").id).isEqualTo(childOne.id)

        assertThat(parentOneDao.deleteBySomeUniqueString("shared")).isTrue()

        assertThat(grandparentDao.findAllAsSequence().map { it.id }.toList())
            .containsExactlyInAnyOrder(childOne.id, parentTwo.id)

        assertThat(parentOneDao.existsBySomeUniqueString("shared")).isFalse()
        assertThat(parentOneDao.findOneOrNullBySomeUniqueString("shared")).isNull()
        assertThat(parentOneDao.existsBySomeUniqueStringExcludingPrimaryKey("shared", parentOne.id)).isFalse()

        // The Database Index agrees with the lookups: the value is free for this type.
        parentOneDao.insert(parentOne)
        assertThat(parentOneDao.existsBySomeUniqueString("shared")).isTrue()
        assertThat(parentOneDao.existsBySomeUniqueStringExcludingPrimaryKey("shared", UUID.randomUUID())).isTrue()

    }


    /** The column that a wrong update would have written. ParentTwo has no such field. */
    private fun storedSomeStringOf(id: UUID): String? =
        jdbcOps.queryForList(
            "select some_string from maia.grandparent where id = :id",
            SqlParams().apply { addValue("id", id) },
            { rsa -> rsa.readStringOrNull("some_string") }
        ).single()


}
