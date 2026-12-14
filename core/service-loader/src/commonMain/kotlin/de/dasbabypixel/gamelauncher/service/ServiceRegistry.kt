package de.dasbabypixel.gamelauncher.service

import de.dasbabypixel.gamelauncher.util.concurrent.ConcurrentMap
import de.dasbabypixel.gamelauncher.util.concurrent.concurrentHashMap
import de.dasbabypixel.gamelauncher.util.concurrent.locks.ReadWriteLock
import de.dasbabypixel.gamelauncher.util.concurrent.locks.ReentrantReadWriteLock
import de.dasbabypixel.gamelauncher.util.concurrent.locks.withReadLock
import de.dasbabypixel.gamelauncher.util.concurrent.locks.withWriteLock
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.reflect.KClass
import kotlin.reflect.KProperty

@Suppress("UNCHECKED_CAST")
@OptIn(ExperimentalAtomicApi::class)
class ServiceRegistry(
    private val allowMutableRead: Boolean
) : ServiceRegistryLookup(ServiceContextLookup.ANY) {

    constructor() : this(false)

    private val servicesByCls = LookupCache<KClass<out Any>, ServiceEntry<out Any>>()
    private val frozen = AtomicBoolean(false)

    fun <Service : Any> register(
        context: ServiceContext, cls: KClass<Service>, loadFunction: () -> Service
    ): RegisteredService<Service> {
        if (frozen.load()) error("Frozen")
        val registered = RegisteredService(this, context, cls, loadFunction)
        val entry = servicesByCls.getOrLoad(cls) { ServiceEntry(it) } as ServiceEntry<Service>
        entry.register(registered)
        return registered
    }

    inline fun <reified Service : Any> register(noinline loadFunction: () -> Service) =
        register(ServiceContext("default"), Service::class, loadFunction)

    inline fun <reified Service : Any> register(
        identifier: String, noinline loadFunction: () -> Service
    ) = register(ServiceContext(identifier), Service::class, loadFunction)

    fun freeze() {
        if (frozen.load()) error("Frozen")
        frozen.store(true)
        servicesByCls.forEach { it.value.freeze() }
    }

    fun lookup(lookup: ServiceContextLookup): ServiceRegistryLookup = SpecificLookup(lookup)

    fun lookupIdentifier(identifier: String): ServiceRegistryLookup = SpecificLookup(ServiceContextLookup(identifier))

    override fun <Service : Any> entryFor(cls: KClass<Service>): ServiceEntry<Service>? {
        if (!allowMutableRead && !frozen.load()) error("Not frozen")
        return (servicesByCls[cls] as ServiceEntry<Service>?)
            ?: throw IllegalStateException("No Service registered for class")
    }

    private inner class SpecificLookup(lookup: ServiceContextLookup) : ServiceRegistryLookup(lookup) {
        override fun <Service : Any> entryFor(cls: KClass<Service>): ServiceEntry<Service>? {
            return this@ServiceRegistry.entryFor(cls)
        }
    }

    @OptIn(ExperimentalAtomicApi::class)
    class ServiceEntry<K : Any>(val cls: KClass<K>) {
        private val frozen = AtomicBoolean(false)
        private val lock: ReadWriteLock = ReentrantReadWriteLock()
        private val registered: MutableList<RegisteredService<K>> = ArrayList()
        private val loaded: ConcurrentMap<RegisteredService<K>, LoadedService<K>> = concurrentHashMap()

        private val registeredCandidatesLookupCache = LookupCache<ServiceContextLookup, List<RegisteredService<K>>>()
        private val registeredSingleLookupCache = LookupCache<ServiceContextLookup, RegisteredService<K>>()
        private val loadedSingleLookupCache = LookupCache<ServiceContextLookup, LoadedService<K>>()

        fun loadedSingle(lookup: ServiceContextLookup): LoadedService<K> {
            return loadedSingleLookupCache.getOrLoad(lookup) { loaded(registeredSingle(it)) }
        }

        private fun loaded(registered: RegisteredService<K>): LoadedService<K> {
            return this.loaded.computeIfAbsent(registered) { it.load() }
        }

        private fun registeredCandidates(lookup: ServiceContextLookup): List<RegisteredService<K>> {
            return registeredCandidatesLookupCache.getOrLoad(lookup) { lookup ->
                lock.withReadLock {
                    frozen.store(true)
                    registered.filter(lookup::accepts)
                }
            }
        }

        private fun registeredSingle(lookup: ServiceContextLookup): RegisteredService<K> {
            return registeredSingleLookupCache.getOrLoad(lookup) { lookup -> registeredCandidates(lookup).single() }
        }

        fun register(service: RegisteredService<K>) {
            lock.withWriteLock {
                if (frozen.load()) throw IllegalStateException("can't register after service has been fetched or frozen")
                registered.add(service)
            }
        }

        fun freeze() {
            lock.withReadLock {
                frozen.store(true)
            }
        }
    }

    private class LookupCache<K : Any, V : Any> {
        private val cache: ConcurrentMap<K, V> = concurrentHashMap()

        inline fun getOrLoad(key: K, crossinline createInstance: (K) -> V): V {
            cache[key]?.let { return it }
            val v = createInstance(key)
            val existing = cache.putIfAbsent(key, v)
            return existing ?: v
        }

        operator fun get(key: K): V? = cache[key]

        fun forEach(action: (Map.Entry<K, V>) -> Unit) {
            cache.forEach(action)
        }
    }
}

sealed class ServiceRegistryLookup(val lookup: ServiceContextLookup) {
    abstract fun <Service : Any> entryFor(cls: KClass<Service>): ServiceRegistry.ServiceEntry<Service>?

    inline fun <reified Service : Any> singleInstance(): Service {
        return entryFor(Service::class)!!.loadedSingle(lookup).service
    }

    inline operator fun <reified Service : Any> provideDelegate(
        thisRef: Any?, property: KProperty<*>
    ): LoadedService<Service> {
        return entryFor(Service::class)!!.loadedSingle(lookup)
    }
}
