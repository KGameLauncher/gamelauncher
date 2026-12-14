package de.dasbabypixel.gamelauncher.service

import kotlin.reflect.KClass

interface ServiceRegistryFactory {
    fun <Service : Any> register(
        context: ServiceContext, cls: KClass<Service>, loadFunction: () -> Service
    ): RegisteredService<Service>

    interface RegistrationContext {

    }
}

inline fun <reified Service : Any> ServiceRegistryFactory.register(noinline loadFunction: () -> Service) =
    register(ServiceContext("default"), Service::class, loadFunction)

inline fun <reified Service : Any> ServiceRegistryFactory.register(
    identifier: String, noinline loadFunction: () -> Service
) = register(ServiceContext(identifier), Service::class, loadFunction)