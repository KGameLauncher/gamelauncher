package de.dasbabypixel.gamelauncher.impl.vulkan

import de.dasbabypixel.gamelauncher.impl.vulkan.vk.structs.VKInstance
import de.dasbabypixel.gamelauncher.resource.ResourceTracker
import de.dasbabypixel.gamelauncher.service.ServiceRegistry
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.VkAllocationCallbacks

object VulkanInitializer {
    var vulkanInstance: VulkanInstance? = null

    fun exit() {
        vulkanInstance?.cleanupAsync()?.join()
    }

    fun init(serviceRegistry: ServiceRegistry, tracker: ResourceTracker, extensions: Collection<String>) {
        val pAllocator: VkAllocationCallbacks? = null

        MemoryStack.stackPush().use { stack ->
            val vkInstance =
                VKInstance.createInstance(stack, VulkanDebug.enableValidationLayers, tracker, pAllocator, extensions)
            this.vulkanInstance = VulkanInstance(serviceRegistry, tracker, vkInstance)
        }
    }
}
