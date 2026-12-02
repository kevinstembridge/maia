package org.maiaframework.amy

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication


@SpringBootApplication
class AmyApplication


fun main(args: Array<String>) {

    runApplication<AmyApplication>(*args)

}
