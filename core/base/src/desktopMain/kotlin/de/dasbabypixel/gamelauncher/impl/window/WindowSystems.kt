package de.dasbabypixel.gamelauncher.impl.window

import de.dasbabypixel.gamelauncher.impl.window.glfw.GLFWWindowSystem
import de.dasbabypixel.gamelauncher.resource.ResourceTracker
import de.dasbabypixel.gamelauncher.service.ServiceRegistry
import de.dasbabypixel.gamelauncher.util.concurrent.CompletableFuture
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

class WindowSystems(val tracker: ResourceTracker, val serviceRegistry: ServiceRegistry) {
    private val lock = ReentrantLock()
    private var selected: WindowSystem? = null

    fun load() {
        lock.withLock {
            val windowSystem = GLFWWindowSystem(tracker, serviceRegistry)

            windowSystem.init()
            selected = windowSystem
        }
    }

    fun selected(): WindowSystem = selected!!

    fun terminate(): CompletableFuture<Unit>? {
        lock.withLock {
            return selected?.exit()
        }
    }
}