package de.dasbabypixel.gamelauncher.lifecycle

import de.dasbabypixel.gamelauncher.impl.api.util.logging.log4j.LWJGLLogging
import de.dasbabypixel.gamelauncher.impl.vulkan.VulkanInitializer
import de.dasbabypixel.gamelauncher.impl.window.WindowSystems

actual fun ShutdownHandler.shutdownGracefullyPlatform() {
    gameLauncher.serviceRegistry.singleInstance<WindowSystems>().terminate()?.join()
    VulkanInitializer.exit()
    gameLauncher.serviceRegistry.singleInstance<LWJGLLogging>().exit()
}
