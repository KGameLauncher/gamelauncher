package de.dasbabypixel.gamelauncher.logging

import de.dasbabypixel.gamelauncher.impl.api.util.logging.LazyBufferingLogger
import de.dasbabypixel.gamelauncher.impl.api.util.logging.log4j.Log4jLevels
import de.dasbabypixel.gamelauncher.impl.api.util.logging.slf4j.MarkerLogger
import de.dasbabypixel.gamelauncher.impl.api.util.logging.slf4j.SLF4JLogger
import de.dasbabypixel.gamelauncher.util.concurrent.currentThread
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Marker
import org.apache.logging.log4j.MarkerManager
import org.apache.logging.log4j.core.impl.Log4jLogEvent
import org.apache.logging.log4j.message.Message
import org.apache.logging.log4j.message.SimpleMessage
import org.apache.logging.log4j.message.TimestampMessage
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.io.PrintStream
import java.util.concurrent.CompletableFuture

private val walker = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE)
private val osc = LoggingPrintStream.OutputStreamConverter::class.java.name
private val drop = listOf(
    OutputStream::class,
    PrintStream::class,
    OutputStreamWriter::class,
    Throwable::class,
    ThreadGroup::class
).map { it.java.name }
    .plus(listOf("sun.nio.cs.StreamEncoder", $$"java.lang.Throwable$WrappedPrintStream"))
    .toSet()

class Msg(private val timestamp: Long, msg: String) : SimpleMessage(msg), TimestampMessage {
    override fun getTimestamp(): Long = timestamp
}

actual operator fun PlatformLoggingInstance.Companion.invoke(
    logger: Logger, printLocation: Boolean
): PlatformLoggingInstance = object : PlatformLoggingInstance {
    val loggerLog4jFuture = SLF4JLoggingInstance.future.thenApply { LogManager.getLogger(logger.name)!! }
    val loggerFuture = if (logger is LazyBufferingLogger) {
        logger.future
    } else CompletableFuture.completedFuture(logger as SLF4JLogger)

    private fun SLF4JLogger.marker(): Marker? {
        return if (l is MarkerLogger) MarkerManager.getMarker(l.marker.name) else null
    }

    override fun log(msg: String) {
        val timestamp = System.currentTimeMillis()
        val location = findCaller()
        val threadName = currentThread.name
        Log4jLogEvent.newBuilder().setTimeMillis(timestamp).setThreadName(threadName)
        if (this.loggerFuture.isDone) {
            val slf4jLogger = this.loggerFuture.resultNow()
            val log4jLogger = this.loggerLog4jFuture.join()

            log4jLogger.atLevel(Log4jLevels.PRINT_STREAM).withMarker(slf4jLogger.marker()).withLocation(location)
                .log(Msg(timestamp, msg) as Message)
        } else {
            this.loggerFuture.thenAccept { slf4jLogger ->
                val log4jLogger = this.loggerLog4jFuture.join()

                log4jLogger.atLevel(Log4jLevels.PRINT_STREAM).withMarker(slf4jLogger.marker()).withLocation(location)
                    .log(Msg(timestamp, msg) as Message)
            }
        }
    }

    private fun findCaller(): StackTraceElement {
        return walker.walk { s ->
            s.dropWhile { f ->
                f.className != osc
            }.dropWhile { f ->
                f.className == osc
            }.dropWhile { f ->
                drop.contains(f.className)
            }.findFirst()
        }.map { it.toStackTraceElement() }.orElseThrow()
    }
}