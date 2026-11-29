package org.maiaframework.dao.mongo

import org.maiaframework.domain.types.CollectionName

class OptimisticLockingException(
    val collectionName: CollectionName,
    val id: String,
    val staleVersion: Long
): RuntimeException("OPTIMISTIC_LOCKING: collection=$collectionName, id=$id, staleVersion=$staleVersion")
