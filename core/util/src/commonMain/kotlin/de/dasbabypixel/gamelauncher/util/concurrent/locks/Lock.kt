package de.dasbabypixel.gamelauncher.util.concurrent.locks

interface Lock {
    fun lock()

    @Throws(InterruptedException::class)
    fun lockInterruptibly()

    fun tryLock(): Boolean

    @Throws(InterruptedException::class)
    fun tryLock(timeNanos: Long): Boolean

    fun unlock()

    fun newCondition(): Condition
}

inline fun <T> Lock.withLock(crossinline action: () -> T): T {
    this.lock()
    try {
        return action()
    } finally {
        this.unlock()
    }
}
