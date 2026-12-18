package de.dasbabypixel.gamelauncher.impl.api.util.logging

import de.dasbabypixel.gamelauncher.impl.api.util.logging.slf4j.MarkerLogger
import de.dasbabypixel.gamelauncher.impl.api.util.logging.slf4j.SLF4JLogger
import de.dasbabypixel.gamelauncher.logging.Logger
import de.dasbabypixel.gamelauncher.logging.LoggingInstance
import de.dasbabypixel.gamelauncher.logging.Marker
import de.dasbabypixel.gamelauncher.logging.SLF4JLoggingInstance
import de.dasbabypixel.gamelauncher.resource.AbstractGameResource
import de.dasbabypixel.gamelauncher.resource.ResourceTracker
import de.dasbabypixel.gamelauncher.util.concurrent.CompletableFuture
import de.dasbabypixel.gamelauncher.util.concurrent.Executors
import de.dasbabypixel.gamelauncher.util.concurrent.currentThread
import de.dasbabypixel.gamelauncher.util.concurrent.locks.Lock
import de.dasbabypixel.gamelauncher.util.concurrent.locks.ReentrantLock
import de.dasbabypixel.gamelauncher.util.concurrent.locks.withLock
import de.dasbabypixel.gamelauncher.util.concurrent.newWorkStealingPool
import org.apache.logging.log4j.Level
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.MarkerManager
import org.apache.logging.log4j.core.impl.Log4jLogEvent
import org.apache.logging.log4j.message.ParameterizedMessage
import org.apache.logging.log4j.message.SimpleMessage
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi

