package org.maiaframework.showcase.effective_dated

import org.maiaframework.domain.UUIDFactory
import java.util.UUID
import org.maiaframework.testing.domain.Anys
import java.time.Instant
import java.time.Period
import java.time.temporal.ChronoUnit


data class EffectiveTimestampEntityTestBuilder(
    val createdTimestamp: Instant = Instant.now().truncatedTo(ChronoUnit.MILLIS),
    val effectiveFrom: Instant? = Anys.anyPastInstantWithin(Period.ofDays(5)),
    val effectiveTo: Instant? = Anys.anyFutureInstantWithin(Period.ofDays(5)),
    val id: UUID = UUIDFactory.newId(),
    val someString: String = Anys.anyUniqueString()
) {


    fun build(): EffectiveTimestampEntity {

        return EffectiveTimestampEntity(
            this.createdTimestamp,
            this.effectiveFrom,
            this.effectiveTo,
            this.id,
            this.someString
        )

    }


}
