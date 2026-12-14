package de.dasbabypixel.gamelauncher.util.concurrent.locks

interface ReadWriteLock {
    val readLock: Lock
    val writeLock: Lock
}

inline fun <T> ReadWriteLock.withReadLock(crossinline action: () -> T): T = readLock.withLock(action)
inline fun <T> ReadWriteLock.withWriteLock(crossinline action: () -> T): T = writeLock.withLock(action)
