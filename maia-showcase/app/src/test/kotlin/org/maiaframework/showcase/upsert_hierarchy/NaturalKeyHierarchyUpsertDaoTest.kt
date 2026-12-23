package org.maiaframework.showcase.upsert_hierarchy

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.maiaframework.showcase.contact.EmailAddressDao
import org.maiaframework.showcase.contact.EmailAddressEntity
import org.maiaframework.domain.contact.EmailAddress
import org.maiaframework.testing.domain.Anys
import org.maiaframework.testing.domain.Anys.anyString
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DuplicateKeyException


class NaturalKeyHierarchyUpsertDaoTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var modifiableBaseDao: NaturalKeyModifiableBaseDao


    @Autowired
    private lateinit var modifiableOneDao: NaturalKeyModifiableOneDao


    @Autowired
    private lateinit var modifiableTwoDao: NaturalKeyModifiableTwoDao


    @Autowired
    private lateinit var fixedBaseDao: NaturalKeyFixedBaseDao


    @Autowired
    private lateinit var fixedOneDao: NaturalKeyFixedOneDao


    @Autowired
    private lateinit var fixedTwoDao: NaturalKeyFixedTwoDao


    @Autowired
    private lateinit var emailAddressDao: EmailAddressDao


    @BeforeEach
    fun beforeEach() {

        this.modifiableBaseDao.deleteAll()
        this.fixedBaseDao.deleteAll()

    }


    @Test
    fun `a subclass upsert by primary key inserts then updates`() {

        val code = anyString()

        this.modifiableOneDao.upsertByCode(NaturalKeyModifiableOneEntity.newInstance(code = code, label = "first"))
        val actual = this.modifiableOneDao.upsertByCode(NaturalKeyModifiableOneEntity.newInstance(code = code, label = "second"))

        assertThat(actual.label).isEqualTo("second")
        assertThat(this.modifiableBaseDao.findByPrimaryKey(code)).isInstanceOf(NaturalKeyModifiableOneEntity::class.java)

    }


    @Test
    fun `an unmodifiable subclass upsert by primary key inserts then keeps`() {

        val code = anyString()

        this.fixedOneDao.upsertByCode(NaturalKeyFixedOneEntity.newInstance(code))
        val actual = this.fixedOneDao.upsertByCode(NaturalKeyFixedOneEntity.newInstance(code))

        assertThat(actual).isEqualTo(code)
        assertThat(this.fixedBaseDao.findByPrimaryKey(code)).isInstanceOf(NaturalKeyFixedOneEntity::class.java)

    }


    @Test
    fun `a key held by a sibling subclass is a duplicate key and its row is not changed`() {

        val code = anyString()
        this.modifiableOneDao.upsertByCode(NaturalKeyModifiableOneEntity.newInstance(code = code, label = "first"))

        assertThatThrownBy { this.modifiableTwoDao.upsertByCode(NaturalKeyModifiableTwoEntity.newInstance(code = code, label = "second")) }
            .isInstanceOf(DuplicateKeyException::class.java)

        val stored = this.modifiableBaseDao.findByPrimaryKey(code) as NaturalKeyModifiableOneEntity
        assertThat(stored.label).isEqualTo("first")

    }


    @Test
    fun `an unmodifiable key held by a sibling subclass is a duplicate key`() {

        val code = anyString()
        this.fixedOneDao.upsertByCode(NaturalKeyFixedOneEntity.newInstance(code))

        assertThatThrownBy { this.fixedTwoDao.upsertByCode(NaturalKeyFixedTwoEntity.newInstance(code)) }
            .isInstanceOf(DuplicateKeyException::class.java)

    }


    /** Outside any hierarchy, and with the key not called `id`. */
    @Test
    fun `an unmodifiable Entity with a natural key upserts by it`() {

        val emailAddress = EmailAddress("${anyString()}@example.com")

        val first = this.emailAddressDao.upsertByEmailAddress(EmailAddressEntity.newInstance(createdBy = Anys.defaultCreatedById, emailAddress = emailAddress))
        val second = this.emailAddressDao.upsertByEmailAddress(EmailAddressEntity.newInstance(createdBy = Anys.defaultCreatedById, emailAddress = emailAddress))

        assertThat(first).isEqualTo(emailAddress)
        assertThat(second).isEqualTo(emailAddress)

    }


}
