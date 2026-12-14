package de.dasbabypixel.gamelauncher

import de.dasbabypixel.gamelauncher.lifecycle.ShutdownHandler
import de.dasbabypixel.gamelauncher.logging.LoggingInstance
import de.dasbabypixel.gamelauncher.resource.SimpleResourceTracker
import de.dasbabypixel.gamelauncher.service.ServiceRegistry

class GameLauncher(val serviceRegistry: ServiceRegistry) {
    val loggingInstance: LoggingInstance = serviceRegistry.singleInstance()
    val resourceTracker: SimpleResourceTracker = serviceRegistry.singleInstance()
    val shutdownHandler = ShutdownHandler(this)

    fun shutdownGracefully() = shutdownHandler.shutdownGracefully()
    fun shutdownByError(throwable: Throwable) = shutdownHandler.shutdownByError(throwable)

    companion object
}
