package org.maiaframework.showcase.select_options

import com.hazelcast.collection.ISet
import com.hazelcast.core.HazelcastInstance
import com.hazelcast.map.IMap


/**
 * Test support for the lists of Selectable Entities, as `HazelcastBlotterTestState` is for Blotters: clears the
 * cluster's memory of every list (its map and that map's control, staging and changed structures), which a cluster
 * loses when its last node stops.
 */
object SelectOptionsTestState {


    fun clearAll(hazelcastInstance: HazelcastInstance) {

        hazelcastInstance.distributedObjects
            .filter { it.name.contains(SELECT_OPTIONS_NAME_PART) }
            .forEach { obj ->
                when (obj) {
                    is IMap<*, *> -> obj.clear()
                    is ISet<*> -> obj.clear()
                }
            }

    }


    private const val SELECT_OPTIONS_NAME_PART = "_select_options"


}
