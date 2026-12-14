package de.dasbabypixel.gamelauncher.util.concurrent.locks

import java.util.concurrent.TimeUnit

@JvmInline
value class LockWrapper(val backend: java.util.concurrent.locks.Lock) : Lock {
    override fun lock() = backend.lock()

    override fun lockInterruptibly() = backend.lockInterruptibly()

    override fun tryLock(): Boolean = backend.tryLock()

    override fun tryLock(timeNanos: Long): Boolean = backend.tryLock(timeNanos, TimeUnit.NANOSECONDS)

    override fun unlock() = backend.unlock()

    override fun newCondition(): Condition = ConditionWrapper(backend.newCondition())
}
