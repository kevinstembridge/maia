package org.maiaframework.showcase.abstract_subtype

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.springframework.beans.factory.annotation.Autowired


/**
 * Seam: the generated DAOs against real Postgres. AbstractSubtypeMiddle has no type discriminator of its own. The lookups on
 * its unique Database Index cover the rows of its subtypes, and leave those of its sibling alone.
 */
class AbstractSubtypeLookupsDaoTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var middleDao: AbstractSubtypeMiddleDao


    @Autowired
    private lateinit var leafOneDao: AbstractSubtypeLeafOneDao


    @Autowired
    private lateinit var leafTwoDao: AbstractSubtypeLeafTwoDao


    @Autowired
    private lateinit var siblingDao: AbstractSubtypeSiblingDao


    @BeforeEach
    fun setUp() {

        truncateTable(AbstractSubtypeRootEntityMeta.SCHEMA_AND_TABLE_NAME)
        siblingDao.insert(AbstractSubtypeSiblingEntity.newInstance(code = "shared"))

    }


    @Test
    fun `a value that only a sibling has is not found`() {

        assertThat(middleDao.existsByCode("shared")).isFalse()
        assertThat(middleDao.findOneOrNullByCode("shared")).isNull()
        assertThat(middleDao.deleteByCode("shared")).isFalse()
        assertThat(siblingDao.count()).isEqualTo(1)

    }


    @Test
    fun `a row of either subtype is found, as its own type`() {

        val leafOne = AbstractSubtypeLeafOneEntity.newInstance(code = "one")
        val leafTwo = AbstractSubtypeLeafTwoEntity.newInstance(code = "shared")
        leafOneDao.insert(leafOne)
        leafTwoDao.insert(leafTwo)

        assertThat(middleDao.existsByCode("one")).isTrue()
        assertThat(middleDao.existsByCode("shared")).isTrue()
        assertThat(middleDao.findOneByCode("one")).isExactlyInstanceOf(AbstractSubtypeLeafOneEntity::class.java)
        assertThat(middleDao.findOneByCode("shared").id).isEqualTo(leafTwo.id)

    }


    @Test
    fun `a delete leaves a sibling with the same value alone`() {

        leafTwoDao.insert(AbstractSubtypeLeafTwoEntity.newInstance(code = "shared"))

        assertThat(middleDao.deleteByCode("shared")).isTrue()

        assertThat(leafTwoDao.count()).isZero()
        assertThat(siblingDao.count()).isEqualTo(1)

    }


}
