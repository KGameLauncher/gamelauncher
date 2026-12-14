package de.dasbabypixel.gamelauncher.logging

import de.dasbabypixel.gamelauncher.util.concurrent.CompletableFuture

class LazyBufferingLoggingInstance(val future: CompletableFuture<LoggingInstance>) : LoggingInstance {
    override fun getLogger(name: String): Logger {
        TODO("Not yet implemented")
    }

    override fun getMarker(marker: String): Marker {
        TODO("Not yet implemented")
    }

    override fun withDefaultMarker(
        logger: Logger, marker: Marker
    ): Logger {
        TODO("Not yet implemented")
    }
}

class LazyBufferingLogger(val instance: LazyBufferingLoggingInstance, override val name: String) : Logger {
    override fun debug(msg: String) {
        TODO("Not yet implemented")
    }

    override fun debug(format: String, arg: Any?) {
        TODO("Not yet implemented")
    }

    override fun debug(format: String, arg1: Any?, arg2: Any?) {
        TODO("Not yet implemented")
    }

    override fun debug(format: String, vararg arguments: Any?) {
        TODO("Not yet implemented")
    }

    override fun debug(msg: String, t: Throwable) {
        TODO("Not yet implemented")
    }

    override fun debug(marker: Marker, msg: String) {
        TODO("Not yet implemented")
    }

    override fun debug(marker: Marker, format: String, arg: Any?) {
        TODO("Not yet implemented")
    }

    override fun debug(
        marker: Marker, format: String, arg1: Any?, arg2: Any?
    ) {
        TODO("Not yet implemented")
    }

    override fun debug(
        marker: Marker, format: String, vararg arguments: Any?
    ) {
        TODO("Not yet implemented")
    }

    override fun debug(marker: Marker, msg: String, t: Throwable) {
        TODO("Not yet implemented")
    }

    override fun info(msg: String) {
        TODO("Not yet implemented")
    }

    override fun info(format: String, arg: Any?) {
        TODO("Not yet implemented")
    }

    override fun info(format: String, arg1: Any?, arg2: Any?) {
        TODO("Not yet implemented")
    }

    override fun info(format: String, vararg arguments: Any?) {
        TODO("Not yet implemented")
    }

    override fun info(msg: String, t: Throwable) {
        TODO("Not yet implemented")
    }

    override fun info(marker: Marker, msg: String) {
        TODO("Not yet implemented")
    }

    override fun info(marker: Marker, format: String, arg: Any?) {
        TODO("Not yet implemented")
    }

    override fun info(
        marker: Marker, format: String, arg1: Any?, arg2: Any?
    ) {
        TODO("Not yet implemented")
    }

    override fun info(
        marker: Marker, format: String, vararg arguments: Any?
    ) {
        TODO("Not yet implemented")
    }

    override fun info(marker: Marker, msg: String, t: Throwable) {
        TODO("Not yet implemented")
    }

    override fun warn(msg: String) {
        TODO("Not yet implemented")
    }

    override fun warn(format: String, arg: Any?) {
        TODO("Not yet implemented")
    }

    override fun warn(format: String, arg1: Any?, arg2: Any?) {
        TODO("Not yet implemented")
    }

    override fun warn(format: String, vararg arguments: Any?) {
        TODO("Not yet implemented")
    }

    override fun warn(msg: String, t: Throwable) {
        TODO("Not yet implemented")
    }

    override fun warn(marker: Marker, msg: String) {
        TODO("Not yet implemented")
    }

    override fun warn(marker: Marker, format: String, arg: Any?) {
        TODO("Not yet implemented")
    }

    override fun warn(
        marker: Marker, format: String, arg1: Any?, arg2: Any?
    ) {
        TODO("Not yet implemented")
    }

    override fun warn(
        marker: Marker, format: String, vararg arguments: Any?
    ) {
        TODO("Not yet implemented")
    }

    override fun warn(marker: Marker, msg: String, t: Throwable) {
        TODO("Not yet implemented")
    }

    override fun error(msg: String) {
        TODO("Not yet implemented")
    }

    override fun error(format: String, arg: Any?) {
        TODO("Not yet implemented")
    }

    override fun error(format: String, arg1: Any?, arg2: Any?) {
        TODO("Not yet implemented")
    }

    override fun error(format: String, vararg arguments: Any?) {
        TODO("Not yet implemented")
    }

    override fun error(msg: String, t: Throwable) {
        TODO("Not yet implemented")
    }

    override fun error(marker: Marker, msg: String) {
        TODO("Not yet implemented")
    }

    override fun error(marker: Marker, format: String, arg: Any?) {
        TODO("Not yet implemented")
    }

    override fun error(
        marker: Marker, format: String, arg1: Any?, arg2: Any?
    ) {
        TODO("Not yet implemented")
    }

    override fun error(
        marker: Marker, format: String, vararg arguments: Any?
    ) {
        TODO("Not yet implemented")
    }

    override fun error(marker: Marker, msg: String, t: Throwable) {
        TODO("Not yet implemented")
    }

}