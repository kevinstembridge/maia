package org.maiaframework.showcase.hierarchy

import org.maiaframework.domain.UUIDFactory
import java.util.UUID
import org.maiaframework.testing.domain.Anys
import org.maiaframework.testing.domain.Anys.anyAlphaNumeric
import org.maiaframework.testing.domain.Anys.anyInstant
import org.maiaframework.testing.domain.Anys.anyInt
import java.time.Instant


data class ParentTwoEntityTestBuilder(
    val createdById: UUID = Anys.defaultCreatedById,
    val createdTimestamp: Instant = anyInstant(),
    val id: UUID = UUIDFactory.newId(),
    val lastModifiedById: UUID = createdById,
    val lastModifiedTimestamp: Instant = anyInstant(),
    val someInt: Int = anyInt(),
    val someUniqueString: String = anyAlphaNumeric(),
) {


    fun build(): ParentTwoEntity {

        return ParentTwoEntity(
            this.createdById,
            this.createdTimestamp,
            this.id,
            this.lastModifiedById,
            this.lastModifiedTimestamp,
            this.someInt,
            this.someUniqueString
        )

    }


}
