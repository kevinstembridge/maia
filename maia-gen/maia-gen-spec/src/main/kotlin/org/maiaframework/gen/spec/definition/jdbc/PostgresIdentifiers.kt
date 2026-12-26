package org.maiaframework.gen.spec.definition.jdbc

import org.maiaframework.gen.spec.definition.ModelDefinitionException
import java.security.MessageDigest

object PostgresIdentifiers {


    const val MAX_LENGTH = 63


    private const val HASH_LENGTH = 8


    /**
     * Postgres silently truncates identifiers over [MAX_LENGTH] bytes rather than rejecting them,
     * which can make two distinct generated names collide once truncated. Fail generation instead,
     * so the spec author can supply a shorter identifier explicitly.
     */
    fun requireValidLength(identifier: String, kind: String, guidance: String) {

        if (identifier.length > MAX_LENGTH) {
            throw ModelDefinitionException(
                "Generated $kind '$identifier' is ${identifier.length} characters, exceeding PostgreSQL's $MAX_LENGTH character identifier limit. $guidance"
            )
        }

    }


    /**
     * For a name that the spec author never chose, so could not shorten. A name over [MAX_LENGTH] is cut and ends in a hash
     * of the full name. Existing databases contain these names, so the result for a given name must never change.
     */
    fun shortenIfTooLong(identifier: String): String {

        if (identifier.length <= MAX_LENGTH) {
            return identifier
        }

        val hash = MessageDigest.getInstance("SHA-256")
            .digest(identifier.toByteArray())
            .toHexString()
            .take(HASH_LENGTH)

        return "${identifier.take(MAX_LENGTH - HASH_LENGTH - 1)}_$hash"

    }


}
