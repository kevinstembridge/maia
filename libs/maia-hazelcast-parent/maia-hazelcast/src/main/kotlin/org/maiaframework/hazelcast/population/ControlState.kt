package org.maiaframework.hazelcast.population

import com.hazelcast.map.IMap

/** The cluster-wide facts, kept in the control map so that every node sees the same state. */
class ControlState(private val control: IMap<String, Any>) {


    /** The served map holds a complete set (possibly one built with another shape; see `shapeStamp`). */
    var populated: Boolean
        get() = control[POPULATED] == true
        set(value) { control.set(POPULATED, value) }


    /** A population is recorded as running; refreshes are recorded for replay instead of applied. */
    var populating: Boolean
        get() = control[POPULATING] == true
        set(value) { control.set(POPULATING, value) }


    /** The number of populations completed cluster-wide. */
    var populationCount: Long
        get() = (control[POPULATION_COUNT] as Long?) ?: 0L
        set(value) { control.set(POPULATION_COUNT, value) }


    /** Even when the served map is consistent, odd while a set is being copied into (or cleared from) it. */
    var swapSequence: Long
        get() = (control[SWAP_SEQUENCE] as Long?) ?: 0L
        set(value) { control.set(SWAP_SEQUENCE, value) }


    /** The shape stamp of the node that built the served set, null while there is none. */
    var shapeStamp: String?
        get() = control[SHAPE_STAMP] as String?
        set(value) { if (value == null) control.delete(SHAPE_STAMP) else control.set(SHAPE_STAMP, value) }


    /** Identifies the population that holds the populate lock, so one that lost its lease can tell. */
    var populationToken: String?
        get() = control[POPULATION_TOKEN] as String?
        set(value) { if (value == null) control.delete(POPULATION_TOKEN) else control.set(POPULATION_TOKEN, value) }


    val isCopying: Boolean get() = swapSequence % 2L == 1L


    companion object {


        private const val POPULATED = "populated"


        private const val POPULATING = "populating"


        private const val POPULATION_COUNT = "populationCount"


        private const val SWAP_SEQUENCE = "swapSequence"


        private const val SHAPE_STAMP = "shapeStamp"


        private const val POPULATION_TOKEN = "populationToken"


    }

}
