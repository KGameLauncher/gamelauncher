package de.dasbabypixel.gamelauncher.util.concurrent.locks

interface Condition {
    @Throws(InterruptedException::class)
    fun await()

    fun awaitUninterruptibly()

    @Throws(InterruptedException::class)
    fun awaitNanos(nanosTimeout: Long)

    fun signal()

    fun signalAll()
}