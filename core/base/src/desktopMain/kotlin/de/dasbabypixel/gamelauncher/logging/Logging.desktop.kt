package de.dasbabypixel.gamelauncher.logging

import de.dasbabypixel.gamelauncher.impl.api.util.logging.LazyBufferingLoggingInstance
import de.dasbabypixel.gamelauncher.impl.api.util.logging.slf4j.MarkerLogger
import de.dasbabypixel.gamelauncher.impl.api.util.logging.slf4j.SLF4JLogger
import de.dasbabypixel.gamelauncher.impl.api.util.logging.slf4j.SLF4JMarker
import de.dasbabypixel.gamelauncher.util.concurrent.CompletableFuture
import org.slf4j.LoggerFactory
import org.slf4j.MarkerFactory

var loggingInstanceDirect: LazyBufferingLoggingInstance? = null
actual val loggingInstance: Lazy<LoggingInstance> = lazy(mode = LazyThreadSafetyMode.NONE) { loggingInstanceDirect!! }


class SLF4JLoggingInstance : LoggingInstance {
    override fun getLogger(name: String): SLF4JLogger {
        return SLF4JLogger(LoggerFactory.getLogger(name))
    }

    override fun getMarker(marker: String): SLF4JMarker {
        return SLF4JMarker(MarkerFactory.getMarker(marker))
    }

    override fun withDefaultMarker(
        logger: Logger, marker: Marker
    ): SLF4JLogger {
        return SLF4JLogger(MarkerLogger((logger as SLF4JLogger).l, (marker as SLF4JMarker).m))
    }

    companion object {
        val future = CompletableFuture<SLF4JLoggingInstance>()
    }
}
