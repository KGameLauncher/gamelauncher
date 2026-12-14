package de.dasbabypixel.gamelauncher.logging

import kotlin.reflect.KClass

interface LoggingInstance {
    fun <T : Any> getLogger(cls: KClass<T>): Logger = getLoggerInternal(cls)
    fun getLogger(name: String): Logger
    fun getMarker(marker: String): Marker
    fun withDefaultMarker(logger: Logger, marker: Marker): Logger
}

internal expect fun <T : Any> LoggingInstance.getLoggerInternal(cls: KClass<T>): Logger
