package de.dasbabypixel.gamelauncher.util.concurrent.locks

expect class ReentrantReadWriteLock : ReadWriteLock {
    constructor()

    override val readLock: Lock
    override val writeLock: Lock
}
