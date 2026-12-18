package de.dasbabypixel.gamelauncher.impl

import de.dasbabypixel.gamelauncher.GameLauncher
import de.dasbabypixel.gamelauncher.impl.api.util.concurrent.DisruptorMPSC
import de.dasbabypixel.gamelauncher.impl.api.util.logging.LazyBufferingLoggingInstance
import de.dasbabypixel.gamelauncher.impl.api.util.logging.LoggingInitializer
import de.dasbabypixel.gamelauncher.logging.JvmLogging
import de.dasbabypixel.gamelauncher.logging.SLF4JLoggingInstance
import de.dasbabypixel.gamelauncher.logging.getLogger
import de.dasbabypixel.gamelauncher.logging.loggingInstanceDirect
import de.dasbabypixel.gamelauncher.resource.ResourceTracker
import de.dasbabypixel.gamelauncher.resource.SimpleResourceTracker
import de.dasbabypixel.gamelauncher.service.ServiceRegistry
import de.dasbabypixel.gamelauncher.util.Config
import de.dasbabypixel.gamelauncher.util.concurrent.EfficientMPSC
import de.dasbabypixel.gamelauncher.util.concurrent.configureThirdPartyThread
import de.dasbabypixel.gamelauncher.util.time.nanoTime
import org.lwjgl.system.Configuration
import java.util.function.Consumer
import java.lang.Thread as JThread

class Main {
    companion object {
        val logger by getLogger()
        val startupNanos = nanoTime
    }
}

fun main() {
    Main.startupNanos
    if (Config.release() && !Config.debug()) {
        Configuration.DISABLE_CHECKS.set(true)
    }
    val serviceRegistry = ServiceRegistry(true)
    serviceRegistry.register<SimpleResourceTracker> { SimpleResourceTracker(true) }
    serviceRegistry.register<ResourceTracker> { serviceRegistry.singleInstance<SimpleResourceTracker>() }
    JThread.currentThread().configureThirdPartyThread()

    loggingInstanceDirect = LazyBufferingLoggingInstance(serviceRegistry.singleInstance(), SLF4JLoggingInstance.future)

    LoggingInitializer.run(serviceRegistry)

    serviceRegistry.register<EfficientMPSC> { DisruptorMPSC }

    JThread.setDefaultUncaughtExceptionHandler { thread, exception ->
        JvmLogging.err.println("Uncaught Exception in ${thread.name}")
        exception.printStackTrace(JvmLogging.err)
        Runtime.getRuntime().halt(1)
    }
    Configuration.FFM_UPCALL_EXCEPTION_HANDLER.set(object : Consumer<Throwable> {
        override fun accept(t: Throwable) {
            val entry = serviceRegistry.entryFor(GameLauncher::class)
            if (entry == null) {
                Main.logger.error("Unhandled exception in LWJGL callback", t)
                Runtime.getRuntime().halt(1)
            } else {
                val gameLauncher = entry.loadedSingle(serviceRegistry.lookup).service
                gameLauncher.shutdownByError(t)
                Runtime.getRuntime().halt(1)
            }
        }
    })

    val startupThread = StartupThread.create(serviceRegistry)
    serviceRegistry.register<GameLauncher> { GameLauncher(serviceRegistry) }


    startupThread.selectedWindowSystem.join().takeOverInitialThread()
}
