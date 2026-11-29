package org.maiaframework.domain.mongo

import org.bson.types.ObjectId

fun String.toObjectId() = ObjectId(this)