class LazyBufferingLoggingInstance(tracker: ResourceTracker, val future: CompletableFuture<SLF4JLoggingInstance>) :
    AbstractGameResource(tracker), LoggingInstance {
    private val executor = Executors.newWorkStealingPool(tracker, "LoggingLoader")

    override fun getLogger(name: String): LazyBufferingLogger =
        LazyBufferingLogger(this, name, future.thenApplyAsync(executor) { it.getLogger(name) }, 4096u)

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

class Log4jLogger(val marker: org.apache.logging.log4j.Marker?, val logger: org.apache.logging.log4j.core.Logger)

class LogEntry(val logFunction: (Log4jLogger) -> Unit)

@OptIn(ExperimentalAtomicApi::class)
class LazyBufferingLogger(
    val instance: LazyBufferingLoggingInstance,
    override val name: String,
    val future: CompletableFuture<SLF4JLogger>,
    val maxBufferSize: UInt
) : Logger {
    private var requests: ArrayList<LogEntry>? = ArrayList()
    val log4jFuture = future.thenApply {
        Log4jLogger(it.marker(), LogManager.getLogger(it.name) as org.apache.logging.log4j.core.Logger)
    }
    private val requestsDone = CompletableFuture<Unit>()
    private val lock: Lock = ReentrantLock()

    private fun SLF4JLogger.marker(): org.apache.logging.log4j.Marker? {
        return if (l is MarkerLogger) MarkerManager.getMarker(l.marker.name) else null
    }

    init {
        log4jFuture.thenAccept { logger -> onLoad(logger) }
    }

    private inline fun log(
        level: Level,
        m: LazyBufferingMarker? = null,
        crossinline directLogger: (org.apache.logging.log4j.Logger, org.apache.logging.log4j.Marker?) -> Unit,
        crossinline lazyLogger: (Log4jLogEvent.Builder) -> Unit
    ) {
        if (log4jFuture.isDone) {
            val logger = log4jFuture.resultNow()
            val marker = m?.let { MarkerManager.getMarker(it.str)!! } ?: logger.marker
            if (logger.logger.isEnabled(level, marker)) {
                directLogger(logger.logger, marker)
            }
        } else {
            val thread = currentThread
            val threadName = thread.name
            val timestamp = System.currentTimeMillis()

            val runner: (Log4jLogger) -> Unit = { logger ->
                val marker = m?.let { MarkerManager.getMarker(it.str)!! } ?: logger.marker
                if (logger.logger.isEnabled(level, marker)) {
                    val builder = Log4jLogEvent.newBuilder()
                        .setLevel(level)
                        .setThreadName(threadName)
                        .setMarker(marker)
                        .setTimeMillis(timestamp)
                        .setIncludeLocation(false)
                        .setLoggerName(logger.logger.name)

                    lazyLogger(builder)

                    logger.logger.get().log(builder.build())
                }
            }

            val bufferFull = lock.withLock {
                if (future.isDone) {
                    true
                } else {
                    val requests = this.requests!!
                    if (requests.size.toUInt() >= maxBufferSize) {
                        true
                    } else {
                        requests.add(LogEntry(runner))
                        false
                    }
                }
            }
            if (bufferFull) {
                requestsDone.join()
                runner(log4jFuture.join())
            }
        }
    }

    private fun onLoad(logger: Log4jLogger) {
        if (!future.isDone) kotlin.error("future should be done by now")
        lock.withLock {
            val requests = this.requests
            if (requests != null) {
                requests.forEach { it.logFunction(logger) }
                this.requests = null
            }
        }
        requestsDone.complete(Unit)
    }

    internal fun withDefaultMarker(marker: Marker): LazyBufferingLogger {
        return LazyBufferingLogger(instance, name, future.thenApply {
            instance.future.resultNow()!!.withDefaultMarker(it, marker.convert())
        }, 1024u)
    }

    private fun Marker.convert(): Marker {
        this as LazyBufferingMarker
        this.marker.load()?.let { return it }
        val instance = instance.future.resultNow()!!
        val m = instance.getMarker(this.str)
        return if (this.marker.compareAndSet(null, m)) m else this.marker.load()!!
    }

    override fun debug(msg: String) =
        log(Level.DEBUG, null, { l, m -> l.debug(m, msg) }, { it.setMessage(SimpleMessage(msg)) })

    override fun debug(format: String, arg: Any?) = log(Level.DEBUG,
        null,
        { l, m -> l.debug(m, format, arg) },
        { it.setMessage(ParameterizedMessage(format, arg)) })

    override fun debug(format: String, arg1: Any?, arg2: Any?) =
        log(Level.DEBUG, null, { l, m -> l.debug(m, format, arg1, arg2) }, {
            it.setMessage(ParameterizedMessage(format, arg1, arg2))
        })

    override fun debug(format: String, vararg arguments: Any?) =
        log(Level.DEBUG, null, { l, m -> l.debug(m, format, *arguments) }, {
            it.setMessage(ParameterizedMessage(format, arguments))
        })

    override fun debug(msg: String, t: Throwable) =
        log(Level.DEBUG, null, { l, m -> l.debug(m, msg, t) }, { it.setMessage(SimpleMessage(msg)).setThrown(t) })

    override fun debug(marker: Marker, msg: String) =
        log(Level.DEBUG, marker as LazyBufferingMarker, { l, m -> l.debug(m, msg) }, {
            it.setMessage(SimpleMessage(msg))
        })

    override fun debug(marker: Marker, format: String, arg: Any?) =
        log(Level.DEBUG, marker as LazyBufferingMarker, { l, m -> l.debug(m, format, arg) }, {
            it.setMessage(ParameterizedMessage(format, arg))
        })

    override fun debug(
        marker: Marker, format: String, arg1: Any?, arg2: Any?
    ) = log(Level.DEBUG, marker as LazyBufferingMarker, { l, m -> l.debug(m, format, arg1, arg2) }, {
        it.setMessage(ParameterizedMessage(format, arg1, arg2))
    })

    override fun debug(
        marker: Marker, format: String, vararg arguments: Any?
    ) = log(Level.DEBUG, marker as LazyBufferingMarker, { l, m -> l.debug(m, format, *arguments) }, {
        it.setMessage(ParameterizedMessage(format, *arguments))
    })

    override fun debug(marker: Marker, msg: String, t: Throwable) =
        log(Level.DEBUG, marker as LazyBufferingMarker, { l, m -> l.debug(m, msg, t) }, {
            it.setMessage(SimpleMessage(msg)).setThrown(t)
        })

    override fun info(msg: String) =
        log(Level.INFO, null, { l, m -> l.info(m, msg) }, { it.setMessage(SimpleMessage(msg)) })

    override fun info(format: String, arg: Any?) =
        log(Level.INFO, null, { l, m -> l.info(m, format, arg) }, { it.setMessage(ParameterizedMessage(format, arg)) })

    override fun info(format: String, arg1: Any?, arg2: Any?) =
        log(Level.INFO, null, { l, m -> l.info(m, format, arg1, arg2) }, {
            it.setMessage(ParameterizedMessage(format, arg1, arg2))
        })

    override fun info(format: String, vararg arguments: Any?) =
        log(Level.INFO, null, { l, m -> l.info(m, format, *arguments) }, {
            it.setMessage(ParameterizedMessage(format, arguments))
        })

    override fun info(msg: String, t: Throwable) =
        log(Level.INFO, null, { l, m -> l.info(m, msg, t) }, { it.setMessage(SimpleMessage(msg)).setThrown(t) })

    override fun info(marker: Marker, msg: String) =
        log(Level.INFO, marker as LazyBufferingMarker, { l, m -> l.info(m, msg) }, {
            it.setMessage(SimpleMessage(msg))
        })

    override fun info(marker: Marker, format: String, arg: Any?) =
        log(Level.INFO, marker as LazyBufferingMarker, { l, m -> l.info(m, format, arg) }, {
            it.setMessage(ParameterizedMessage(format, arg))
        })

    override fun info(
        marker: Marker, format: String, arg1: Any?, arg2: Any?
    ) = log(Level.INFO, marker as LazyBufferingMarker, { l, m -> l.info(m, format, arg1, arg2) }, {
        it.setMessage(ParameterizedMessage(format, arg1, arg2))
    })

    override fun info(
        marker: Marker, format: String, vararg arguments: Any?
    ) = log(Level.INFO, marker as LazyBufferingMarker, { l, m -> l.info(m, format, *arguments) }, {
        it.setMessage(ParameterizedMessage(format, *arguments))
    })

    override fun info(marker: Marker, msg: String, t: Throwable) =
        log(Level.INFO, marker as LazyBufferingMarker, { l, m -> l.info(m, msg, t) }, {
            it.setMessage(SimpleMessage(msg)).setThrown(t)
        })


    override fun warn(msg: String) =
        log(Level.WARN, null, { l, m -> l.warn(m, msg) }, { it.setMessage(SimpleMessage(msg)) })

    override fun warn(format: String, arg: Any?) =
        log(Level.WARN, null, { l, m -> l.warn(m, format, arg) }, { it.setMessage(ParameterizedMessage(format, arg)) })

    override fun warn(format: String, arg1: Any?, arg2: Any?) =
        log(Level.WARN, null, { l, m -> l.warn(m, format, arg1, arg2) }, {
            it.setMessage(ParameterizedMessage(format, arg1, arg2))
        })

    override fun warn(format: String, vararg arguments: Any?) =
        log(Level.WARN, null, { l, m -> l.warn(m, format, *arguments) }, {
            it.setMessage(ParameterizedMessage(format, arguments))
        })

    override fun warn(msg: String, t: Throwable) =
        log(Level.WARN, null, { l, m -> l.warn(m, msg, t) }, { it.setMessage(SimpleMessage(msg)).setThrown(t) })

    override fun warn(marker: Marker, msg: String) =
        log(Level.WARN, marker as LazyBufferingMarker, { l, m -> l.warn(m, msg) }, {
            it.setMessage(SimpleMessage(msg))
        })

    override fun warn(marker: Marker, format: String, arg: Any?) =
        log(Level.WARN, marker as LazyBufferingMarker, { l, m -> l.warn(m, format, arg) }, {
            it.setMessage(ParameterizedMessage(format, arg))
        })

    override fun warn(
        marker: Marker, format: String, arg1: Any?, arg2: Any?
    ) = log(Level.WARN, marker as LazyBufferingMarker, { l, m -> l.warn(m, format, arg1, arg2) }, {
        it.setMessage(ParameterizedMessage(format, arg1, arg2))
    })

    override fun warn(
        marker: Marker, format: String, vararg arguments: Any?
    ) = log(Level.WARN, marker as LazyBufferingMarker, { l, m -> l.warn(m, format, *arguments) }, {
        it.setMessage(ParameterizedMessage(format, *arguments))
    })

    override fun warn(marker: Marker, msg: String, t: Throwable) =
        log(Level.WARN, marker as LazyBufferingMarker, { l, m -> l.warn(m, msg, t) }, {
            it.setMessage(SimpleMessage(msg)).setThrown(t)
        })

    override fun error(msg: String) =
        log(Level.ERROR, null, { l, m -> l.error(m, msg) }, { it.setMessage(SimpleMessage(msg)) })

    override fun error(format: String, arg: Any?) = log(Level.ERROR,
        null,
        { l, m -> l.error(m, format, arg) },
        { it.setMessage(ParameterizedMessage(format, arg)) })

    override fun error(format: String, arg1: Any?, arg2: Any?) =
        log(Level.ERROR, null, { l, m -> l.error(m, format, arg1, arg2) }, {
            it.setMessage(ParameterizedMessage(format, arg1, arg2))
        })

    override fun error(format: String, vararg arguments: Any?) =
        log(Level.ERROR, null, { l, m -> l.error(m, format, *arguments) }, {
            it.setMessage(ParameterizedMessage(format, arguments))
        })

    override fun error(msg: String, t: Throwable) =
        log(Level.ERROR, null, { l, m -> l.error(m, msg, t) }, { it.setMessage(SimpleMessage(msg)).setThrown(t) })

    override fun error(marker: Marker, msg: String) =
        log(Level.ERROR, marker as LazyBufferingMarker, { l, m -> l.error(m, msg) }, {
            it.setMessage(SimpleMessage(msg))
        })

    override fun error(marker: Marker, format: String, arg: Any?) =
        log(Level.ERROR, marker as LazyBufferingMarker, { l, m -> l.error(m, format, arg) }, {
            it.setMessage(ParameterizedMessage(format, arg))
        })

    override fun error(
        marker: Marker, format: String, arg1: Any?, arg2: Any?
    ) = log(Level.ERROR, marker as LazyBufferingMarker, { l, m -> l.error(m, format, arg1, arg2) }, {
        it.setMessage(ParameterizedMessage(format, arg1, arg2))
    })

    override fun error(
        marker: Marker, format: String, vararg arguments: Any?
    ) = log(Level.ERROR, marker as LazyBufferingMarker, { l, m -> l.error(m, format, *arguments) }, {
        it.setMessage(ParameterizedMessage(format, *arguments))
    })

    override fun error(marker: Marker, msg: String, t: Throwable) =
        log(Level.ERROR, marker as LazyBufferingMarker, { l, m -> l.error(m, msg, t) }, {
            it.setMessage(SimpleMessage(msg)).setThrown(t)
        })
}