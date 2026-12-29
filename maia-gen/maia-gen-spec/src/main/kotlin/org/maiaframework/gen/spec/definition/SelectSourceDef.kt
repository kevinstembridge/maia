package org.maiaframework.gen.spec.definition

import org.maiaframework.gen.spec.definition.lang.ClassFieldDef


/** The source of a dependent select (ADR-0020): the field whose record decides which of the lists is offered. */
data class SelectSourceDef(
    val fieldDef: ClassFieldDef,
    /** True on an edit form that shows the source without letting the user change it, so that it is not in the form model. */
    val isReadOnly: Boolean
)
