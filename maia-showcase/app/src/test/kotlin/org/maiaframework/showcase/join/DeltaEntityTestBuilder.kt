package org.maiaframework.showcase.join

import org.maiaframework.domain.UUIDFactory
import java.util.UUID
import org.maiaframework.testing.domain.Anys.anyInstant
import org.maiaframework.testing.domain.Anys.anyString
import java.time.Instant


data class DeltaEntityTestBuilder(
    val alphaId: UUID? = null,
    val charlieId: UUID = UUIDFactory.newId(),
    val createdTimestamp: Instant = anyInstant(),
    val id: UUID = UUIDFactory.newId(),
    val someString: String = anyString()
) {


    fun build(): DeltaEntity {

        return DeltaEntity(
            this.alphaId,
            this.charlieId,
            this.createdTimestamp,
            this.id,
            this.someString
        )

    }


}
