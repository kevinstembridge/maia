package org.maiaframework.hazelcast.population

/** A caller gave up waiting for the populate lock or for a read to become possible. */
class PopulationLockTimeoutException(message: String) : IllegalStateException(message)
