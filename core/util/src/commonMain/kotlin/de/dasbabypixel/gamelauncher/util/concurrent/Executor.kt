package de.dasbabypixel.gamelauncher.util.concurrent

import de.dasbabypixel.gamelauncher.util.function.GameCallable
import de.dasbabypixel.gamelauncher.util.function.GameRunnable

@Suppress("RedundantModalityModifier")
expect interface Executor {
    abstract fun submitGR(runnable: GameRunnable): CompletableFuture<Unit>
    abstract fun <T> submitGC(callable: GameCallable<T>): CompletableFuture<T>
}

expect interface ExecutorService : Executor {
    fun shutdown()
}