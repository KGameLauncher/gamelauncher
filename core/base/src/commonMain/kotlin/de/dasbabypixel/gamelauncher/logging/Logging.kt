@file:Suppress("NOTHING_TO_INLINE")

package de.dasbabypixel.gamelauncher.logging

expect val loggingInstance: Lazy<LoggingInstance>

inline fun <reified T : Any> T.getLogger(): Lazy<Logger> = lazy { loggingInstance.value.getLogger<T>() }
inline fun <reified T : Any> T.getLogger(marker: String): Lazy<Logger> =
    lazy { loggingInstance.value.getLogger<T>(marker) }


inline fun getMarker(marker: String): Lazy<Marker> {
    return lazy { loggingInstance.value.getMarker(marker) }
}

inline fun Logger.withDefaultMarker(marker: String): Logger = withDefaultMarker(getMarker(marker))
inline fun Logger.withDefaultMarker(marker: Marker): Logger = loggingInstance.value.withDefaultMarker(this, marker)
inline fun Logger.withDefaultMarker(marker: Lazy<Marker>) = withDefaultMarker(marker.value)

inline fun Lazy<Logger>.withDefaultMarker(marker: String): Lazy<Logger> = withDefaultMarker(getMarker(marker))
inline fun Lazy<Logger>.withDefaultMarker(marker: Marker): Lazy<Logger> =
    lazy { loggingInstance.value.withDefaultMarker(value, marker) }

inline fun Lazy<Logger>.withDefaultMarker(marker: Lazy<Marker>): Lazy<Logger> =
    lazy { loggingInstance.value.withDefaultMarker(value, marker.value) }
