package org.maiaframework.showcase.many_to_many

import org.maiaframework.domain.UUIDFactory
import java.util.UUID
import org.maiaframework.testing.domain.Anys.anyInstant
import java.time.Instant


data class LeftToRightComplexEntityTestBuilder(
    val createdTimestamp: Instant = anyInstant(),
    val effectiveFrom: Instant = anyInstant(),
    val effectiveTo: Instant? = null,
    val id: UUID = UUIDFactory.newId(),
    val lastModifiedTimestamp: Instant = anyInstant(),
    val leftId: UUID,
    val rightId: UUID,
    val someInt: Int = 0
) {


    fun build(): LeftToRightComplexEntity {

        return LeftToRightComplexEntity(
            this.createdTimestamp,
            this.effectiveFrom,
            this.effectiveTo,
            this.id,
            this.lastModifiedTimestamp,
            this.leftId,
            this.rightId,
            this.someInt
        )

    }


}
