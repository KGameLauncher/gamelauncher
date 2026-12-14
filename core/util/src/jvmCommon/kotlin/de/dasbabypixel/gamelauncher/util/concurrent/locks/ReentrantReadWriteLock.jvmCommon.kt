package de.dasbabypixel.gamelauncher.util.concurrent.locks

import java.util.concurrent.locks.ReentrantReadWriteLock

actual class ReentrantReadWriteLock : ReadWriteLock {
    private val backend = ReentrantReadWriteLock()

    actual override val readLock: Lock = LockWrapper(backend.readLock())
    actual override val writeLock: Lock = LockWrapper(backend.writeLock())
}
