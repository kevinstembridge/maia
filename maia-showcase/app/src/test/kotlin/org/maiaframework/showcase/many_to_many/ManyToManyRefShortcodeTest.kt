package org.maiaframework.showcase.many_to_many

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.springframework.beans.factory.annotation.Autowired


/** `RightMany` declares a shortcode, so a ref to it reached through a many-to-many must carry it. */
class ManyToManyRefShortcodeTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var leftDao: LeftManyDao


    @Autowired
    private lateinit var rightDao: RightManyDao


    @Autowired
    private lateinit var leftToRightSimpleDao: LeftToRightSimpleDao


    @Autowired
    private lateinit var leftToRightComplexDao: LeftToRightComplexDao


    @Autowired
    private lateinit var detailViewDtoRepo: LeftManyEntityDetailViewDtoRepo


    private lateinit var left: LeftManyEntity


    private lateinit var right: RightManyEntity


    private lateinit var expectedRef: RightManyRefDto


    @BeforeEach
    fun setUp() {

        left = LeftManyEntityTestBuilder().build()
        right = RightManyEntityTestBuilder().build()
        expectedRef = RightManyRefDto(id = right.id, displayName = right.someString, shortcode = right.someInt)

        leftToRightComplexDao.deleteAll()
        truncateTable(LeftToRightSimpleEntityMeta.SCHEMA_AND_TABLE_NAME)
        leftDao.deleteAll()
        rightDao.deleteAll()

        leftDao.insert(left)
        rightDao.insert(right)
        leftToRightSimpleDao.insert(LeftToRightSimpleEntity.newInstance(leftSimple = left.id, rightSimple = right.id))

    }


    @Test
    fun `a row mapper reads the refs of a many-to-many with their shortcodes`() {

        val dto = leftDao.fetchForEdit(left.id)

        assertThat(dto.rightSimpleEntities).containsExactly(expectedRef)

    }


    @Test
    fun `an Entity detail view reads the refs of a many-to-many with their shortcodes`() {

        val dto = detailViewDtoRepo.fetch(left.id)

        assertThat(dto.rightSimpleEntities).containsExactly(expectedRef)

    }


}
