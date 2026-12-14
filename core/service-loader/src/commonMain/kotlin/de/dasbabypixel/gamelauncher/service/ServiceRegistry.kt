package de.dasbabypixel.gamelauncher.service

import kotlin.reflect.KClass

interface ServiceRegistry {
    fun loadModule(module: ServicesModuleDefinition)

    interface ServiceCreationContext<Service> {
        fun <Dep : Any> dependencyFor(cls: KClass<Dep>): Dependency<Service>
    }

    interface DependencySelector<Service : Any> {

    }

    interface Dependency<Service> {
        val value: Service
    }
}