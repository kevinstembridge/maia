package org.maiaframework.amy

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication


@SpringBootApplication
@ConfigurationPropertiesScan
class AmyApplication


fun main(args: Array<String>) {

    runApplication<AmyApplication>(*args)

}
