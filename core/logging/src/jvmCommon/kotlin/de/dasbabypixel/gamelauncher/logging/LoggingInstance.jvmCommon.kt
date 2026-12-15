package de.dasbabypixel.gamelauncher.logging

import kotlin.reflect.KClass

internal actual fun <T : Any> LoggingInstance.getLoggerInternal(cls: KClass<T>): Logger {
    val jCls = cls.java
    val c = if (jCls.simpleName == "Companion" && cls.isCompanion) jCls.declaringClass.kotlin else cls
    return getLogger(jCls.name)
}
