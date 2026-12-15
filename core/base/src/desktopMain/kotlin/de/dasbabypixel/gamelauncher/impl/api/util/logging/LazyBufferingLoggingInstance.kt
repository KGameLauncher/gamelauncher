package de.dasbabypixel.gamelauncher.impl.api.util.logging

import de.dasbabypixel.gamelauncher.impl.api.util.logging.slf4j.MarkerLogger
import de.dasbabypixel.gamelauncher.impl.api.util.logging.slf4j.SLF4JLogger
import de.dasbabypixel.gamelauncher.logging.Logger
import de.dasbabypixel.gamelauncher.logging.LoggingInstance
import de.dasbabypixel.gamelauncher.logging.Marker
import de.dasbabypixel.gamelauncher.logging.SLF4JLoggingInstance
import de.dasbabypixel.gamelauncher.resource.AbstractGameResource
import de.dasbabypixel.gamelauncher.resource.ResourceTracker
import de.dasbabypixel.gamelauncher.util.concurrent.*
import de.dasbabypixel.gamelauncher.util.concurrent.locks.Lock
import de.dasbabypixel.gamelauncher.util.concurrent.locks.ReentrantLock
import de.dasbabypixel.gamelauncher.util.concurrent.locks.withLock
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.MarkerManager
import org.apache.logging.log4j.message.Message
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi

class LazyBufferingLoggingInstance(tracker: ResourceTracker, val future: CompletableFuture<SLF4JLoggingInstance>) :
    AbstractGameResource(tracker), LoggingInstance {
    private val executor = Executors.newWorkStealingPool(tracker, "LoggingLoader")

    override fun getLogger(name: String): LazyBufferingLogger = LazyBufferingLogger(
        this, name, future.thenApplyAsync(executor) { it.getLogger(name) }, 1024u
    )

    override fun getMarker(marker: String): Marker = LazyBufferingMarker(marker)

    override fun withDefaultMarker(
        logger: Logger, marker: Marker
    ): Logger = (logger as LazyBufferingLogger).withDefaultMarker(marker)

    override fun cleanup0(): CompletableFuture<Unit> {
        return executor.cleanupAsync()
    }
}

@OptIn(ExperimentalAtomicApi::class)
class LazyBufferingMarker(val str: String) : Marker {
    val marker: AtomicReference<Marker?> = AtomicReference(null)
}

class Log4jLogger(val marker: org.apache.logging.log4j.Marker?, val logger: org.apache.logging.log4j.Logger)

class WrappedMessage(val threadName: String, val timestamp: Long, val message: Message)

class LogEntry(val thread: Thread, val timestamp: Long, val f: (Logger) -> Unit)

