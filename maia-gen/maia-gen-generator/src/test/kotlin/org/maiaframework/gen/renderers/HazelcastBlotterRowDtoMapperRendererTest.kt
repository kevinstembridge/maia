package org.maiaframework.gen.renderers

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.maiaframework.gen.renderers.SearchableDtoEsTestSupport.singleKotlinFileIn
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.BlotterHazelcastSourceDef
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import java.io.File


class HazelcastBlotterRowDtoMapperRendererTest {


    private class BlotterSpec : AbstractSpec(AppKey("Test")) {

        val widget = entity("com.example", "Widget") {
            field("title", FieldTypes.string)
            field("quantity", FieldTypes.int)
            crud {}
        }

        val widgetHzDto = searchableDto(baseName = "WidgetHz", entityDef = widget) {
            hazelcastEnabled()
            field("title")
            field("quantity")
            field("createdTimestamp")
        }

        val widgetHzBlotter = blotter(widgetHzDto) {
            columnFromDto("title")
            columnFromDto("quantity")
        }

    }


    private val spec = BlotterSpec()


    @Test
    fun `maps each row DTO column, including the id, from the Searchable DTO and nothing else`(@TempDir dir: File) {

        assertThat(spec.widgetHzBlotter.blotterSourceDef).isInstanceOf(BlotterHazelcastSourceDef::class.java)

        HazelcastBlotterRowDtoMapperRenderer(spec.widgetHzBlotter).renderToDir(dir)
        val source = singleKotlinFileIn(dir)

        assertThat(source).contains("class WidgetHzBlotterRowDtoHazelcastRowMapper")
        assertThat(source).contains("@Component")
        assertThat(source).contains("fun mapDto(dto: WidgetHzDto): WidgetHzBlotterRowDto")
        assertThat(source).contains("id = dto.id,")
        assertThat(source).contains("title = dto.title,")
        assertThat(source).contains("quantity = dto.quantity,")
        assertThat(source).doesNotContain("createdTimestamp")

    }


}
