package org.maiaframework.gen.spec.definition

import org.maiaframework.gen.spec.definition.lang.ClassDef


/**
 * A lookup that an Entity validator takes through its constructor.
 */
class ValidatorLookupDef(
    /** The constructor parameter name the validator and the CRUD service use for the lookup. */
    val fieldName: String,
    /** The domain-layer interface of the lookup. */
    val classDef: ClassDef
)
