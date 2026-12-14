package de.dasbabypixel.gamelauncher.resource

import de.dasbabypixel.gamelauncher.logging.Logger
import de.dasbabypixel.gamelauncher.logging.getLogger
import de.dasbabypixel.gamelauncher.util.GameException
import de.dasbabypixel.gamelauncher.util.concurrent.concurrentSet
import de.dasbabypixel.gamelauncher.util.debug.Debug

class SimpleResourceTracker(override val enabled: Boolean = Debug.trackResources) : ResourceTracker {
    private val resources = concurrentSet<GameResource>()
    private val logger by getLogger()

    override fun startTrackingResource(resource: GameResource) {
        if (!enabled) return
        resources.add(resource)
    }

    override fun stopTrackingResource(resource: GameResource) {
        if (!enabled) return
        resources.remove(resource)
    }

    fun exitAndValidate(logger: Logger) {
        exit().forEach { resourceLeak ->
            val resource = resourceLeak.resource
            if (resource is GameResource.StackCapable) {
                val ex = GameException("Stack: ${resource.creationThreadName}")
                resource.creationStack?.let { ex.stackTrace = it }

                logger.error("Memory Leak: {}", resource, ex)
            } else {
                logger.error("Memory Leak: {}", resource)
            }
        }
    }

    fun exit(): List<GameResourceLeak> {
        if (!enabled) return emptyList()
        return resources.map { GameResourceLeak(it) }.also { resources.clear() }
    }
}
