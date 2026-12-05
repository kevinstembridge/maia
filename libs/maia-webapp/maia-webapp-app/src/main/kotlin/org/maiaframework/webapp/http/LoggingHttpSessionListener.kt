package org.maiaframework.webapp.http

import jakarta.servlet.http.HttpSessionEvent
import jakarta.servlet.http.HttpSessionListener
import org.slf4j.LoggerFactory

class LoggingHttpSessionListener: HttpSessionListener {


    private val logger = LoggerFactory.getLogger(javaClass)


    override fun sessionCreated(se: HttpSessionEvent) {
        logger.info("Session created: ${se.session.id}")
    }


    override fun sessionDestroyed(se: HttpSessionEvent) {
        logger.info("Session destroyed: ${se.session.id}")
    }


}
