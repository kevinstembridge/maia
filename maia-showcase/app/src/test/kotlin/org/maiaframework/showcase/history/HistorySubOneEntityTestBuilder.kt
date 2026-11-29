package org.maiaframework.showcase.history

import org.maiaframework.domain.UUIDFactory
import java.util.UUID
import org.maiaframework.testing.domain.Anys
import org.maiaframework.testing.domain.Anys.anyAlphaNumeric
import org.maiaframework.testing.domain.Anys.anyInstant
import java.time.Instant


data class HistorySubOneEntityTestBuilder(
    val createdById: UUID = Anys.defaultCreatedById,
    val createdTimestamp: Instant = anyInstant(),
    val id: UUID = UUIDFactory.newId(),
    val lastModifiedById: UUID = createdById,
    val lastModifiedTimestamp: Instant = anyInstant(),
    val someString: String = anyAlphaNumeric(5),
    val version: Long = 1L
) {


    fun build(): HistorySubOneEntity {

        return HistorySubOneEntity(
            this.createdById,
            this.createdTimestamp,
            this.id,
            this.lastModifiedById,
            this.lastModifiedTimestamp,
            this.someString,
            this.version
        )

    }


}
