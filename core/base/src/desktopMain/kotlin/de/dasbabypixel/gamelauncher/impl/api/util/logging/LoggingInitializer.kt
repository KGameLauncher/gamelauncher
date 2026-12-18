package de.dasbabypixel.gamelauncher.impl.api.util.logging

import de.dasbabypixel.gamelauncher.impl.api.util.logging.log4j.LWJGLLogging
import de.dasbabypixel.gamelauncher.logging.Logger
import de.dasbabypixel.gamelauncher.logging.LoggingInstance
import de.dasbabypixel.gamelauncher.logging.LoggingPrintStream
import de.dasbabypixel.gamelauncher.logging.SLF4JLoggingInstance
import de.dasbabypixel.gamelauncher.logging.getLogger
import de.dasbabypixel.gamelauncher.logging.loggingInstance
import de.dasbabypixel.gamelauncher.logging.withDefaultMarker
import de.dasbabypixel.gamelauncher.service.ServiceRegistry
import de.dasbabypixel.gamelauncher.util.concurrent.CompletableFuture
import de.dasbabypixel.gamelauncher.util.concurrent.configureThirdPartyThread
import de.dasbabypixel.gamelauncher.util.debug.Debug
import org.lwjgl.system.APIUtil
import kotlin.concurrent.thread
import kotlin.system.measureTimeMillis

object LoggingInitializer {
    val initializedFuture = CompletableFuture<Unit>()

    fun run(serviceRegistry: ServiceRegistry) {
        serviceRegistry.register<LoggingInstance> { loggingInstance.value }

        thread(start = true, name = "LoggingInitializer", isDaemon = false) {
            Thread.currentThread().configureThirdPartyThread()

            try {
                val logger: Logger
                val slf4jInstance: SLF4JLoggingInstance
                val time = measureTimeMillis {
                    val logging = LWJGLLogging(serviceRegistry.singleInstance(), serviceRegistry)
                    serviceRegistry.register { logging }
                    slf4jInstance = SLF4JLoggingInstance()
                    logger = slf4jInstance.getLogger(LoggingInitializer::class)
                }
                logger.info("Initializing logging took {}ms", time)
                SLF4JLoggingInstance.future.complete(slf4jInstance)
                initializedFuture.complete(Unit)
            } catch (t: Throwable) {
                initializedFuture.completeExceptionally(t)
            }
        }

        if (Debug.debug) {
            val stream = LoggingPrintStream(getLogger<LoggingInitializer>().value.withDefaultMarker("LWJGL"),
                printLocation = true)
            org.lwjgl.system.Configuration.DEBUG_STREAM.set(stream)
            if (APIUtil.DEBUG_STREAM != stream) error("Failed to inject debug logging into LWJGL")
        }
    }
}