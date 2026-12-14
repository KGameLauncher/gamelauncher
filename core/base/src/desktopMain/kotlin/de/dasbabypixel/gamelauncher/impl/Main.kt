package de.dasbabypixel.gamelauncher.impl

import de.dasbabypixel.gamelauncher.GameLauncher
import de.dasbabypixel.gamelauncher.impl.api.util.concurrent.DisruptorMPSC
import de.dasbabypixel.gamelauncher.impl.api.util.logging.log4j.LWJGLLogging
import de.dasbabypixel.gamelauncher.logging.Logger
import de.dasbabypixel.gamelauncher.logging.LoggingInstance
import de.dasbabypixel.gamelauncher.logging.getLogger
import de.dasbabypixel.gamelauncher.resource.ResourceTracker
import de.dasbabypixel.gamelauncher.resource.SimpleResourceTracker
import de.dasbabypixel.gamelauncher.service.ServiceRegistry
import de.dasbabypixel.gamelauncher.util.concurrent.EfficientMPSC
import de.dasbabypixel.gamelauncher.util.concurrent.configureThirdPartyThread
import de.dasbabypixel.gamelauncher.util.time.nanoTime
import org.lwjgl.system.Configuration
import java.util.function.Consumer
import kotlin.system.measureTimeMillis
import java.lang.Thread as JThread

class Main {
    companion object {
        val logger by getLogger()
        val startupNanos = nanoTime
    }
}

fun main() {
    Main.startupNanos
    val serviceRegistry = ServiceRegistry(true)
    serviceRegistry.register<SimpleResourceTracker> { SimpleResourceTracker(true) }
    serviceRegistry.register<ResourceTracker> { serviceRegistry.singleInstance<SimpleResourceTracker>() }
    val logger: Logger

    measureTimeMillis {
        val logging = LWJGLLogging(serviceRegistry.singleInstance(), serviceRegistry)
        serviceRegistry.register { logging }
        serviceRegistry.register<LoggingInstance> { logging.loggingInstance }
        logger = Main.getLogger().value
    }.also { time ->
        logger.info("Initializing logging took {}ms", time)
    }
    serviceRegistry.register<EfficientMPSC> { DisruptorMPSC }

    JThread.setDefaultUncaughtExceptionHandler { thread, exception ->
        Main.logger.error("Uncaught Exception in {}", thread.name, exception)
        Runtime.getRuntime().halt(1)
    }
    Configuration.FFM_UPCALL_EXCEPTION_HANDLER.set(object : Consumer<Throwable> {
        override fun accept(t: Throwable) {
            val entry = serviceRegistry.entryFor(GameLauncher::class)
            if (entry == null) {
                logger.error("Unhandled exception in LWJGL callback", t)
                Runtime.getRuntime().halt(1)
            } else {
                val gameLauncher = entry.loadedSingle(serviceRegistry.lookup).service
                gameLauncher.shutdownByError(t)
                Runtime.getRuntime().halt(1)
            }
        }
    })
    JThread.currentThread().configureThirdPartyThread()

    val startupThread = StartupThread.create(serviceRegistry)
    serviceRegistry.register<GameLauncher> { GameLauncher(serviceRegistry) }


    startupThread.selectedWindowSystem.join().takeOverInitialThread()
}
