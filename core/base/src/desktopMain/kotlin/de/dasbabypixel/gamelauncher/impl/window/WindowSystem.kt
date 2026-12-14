package de.dasbabypixel.gamelauncher.impl.window

import de.dasbabypixel.gamelauncher.resource.GameResource
import de.dasbabypixel.gamelauncher.util.concurrent.CompletableFuture

interface WindowSystem : GameResource {
    fun createWindow(): WindowBuilder
    fun init()
    fun getVulkanExtensions(): Collection<String>
    fun takeOverInitialThread()
    fun exit(): CompletableFuture<Unit>
}
