package org.maiaframework.hazelcast.population

import java.util.concurrent.TimeUnit

/**
 * Timing. [populateLockLeaseMillis] is how long a populator may hold the populate lock before Hazelcast releases it
 * (a population that takes longer fails). [populateLockWaitMillis] is how long a caller waits for the lock, by
 * default the lease plus a grace period so that it outlasts a hung populator. [readTimeoutMillis] bounds a read
 * that keeps being retried, and defaults to the lock wait so that a fetch never gives up before a hung population
 * is taken over.
 */
data class Settings(
    val populateLockLeaseMillis: Long = HazelcastClusterPopulator.DEFAULT_LEASE_MILLIS,
    val populateLockWaitMillis: Long = populateLockLeaseMillis + HazelcastClusterPopulator.LOCK_WAIT_GRACE_MILLIS,
    val readTimeoutMillis: Long = populateLockWaitMillis,
    val readRetryMillis: Long = HazelcastClusterPopulator.DEFAULT_READ_RETRY_MILLIS
) {

    companion object {

        fun fromLeaseSeconds(leaseSeconds: Long): Settings = Settings(populateLockLeaseMillis = TimeUnit.SECONDS.toMillis(leaseSeconds))

    }

}