@OptIn(ExperimentalAtomicApi::class)
class LazyBufferingLogger(
    val instance: LazyBufferingLoggingInstance,
    override val name: String,
    val future: CompletableFuture<SLF4JLogger>,
    val maxBufferSize: UInt
) : Logger {
    private var requests: ArrayList<LogEntry>? = ArrayList()
    private val log4jFuture = future.thenApply { Log4jLogger(it.marker(), LogManager.getLogger(it.name)!!) }
    private val requestsDone = CompletableFuture<Unit>()
    private val lock: Lock = ReentrantLock()

    private fun SLF4JLogger.marker(): org.apache.logging.log4j.Marker? {
        return if (l is MarkerLogger) MarkerManager.getMarker(l.marker.name) else null
    }

    init {
        future.thenAccept { logger -> onLoad(logger) }
    }

    fun log() {

    }

    internal fun withDefaultMarker(marker: Marker): LazyBufferingLogger {
        return LazyBufferingLogger(
            instance, name, future.thenApply {
                instance.future.resultNow()!!.withDefaultMarker(it, marker.convert())
            }, 1024u
        )
    }

    private fun Marker.convert(): Marker {
        this as LazyBufferingMarker
        this.marker.load()?.let { return it }
        val instance = instance.future.resultNow()!!
        val m = instance.getMarker(this.str)
        return if (this.marker.compareAndSet(null, m)) m else this.marker.load()!!
    }

    private fun onLoad(logger: Logger) {
        if (!future.isDone) kotlin.error("future should be done by now")
        lock.withLock {
            val requests = this.requests
            if (requests != null) {
                requests.forEach { it.f(logger) }
                this.requests = null
            }
        }
        requestsDone.complete(Unit)
    }

    private fun request(f: (Logger) -> Unit) {
        val timestamp = System.currentTimeMillis()
        if (future.isDone) {
            requestsDone.join()
            f(future.join())
        } else {
            val directlyExecute = lock.withLock {
                if (future.isDone) {
                    true
                } else {
                    val requests = this.requests!!
                    if (requests.size.toUInt() >= maxBufferSize) {
                        true
                    } else {
                        requests.add(LogEntry(currentThread, timestamp, f))
                        false
                    }
                }
            }
            if (directlyExecute) {
                requestsDone.join()
                f(future.join())
            }
        }
    }

    override fun debug(msg: String) = request { it.debug(msg) }

    override fun debug(format: String, arg: Any?) = request { it.debug(format, arg) }

    override fun debug(format: String, arg1: Any?, arg2: Any?) = request { it.debug(format, arg1, arg2) }

    override fun debug(format: String, vararg arguments: Any?) = request { it.debug(format, *arguments) }

    override fun debug(msg: String, t: Throwable) = request { it.debug(msg, t) }

    override fun debug(marker: Marker, msg: String) = request { it.debug(marker.convert(), msg) }

    override fun debug(marker: Marker, format: String, arg: Any?) = request { it.debug(marker.convert(), format, arg) }

    override fun debug(
        marker: Marker, format: String, arg1: Any?, arg2: Any?
    ) = request { it.debug(marker.convert(), format, arg1, arg2) }

    override fun debug(
        marker: Marker, format: String, vararg arguments: Any?
    ) = request { it.debug(marker.convert(), format, *arguments) }

    override fun debug(marker: Marker, msg: String, t: Throwable) = request { it.debug(marker.convert(), msg, t) }

    override fun info(msg: String) = request { it.info(msg) }

    override fun info(format: String, arg: Any?) = request { it.info(format, arg) }

    override fun info(format: String, arg1: Any?, arg2: Any?) = request { it.info(format, arg1, arg2) }

    override fun info(format: String, vararg arguments: Any?) = request { it.info(format, *arguments) }

    override fun info(msg: String, t: Throwable) = request { it.info(msg, t) }

    override fun info(marker: Marker, msg: String) = request { it.info(marker.convert(), msg) }

    override fun info(marker: Marker, format: String, arg: Any?) = request { it.info(marker.convert(), format, arg) }

    override fun info(
        marker: Marker, format: String, arg1: Any?, arg2: Any?
    ) = request { it.info(marker.convert(), format, arg1, arg2) }

    override fun info(
        marker: Marker, format: String, vararg arguments: Any?
    ) = request { it.info(marker.convert(), format, *arguments) }

    override fun info(marker: Marker, msg: String, t: Throwable) = request { it.info(marker.convert(), msg, t) }

    override fun warn(msg: String) = request { it.warn(msg) }

    override fun warn(format: String, arg: Any?) = request { it.warn(format, arg) }

    override fun warn(format: String, arg1: Any?, arg2: Any?) = request { it.warn(format, arg1, arg2) }

    override fun warn(format: String, vararg arguments: Any?) = request { it.warn(format, *arguments) }

    override fun warn(msg: String, t: Throwable) = request { it.warn(msg, t) }

    override fun warn(marker: Marker, msg: String) = request { it.warn(marker.convert(), msg) }

    override fun warn(marker: Marker, format: String, arg: Any?) = request { it.warn(marker.convert(), format, arg) }

    override fun warn(
        marker: Marker, format: String, arg1: Any?, arg2: Any?
    ) = request { it.warn(marker.convert(), format, arg1, arg2) }

    override fun warn(
        marker: Marker, format: String, vararg arguments: Any?
    ) = request { it.warn(marker.convert(), format, *arguments) }

    override fun warn(marker: Marker, msg: String, t: Throwable) = request { it.warn(marker.convert(), msg, t) }

    override fun error(msg: String) = request { it.error(msg) }

    override fun error(format: String, arg: Any?) = request { it.error(format, arg) }

    override fun error(format: String, arg1: Any?, arg2: Any?) = request { it.error(format, arg1, arg2) }

    override fun error(format: String, vararg arguments: Any?) = request { it.error(format, *arguments) }

    override fun error(msg: String, t: Throwable) = request { it.error(msg, t) }

    override fun error(marker: Marker, msg: String) = request { it.error(marker.convert(), msg) }

    override fun error(marker: Marker, format: String, arg: Any?) = request { it.error(marker.convert(), format, arg) }

    override fun error(
        marker: Marker, format: String, arg1: Any?, arg2: Any?
    ) = request { it.error(marker.convert(), format, arg1, arg2) }

    override fun error(
        marker: Marker, format: String, vararg arguments: Any?
    ) = request { it.error(marker.convert(), format, *arguments) }

    override fun error(marker: Marker, msg: String, t: Throwable) = request { it.error(marker.convert(), msg, t) }
}