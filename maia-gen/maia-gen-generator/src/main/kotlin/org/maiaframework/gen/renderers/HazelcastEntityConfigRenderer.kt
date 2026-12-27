package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.Fqcns
import org.maiaframework.gen.spec.definition.lang.ClassDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef.Companion.aClassField


/** The map behind a Hazelcast-backed Blotter or a Selectable Entity: its name, and the serializer of the DTO it stores. */
data class HazelcastDtoMap(val mapName: String, val serializerClassDef: ClassDef)


class HazelcastEntityConfigRenderer(
    private val cacheableEntityDefs: List<EntityDef>,
    hazelcastEntityConfigClassDef: ClassDef,
    private val hazelcastDtoMaps: List<HazelcastDtoMap> = emptyList()
) : AbstractKotlinRenderer(
    hazelcastEntityConfigClassDef
) {


    init {

        cacheableEntityDefs.forEach {

            val classFieldDef = aClassField(
                it.hazelcastSerializerClassDef.uqcn.firstToLower(),
                it.hazelcastSerializerClassDef.fqcn
            ).privat().build()

            addConstructorArg(classFieldDef)

            if (it.hasCompositePrimaryKey) {

                val classFieldDef = aClassField(
                    it.hazelcastPrimaryKeySerializerClassDef.uqcn.firstToLower(),
                    it.hazelcastPrimaryKeySerializerClassDef.fqcn
                ).privat().build()

                addConstructorArg(classFieldDef)

            }

        }

        hazelcastDtoMaps.forEach {

            val classFieldDef = aClassField(
                it.serializerClassDef.uqcn.firstToLower(),
                it.serializerClassDef.fqcn
            ).privat().build()

            addConstructorArg(classFieldDef)

        }

    }


    override fun renderPreClassFields() {

        addImportFor(Fqcns.HAZELCAST_MAP_CONFIG)
        addImportFor(Fqcns.HAZELCAST_COMPACT_SERIALIZER)

        append("""
            |
            |
            |    val serializers: List<CompactSerializer<out Any>> = listOf(
            |""".trimMargin()
        )

        cacheableEntityDefs.forEach {

            addImportFor(it.entityFqcn)
            appendLine("        ${it.hazelcastSerializerClassDef.uqcn.firstToLower()},")

            if (it.hasCompositePrimaryKey) {
                addImportFor(it.entityPkClassDef.fqcn)
                appendLine("        ${it.hazelcastPrimaryKeySerializerClassDef.uqcn.firstToLower()},")
            }

        }

        hazelcastDtoMaps.forEach {
            appendLine("        ${it.serializerClassDef.uqcn.firstToLower()},")
        }

        append("""
            |    )
            |
            |
            |    val mapConfigs: List<MapConfig> = listOf(
            |""".trimMargin()
        )

        // TODO render MapConfig for each cache that defines it

        hazelcastDtoMaps.forEach {
            appendLine("        MapConfig(\"${it.mapName}\"),")
        }

        appendLine("    )")

    }


}
