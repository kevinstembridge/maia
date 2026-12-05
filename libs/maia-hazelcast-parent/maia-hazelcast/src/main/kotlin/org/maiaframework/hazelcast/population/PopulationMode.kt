package org.maiaframework.hazelcast.population


enum class PopulationMode {

    EAGER,

    LAZY;


    companion object {


        const val POPULATION_MODE_PROPERTY = "maia.hazelcast.blotter.population-mode.default"


    }


}
