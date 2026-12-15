package de.dasbabypixel.gamelauncher.impl

import de.dasbabypixel.gamelauncher.impl.api.util.logging.LoggingInitializer
import de.dasbabypixel.gamelauncher.impl.api.util.logging.log4j.LWJGLLogging
import de.dasbabypixel.gamelauncher.impl.vulkan.VulkanInitializer
import de.dasbabypixel.gamelauncher.impl.window.WindowSystems
import de.dasbabypixel.gamelauncher.resource.ResourceTracker
import de.dasbabypixel.gamelauncher.service.ServiceRegistry

class DesktopInitializer(val serviceRegistry: ServiceRegistry) {
    fun init(thread: StartupThread) {
        LoggingInitializer.initializedFuture.thenRun {
            serviceRegistry.singleInstance<LWJGLLogging>().startReader()
        }

        initWindowAndRendering(thread)
    }

    private fun initWindowAndRendering(thread: StartupThread) {
        val tracker = serviceRegistry.singleInstance<ResourceTracker>()
        serviceRegistry.register { WindowSystems(tracker, serviceRegistry) }
        val windowSystems = serviceRegistry.singleInstance<WindowSystems>()
        windowSystems.load()
        val windowSystem = windowSystems.selected()
        thread.selectedWindowSystem.complete(windowSystem)

        VulkanInitializer.init(serviceRegistry, serviceRegistry.singleInstance(), windowSystem.getVulkanExtensions())

        val window = windowSystem.createWindow().build().join()
        window.show().join()
    }
}
