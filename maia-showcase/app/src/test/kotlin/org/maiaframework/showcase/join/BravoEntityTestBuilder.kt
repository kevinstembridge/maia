package org.maiaframework.showcase.join

import org.maiaframework.domain.UUIDFactory
import java.util.UUID
import org.maiaframework.testing.domain.Anys.anyInstant
import org.maiaframework.testing.domain.Anys.anyInt
import org.maiaframework.testing.domain.Anys.anyString
import java.time.Instant


data class BravoEntityTestBuilder(
    val alphaId: UUID = UUIDFactory.newId(),
    val createdTimestamp: Instant = anyInstant(),
    val id: UUID = UUIDFactory.newId(),
    val someInt: Int = anyInt(),
    val someString: String = anyString()
) {


    fun build(): BravoEntity {

        return BravoEntity(
            this.alphaId,
            this.createdTimestamp,
            this.id,
            this.someInt,
            this.someString
        )

    }


}
