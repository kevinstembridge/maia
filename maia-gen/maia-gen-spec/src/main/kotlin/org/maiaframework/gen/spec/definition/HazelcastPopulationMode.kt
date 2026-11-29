package org.maiaframework.gen.spec.definition


enum class HazelcastPopulationMode(val propertyValue: String) {


    /** The map is filled when the application starts. This is the default. */
    EAGER("eager"),


    /** The map is filled by the first fetch after start. */
    LAZY("lazy")


}
