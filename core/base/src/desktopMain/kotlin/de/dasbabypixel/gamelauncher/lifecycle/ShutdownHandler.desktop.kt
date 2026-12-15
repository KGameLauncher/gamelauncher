package de.dasbabypixel.gamelauncher.lifecycle

import de.dasbabypixel.gamelauncher.impl.api.util.logging.LoggingInitializer
import de.dasbabypixel.gamelauncher.impl.api.util.logging.log4j.LWJGLLogging
import de.dasbabypixel.gamelauncher.impl.vulkan.VulkanInitializer
import de.dasbabypixel.gamelauncher.impl.window.WindowSystems
import de.dasbabypixel.gamelauncher.logging.JvmLogging
import de.dasbabypixel.gamelauncher.logging.loggingInstanceDirect

actual fun ShutdownHandler.shutdownGracefullyPlatform() {
    try {
        LoggingInitializer.initializedFuture.join()
        gameLauncher.serviceRegistry.singleInstance<WindowSystems>().terminate()?.join()
        VulkanInitializer.exit()
        gameLauncher.serviceRegistry.singleInstance<LWJGLLogging>().exit()
        loggingInstanceDirect!!.cleanupAsync().join()
    } catch (t: Throwable) {
        t.printStackTrace(JvmLogging.out)
    }
}
