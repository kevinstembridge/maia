package org.maiaframework.showcase.all_field_types

import org.maiaframework.domain.UUIDFactory
import java.util.UUID
import org.maiaframework.showcase.enums.SomeEnum
import org.maiaframework.showcase.simple.SimpleResponseDto
import org.maiaframework.showcase.types.SomeBooleanType
import org.maiaframework.showcase.types.SomeIntType
import org.maiaframework.showcase.types.SomeLongType
import org.maiaframework.showcase.types.SomeProvidedBooleanType
import org.maiaframework.showcase.types.SomeProvidedIntType
import org.maiaframework.showcase.types.SomeProvidedLongType
import org.maiaframework.showcase.types.SomeProvidedStringType
import org.maiaframework.showcase.types.SomeStringType
import org.maiaframework.testing.domain.Anys
import org.maiaframework.testing.domain.Anys.anyAlphaNumeric
import org.maiaframework.testing.domain.Anys.anyBoolean
import org.maiaframework.testing.domain.Anys.anyBooleanOrNull
import org.maiaframework.testing.domain.Anys.anyEnumOf
import org.maiaframework.testing.domain.Anys.anyInstant
import org.maiaframework.testing.domain.Anys.anyInstantOrNull
import org.maiaframework.testing.domain.Anys.anyInt
import org.maiaframework.testing.domain.Anys.anyIntOrNull
import org.maiaframework.testing.domain.Anys.anyLocalDate
import org.maiaframework.testing.domain.Anys.anyLong
import org.maiaframework.testing.domain.Anys.anyLongOrNull
import org.maiaframework.testing.domain.Anys.anyPeriod
import org.maiaframework.testing.domain.Anys.anyString
import org.maiaframework.testing.domain.Anys.anyStringOrNull
import org.maiaframework.testing.domain.Anys.anyUniqueString
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.Period


