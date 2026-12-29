package org.maiaframework.showcase.select_options

import com.hazelcast.collection.ISet
import com.hazelcast.core.HazelcastInstance
import com.hazelcast.map.IMap
import org.springframework.context.ApplicationContext
import org.springframework.context.event.ContextRefreshedEvent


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


    /**
     * Fills every list from the database as a start of the application does. For records written through the DAOs, which
     * notify no CrudListener.
     */
    fun refillLists(hazelcastInstance: HazelcastInstance, applicationContext: ApplicationContext) {

        clearAll(hazelcastInstance)

        applicationContext.publishEvent(ContextRefreshedEvent(applicationContext))

    }


    private const val SELECT_OPTIONS_NAME_PART = "_select_options"


}
