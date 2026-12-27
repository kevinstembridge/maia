package org.maiaframework.hazelcast.refresh

import org.maiaframework.domain.refresh.RefreshCollector


/**
 * The [RefreshCollector] of the maps of Hazelcast-backed Blotters (ADR-0004, ADR-0008) and Selectable Entities
 * (ADR-0019). A failed refresh is logged, exactly as
 * an Elasticsearch refresh failure is, and never fails the write that raised it; the entry stays as it was until the
 * next refresh of that row or the next rebuild of the map.
 */
class HazelcastRefreshCollector : RefreshCollector(
    { CHUNK_SIZE },
    "Hazelcast",
    "the map entry is reconciled by the next refresh of the row or a rebuild"
) {


    companion object {

        /** The number of ids refreshed per call, and of rows stored per call when a map is populated. */
        const val CHUNK_SIZE = 1000

    }


}
