package org.maiaframework.showcase.hierarchy

import org.maiaframework.domain.UUIDFactory
import java.util.UUID
import org.maiaframework.testing.domain.Anys
import org.maiaframework.testing.domain.Anys.anyAlphaNumeric
import org.maiaframework.testing.domain.Anys.anyInstant
import java.time.Instant


data class ParentOneEntityTestBuilder(
    val createdById: UUID = Anys.defaultCreatedById,
    val createdTimestamp: Instant = anyInstant(),
    val id: UUID = UUIDFactory.newId(),
    val lastModifiedById: UUID = createdById,
    val lastModifiedTimestamp: Instant = anyInstant(),
    val someString: String = anyAlphaNumeric(),
    val someUniqueString: String = anyAlphaNumeric(),
) {


    fun build(): ParentOneEntity {

        return ParentOneEntity(
            this.createdById,
            this.createdTimestamp,
            this.id,
            this.lastModifiedById,
            this.lastModifiedTimestamp,
            this.someString,
            this.someUniqueString
        )

    }


}
