package de.dasbabypixel.gamelauncher.util.concurrent.locks

import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock

actual class ReentrantLock(val backend: ReentrantLock) : Lock {
    actual constructor() : this(ReentrantLock())

    actual override fun lock() {
        backend.lock()
    }

    actual override fun lockInterruptibly() {
        backend.lockInterruptibly()
    }

    actual override fun tryLock(): Boolean {
        return backend.tryLock()
    }

    actual override fun tryLock(timeNanos: Long): Boolean {
        return backend.tryLock(timeNanos, TimeUnit.NANOSECONDS)
    }

    actual override fun unlock() {
        backend.unlock()
    }

    actual override fun newCondition(): Condition {
        return ConditionWrapper(backend.newCondition())
    }
}