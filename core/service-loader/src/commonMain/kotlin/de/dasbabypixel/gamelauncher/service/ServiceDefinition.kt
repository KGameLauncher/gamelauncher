package de.dasbabypixel.gamelauncher.service

interface ServiceDefinition<Service : Any> {
    companion object {
        fun <Service : Any> create(): Builder<Service> {

        }
    }

    interface Builder<Service : Any> {
        fun build(): ServiceDefinition<Service>
    }
}