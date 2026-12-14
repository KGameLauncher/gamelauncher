package de.dasbabypixel.gamelauncher.impl.vulkan

import de.dasbabypixel.gamelauncher.impl.vulkan.vk.structs.VKInstance
import de.dasbabypixel.gamelauncher.resource.AbstractGameResource
import de.dasbabypixel.gamelauncher.resource.ResourceTracker
import de.dasbabypixel.gamelauncher.service.ServiceRegistry
import de.dasbabypixel.gamelauncher.util.concurrent.CompletableFuture
import org.lwjgl.system.MemoryStack

class VulkanInstance(serviceRegistry: ServiceRegistry, tracker: ResourceTracker, val instance: VKInstance) :
    AbstractGameResource(tracker) {
    init {
        if (instance.validationLayersEnabled) {
            instance.setupDebugMessenger(serviceRegistry)
        }
    }

    fun createSurface(surfaceIdCreator: (MemoryStack, VKInstance) -> Long): VulkanSurface {
        val id = MemoryStack.stackPush().use { stack ->
            surfaceIdCreator(stack, instance)
        }
        return VulkanSurface.create(tracker, id, this)
    }

    override fun cleanup0(): CompletableFuture<Unit> {
        if (instance.validationLayersEnabled) {
            instance.destroyDebugMessenger()
        }
        return instance.cleanupAsync()
    }
}
