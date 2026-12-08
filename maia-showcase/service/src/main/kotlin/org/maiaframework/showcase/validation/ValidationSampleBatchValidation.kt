package org.maiaframework.showcase.validation

import org.maiaframework.common.entityvalidation.ValidationResult
import org.springframework.stereotype.Component
import java.util.UUID


/**
 * Reference example of using a generated Entity validator from a batch Job.
 *
 * The REST path builds [ValidationSampleValidator] with the repo-backed lookups. A batch Job builds the very same class
 * with its own lookups; here the foreign key lookups are wrapped in a cache so a reference repeated across many rows is
 * queried once. Validation never throws, so the caller records each row's [ValidationResult] and carries on.
 */
@Component
class ValidationSampleBatchValidation(
    private val uniqueLookups: ValidationSampleUniqueLookups,
    private val foreignKeyLookups: ValidationSampleForeignKeyLookups
) {


    /** Validates every row, in order, using a fresh cache per call. Never stops at a failure. */
    fun validateAll(rows: Iterable<ValidationSampleEntity>): List<RowOutcome> {

        val caching = CachingValidationSampleForeignKeyLookups(this.foreignKeyLookups, this.foreignKeyLookups)

        val validator = ValidationSampleValidator(
            groupCodeAndItemCodeLookup = this.uniqueLookups,
            uniqueCodeLookup = this.uniqueLookups,
            refExistsLookup = caching,
            optionalRefExistsLookup = caching
        )

        return rows.mapIndexed { index, entity -> RowOutcome(index + 1, entity, validator.validate(entity)) }

    }


    class RowOutcome(val rowNumber: Int, val entity: ValidationSampleEntity, val result: ValidationResult)


}


/**
 * Foreign key lookups that remember each answer for the life of one batch. Both ValidationSample references point at
 * ValidationRef, so one cache serves both. Use only for the duration of a run: a cached answer does not notice rows
 * created or deleted afterwards. Unique lookups are deliberately not cached, as earlier rows of the same run may change
 * their answer.
 */
class CachingValidationSampleForeignKeyLookups(
    private val refExists: ValidationSampleRefExistsLookup,
    private val optionalRefExists: ValidationSampleOptionalRefExistsLookup
) : ValidationSampleRefExistsLookup, ValidationSampleOptionalRefExistsLookup {


    private val refAnswers = mutableMapOf<UUID, Boolean>()


    private val optionalRefAnswers = mutableMapOf<UUID, Boolean>()


    override fun refExists(ref: UUID): Boolean =
        this.refAnswers.getOrPut(ref) { this.refExists.refExists(ref) }


    override fun optionalRefExists(optionalRef: UUID): Boolean =
        this.optionalRefAnswers.getOrPut(optionalRef) { this.optionalRefExists.optionalRefExists(optionalRef) }


}
