package de.dasbabypixel.gamelauncher.util.concurrent.locks

expect class ReentrantLock : Lock {
    constructor()

    override fun lock()
    override fun lockInterruptibly()
    override fun tryLock(): Boolean
    override fun tryLock(timeNanos: Long): Boolean
    override fun unlock()
    override fun newCondition(): Condition
}
