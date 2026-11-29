package org.maiaframework.showcase.unmodifiable

import org.maiaframework.domain.UUIDFactory
import java.util.UUID
import org.maiaframework.testing.domain.Anys.anyInt
import java.time.Instant


data class UnmodifiableEntityTestBuilder(
    val createdTimestamp: Instant = Instant.now(),
    val id: UUID = UUIDFactory.newId(),
    val someUniqueInt: Int = anyInt()
) {


    fun build(): UnmodifiableEntity {

        return UnmodifiableEntity(
            this.createdTimestamp,
            this.id,
            this.someUniqueInt
        )

    }


}
