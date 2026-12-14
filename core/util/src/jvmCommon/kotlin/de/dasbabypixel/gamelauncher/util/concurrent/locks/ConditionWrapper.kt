package de.dasbabypixel.gamelauncher.util.concurrent.locks

@JvmInline
value class ConditionWrapper(val backend: java.util.concurrent.locks.Condition) : Condition {
    override fun await() {
        backend.await()
    }

    override fun awaitUninterruptibly() {
        backend.awaitUninterruptibly()
    }

    override fun awaitNanos(nanosTimeout: Long) {
        backend.awaitNanos(nanosTimeout)
    }

    override fun signal() {
        backend.signal()
    }

    override fun signalAll() {
        backend.signalAll()
    }
}
