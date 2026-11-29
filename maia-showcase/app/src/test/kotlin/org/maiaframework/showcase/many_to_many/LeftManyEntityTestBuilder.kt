package org.maiaframework.showcase.many_to_many

import org.maiaframework.domain.UUIDFactory
import java.util.UUID
import org.maiaframework.testing.domain.Anys.anyInstant
import org.maiaframework.testing.domain.Anys.anyInt
import org.maiaframework.testing.domain.Anys.anyString
import java.time.Instant


data class LeftManyEntityTestBuilder(
    val createdTimestamp: Instant = anyInstant(),
    val id: UUID = UUIDFactory.newId(),
    val lastModifiedTimestamp: Instant = anyInstant(),
    val someInt: Int = anyInt(),
    val someString: String = anyString(),
    val version: Long = 1L
) {


    fun build(): LeftManyEntity {

        return LeftManyEntity(
            this.createdTimestamp,
            this.id,
            this.lastModifiedTimestamp,
            this.someInt,
            this.someString,
            this.version
        )

    }


}