data class AllFieldTypesEntityTestBuilder(
    val createdById: UUID = Anys.defaultCreatedById,
    val createdByUsername: String = anyString(),
    val createdTimestamp: Instant = anyInstant(),
    val id: UUID = UUIDFactory.newId(),
    val lastModifiedById: UUID = createdById,
    val lastModifiedByUsername: String = createdByUsername,
    val lastModifiedTimestamp: Instant = anyInstant(),
    val someBigDecimal: BigDecimal = BigDecimal.valueOf(anyInt().toLong(), 4),
    val someBigDecimalModifiable: BigDecimal = BigDecimal.valueOf(anyInt().toLong(), 2),
    val someBigDecimalNullable: BigDecimal? = anyIntOrNull()?.let { BigDecimal.valueOf(it.toLong(), 4) },
    val someBoolean: Boolean = anyBoolean(),
    val someBooleanNullable: Boolean? = anyBooleanOrNull(),
    val someBooleanType: SomeBooleanType = SomeBooleanType(anyBoolean()),
    val someBooleanTypeNullable: SomeBooleanType? = anyBooleanOrNull()?.let { SomeBooleanType(it) },
    val someBooleanTypeProvided: SomeProvidedBooleanType = SomeProvidedBooleanType(anyBoolean()),
    val someBooleanTypeProvidedNullable: SomeProvidedBooleanType? = anyBooleanOrNull()?.let { SomeProvidedBooleanType(it) },
    val someDto: SimpleResponseDto = SimpleResponseDto(anyBoolean(), anyInt(), anyString()),
    val someDtoNullable: SimpleResponseDto? = anyBooleanOrNull()?.let { SimpleResponseDto(anyBoolean(), anyInt(), anyString()) },
    val someEnum: SomeEnum = anyEnumOf<SomeEnum>(),
    val someEnumNullable: SomeEnum? = anyBooleanOrNull()?.let { anyEnumOf<SomeEnum>() },
    val someInstant: Instant = anyInstant(),
    val someInstantModifiable: Instant = anyInstant(),
    val someInstantModifiableNullable: Instant? = anyInstantOrNull(),
    val someInstantNullable: Instant? = anyInstantOrNull(),
    val someInt: Int = anyInt(),
    val someIntModifiable: Int = anyInt(),
    val someIntNullable: Int? = anyIntOrNull(),
    val someIntType: SomeIntType = SomeIntType(anyInt()),
    val someIntTypeNullable: SomeIntType? = anyIntOrNull()?.let { SomeIntType(it) },
    val someIntTypeProvided: SomeProvidedIntType = SomeProvidedIntType(anyInt()),
    val someIntTypeProvidedNullable: SomeProvidedIntType? = anyIntOrNull()?.let { SomeProvidedIntType(it) },
    val someListOfEnums: List<SomeEnum> = listOf(SomeEnum.NOT_OK, SomeEnum.OK),
    val someListOfInstants: List<Instant> = listOf(anyInstant(), anyInstant().plusSeconds(5)),
    val someListOfLocalDates: List<LocalDate> = listOf(LocalDate.now(), LocalDate.now().plusDays(5)),
    val someListOfPeriods: List<Period> = listOf(Period.of(1, 1, 1), Period.of(2, 0, 0)),
    val someListOfStrings: List<String> = listOf("string1", "string2"),
    val someListOfStringTypes: List<SomeStringType> = someListOfStrings.map { SomeStringType(it) },
    val someLocalDateModifiable: LocalDate = anyLocalDate(),
    val someLongType: SomeLongType = SomeLongType(anyLong()),
    val someLongTypeNullable: SomeLongType? = anyLongOrNull()?.let { SomeLongType(it) },
    val someLongTypeProvided: SomeProvidedLongType = SomeProvidedLongType(anyLong()),
    val someLongTypeProvidedNullable: SomeProvidedLongType? = anyBooleanOrNull()?.let { SomeProvidedLongType(anyLong()) },
    val someMapOfStringToInteger: Map<String, Int> = mapOf("one" to 1, "two" to 2),
    val someMapOfStringTypeToStringType: Map<SomeStringType, SomeStringType> = mapOf(SomeStringType("one") to SomeStringType("two")),
    val somePeriodModifiable: Period = anyPeriod(),
    val somePeriodNullable: Period? = anyBooleanOrNull()?.let { anyPeriod() },
    val someString: String = anyUniqueString(),
    val someStringModifiable: String = anyAlphaNumeric(),
    val someStringNullable: String? = null,
    val someStringType: SomeStringType = SomeStringType(anyUniqueString()),
    val someStringTypeNullable: SomeStringType? = anyStringOrNull()?.let { SomeStringType(it) },
    val someProvidedStringType: SomeProvidedStringType = SomeProvidedStringType(anyString()),
    val someProvidedStringTypeNullable: SomeProvidedStringType? = anyStringOrNull()?.let { SomeProvidedStringType(it) }
) {


    fun build(): AllFieldTypesEntity {

        return AllFieldTypesEntity(
            this.createdById,
            this.createdByUsername,
            this.createdTimestamp,
            this.id,
            this.lastModifiedById,
            this.lastModifiedByUsername,
            this.lastModifiedTimestamp,
            this.someBigDecimal,
            this.someBigDecimalModifiable,
            this.someBigDecimalNullable,
            this.someBoolean,
            this.someBooleanNullable,
            this.someBooleanType,
            this.someBooleanTypeNullable,
            this.someBooleanTypeProvided,
            this.someBooleanTypeProvidedNullable,
//            this.someDto,
//            this.someDtoNullable,
            this.someEnum,
            this.someEnumNullable,
            this.someInstant,
            this.someInstantModifiable,
            this.someInstantModifiableNullable,
            this.someInstantNullable,
            this.someInt,
            this.someIntModifiable,
            this.someIntNullable,
            this.someIntType,
            this.someIntTypeNullable,
            this.someIntTypeProvided,
            this.someIntTypeProvidedNullable,
//            this.someListOfEnums,
//            this.someListOfInstants,
//            this.someListOfLocalDates,
//            this.someListOfPeriods,
//            this.someListOfStringTypes,
            this.someListOfStrings,
            this.someLocalDateModifiable,
            this.someLongType,
            this.someLongTypeNullable,
            this.someLongTypeProvided,
            this.someLongTypeProvidedNullable,
//            this.someMapOfStringToInteger,
//            this.someMapOfStringTypeToStringType,
            this.somePeriodModifiable,
            this.somePeriodNullable,
            this.someProvidedStringType,
            this.someProvidedStringTypeNullable,
            this.someString,
            this.someStringModifiable,
            this.someStringNullable,
            this.someStringType,
            this.someStringTypeNullable
        )

    }


}
