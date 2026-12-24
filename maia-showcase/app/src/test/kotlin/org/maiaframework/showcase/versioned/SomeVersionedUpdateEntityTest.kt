package org.maiaframework.showcase.versioned

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.maiaframework.common.entityvalidation.EntityValidationException
import org.maiaframework.jdbc.OptimisticLockingException
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.web.ErrorResponseException
import java.time.Instant
import java.util.UUID
import kotlin.random.Random

/**
 * Seam: the generated CRUD service's `update(entity)` for a versioned Entity that opts in to the Entity validator,
 * called with a hand-built Entity.
 */
class SomeVersionedUpdateEntityTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var crudService: SomeVersionedCrudService


    @Test
    fun `valid update changes the modifiable fields and leaves the create-only fields unchanged`() {

        val someInt = uniqueSomeInt()
        val id = UUID.randomUUID()
        createRow(id, someInt, "original")

        crudService.update(entity(id, someInt + 1, "changed", createdTimestamp = Instant.parse("2020-01-01T00:00:00Z"), version = 1L))

        val stored = crudService.fetchForEdit(id)
        assertThat(stored.someInt).isEqualTo(someInt + 1)
        assertThat(stored.someString).isEqualTo("changed")
        assertThat(stored.createdTimestamp).isEqualTo(Instant.parse("2024-03-01T10:00:00Z"))
        assertThat(stored.version).isEqualTo(2L)

    }


    @Test
    fun `invalid update throws EntityValidationException and persists nothing`() {

        val someInt = uniqueSomeInt()
        val id = UUID.randomUUID()
        createRow(id, someInt, "original")

        assertThatThrownBy { crudService.update(entity(id, someInt + 1, "x".repeat(101), version = 1L)) }
            .isInstanceOf(EntityValidationException::class.java)

        val stored = crudService.fetchForEdit(id)
        assertThat(stored.someInt).isEqualTo(someInt)
        assertThat(stored.someString).isEqualTo("original")
        assertThat(stored.version).isEqualTo(1L)

    }


    @Test
    fun `update of a missing id throws the record not found problem`() {

        assertThatThrownBy { crudService.update(entity(UUID.randomUUID(), uniqueSomeInt(), "x", version = 1L)) }
            .isInstanceOfSatisfying(ErrorResponseException::class.java) { problem ->
                assertThat(problem.statusCode.value()).isEqualTo(404)
                assertThat(problem.body.detail).isEqualTo("No SomeVersioned record exists with the given identity")
            }

    }


    @Test
    fun `update with a stale version fails optimistic locking and persists nothing`() {

        val someInt = uniqueSomeInt()
        val id = UUID.randomUUID()
        createRow(id, someInt, "original")
        crudService.update(entity(id, someInt, "first", version = 1L))

        assertThatThrownBy { crudService.update(entity(id, someInt, "stale", version = 1L)) }
            .isInstanceOf(OptimisticLockingException::class.java)

        val stored = crudService.fetchForEdit(id)
        assertThat(stored.someString).isEqualTo("first")
        assertThat(stored.version).isEqualTo(2L)

    }


    private fun createRow(id: UUID, someInt: Int, someString: String) {

        crudService.create(entity(id, someInt, someString, createdTimestamp = Instant.parse("2024-03-01T10:00:00Z"), version = 1L))

    }


    private fun entity(
        id: UUID,
        someInt: Int,
        someString: String,
        createdTimestamp: Instant = Instant.parse("2020-01-01T00:00:00Z"),
        version: Long
    ) = SomeVersionedEntity(
        createdTimestamp = createdTimestamp,
        id = id,
        someInt = someInt,
        someString = someString,
        version = version
    )


    /** someInt is unique and the table is not truncated between tests, so each row draws a random value. */
    private fun uniqueSomeInt(): Int = Random.nextInt(1, 1_000_000_000)


}
