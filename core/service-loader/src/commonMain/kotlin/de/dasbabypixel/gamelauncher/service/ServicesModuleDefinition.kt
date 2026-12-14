package de.dasbabypixel.gamelauncher.service

/**
 * An immutable definition of a set of services. Can depend on other definitions. Should be declared public static final most of the time.
 */
interface ServicesModuleDefinition {
    val dependencies: Collection<ServicesModuleDefinition>
    val services: Collection<ServiceLoader<*>>

    companion object {
        fun create(builder: Builder.() -> Unit): ServicesModuleDefinition {
            return Builder.create().apply { builder(this) }.build()
        }
    }

    interface Builder {
        fun dependsOn(module: ServicesModuleDefinition)

        fun <Service : Any> addService(builder: ServiceDefinition.Builder<Service>.() -> Unit): ServiceDefinition<Service> {
            
        }

        fun build(): ServicesModuleDefinition

        companion object {
            fun create(): Builder {

            }
        }
    }
}
