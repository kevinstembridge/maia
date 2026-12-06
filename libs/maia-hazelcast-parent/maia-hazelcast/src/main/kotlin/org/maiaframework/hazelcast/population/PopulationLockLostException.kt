package org.maiaframework.hazelcast.population

/** The populate lock's lease expired under a population, so another node may have taken over; it was abandoned. */
class PopulationLockLostException(message: String) : IllegalStateException(message)
