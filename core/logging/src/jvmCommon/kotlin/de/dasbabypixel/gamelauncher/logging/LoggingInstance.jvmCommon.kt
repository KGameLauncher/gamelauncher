package de.dasbabypixel.gamelauncher.logging

import kotlin.reflect.KClass

internal actual fun <T : Any> LoggingInstance.getLoggerInternal(cls: KClass<T>): Logger {
    val c = if (cls.isCompanion) cls.java.declaringClass.kotlin else cls
    return getLogger(c.qualifiedName!!)
}
