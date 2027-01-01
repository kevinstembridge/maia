package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.spec.definition.AngularComponentNames

abstract class AbstractAngularComponentRenderer(
    protected val angularComponentNames: AngularComponentNames,
    protected val providerServices: List<String>
) : AbstractTypescriptRenderer() {


    val className = angularComponentNames.componentName


    /** The class names on the host element of the component, if it has any. */
    protected open val hostClasses: String? = null


    override fun renderedFilePath(): String {

        return this.angularComponentNames.componentRenderedFilePath

    }


    override fun renderSourceBody() {

        renderComponentDecorator()
        renderComponentSource()

    }


    protected open fun renderComponentDecorator() {

        append("""
            |
            |
            |@Component({
            |""".trimMargin()
        )

        renderComponentImportArray()

        if (providerServices.isNotEmpty()) {
            appendLine("    providers: [")
            providerServices.distinct().forEach { serviceName ->
                appendLine("        $serviceName,")
            }
            appendLine("    ],")
        }

        hostClasses?.let { appendLine("    host: {class: '$it'},") }

        append("""
            |    selector: '${this.angularComponentNames.componentSelector}',
            |    templateUrl: './${this.angularComponentNames.htmlFileName}'
            |})
            |""".trimMargin()
        )

    }


    protected fun renderComponentImportArray() {

        appendLine("    imports: [")

        forEachModuleImport { import ->
            appendLine("        ${import.name},")
        }

        appendLine("    ],")

    }


    protected abstract fun renderComponentSource()


}
