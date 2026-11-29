package org.maiaframework.showcase.history

import org.maiaframework.domain.UUIDFactory
import java.util.UUID
import org.maiaframework.testing.domain.Anys
import org.maiaframework.testing.domain.Anys.anyInstant
import org.maiaframework.testing.domain.Anys.anyIntOfLength
import java.time.Instant


data class HistorySubTwoEntityTestBuilder(
    val createdById: UUID = Anys.defaultCreatedById,
    val createdTimestamp: Instant = anyInstant(),
    val id: UUID = UUIDFactory.newId(),
    val lastModifiedById: UUID = createdById,
    val lastModifiedTimestamp: Instant = anyInstant(),
    val someInt: Int = anyIntOfLength(5),
    val version: Long = 1L
) {


    fun build(): HistorySubTwoEntity {

        return HistorySubTwoEntity(
            this.createdById,
            this.createdTimestamp,
            this.id,
            this.lastModifiedById,
            this.lastModifiedTimestamp,
            this.someInt,
            this.version
        )

    }


}
