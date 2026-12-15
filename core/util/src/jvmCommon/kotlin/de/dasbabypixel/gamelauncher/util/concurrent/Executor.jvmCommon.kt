package de.dasbabypixel.gamelauncher.util.concurrent

import de.dasbabypixel.gamelauncher.resource.GameResource
import de.dasbabypixel.gamelauncher.util.function.GameCallable
import de.dasbabypixel.gamelauncher.util.function.GameRunnable

actual interface Executor : java.util.concurrent.Executor {
    actual fun submitGR(runnable: GameRunnable): CompletableFuture<Unit>

    actual fun <T> submitGC(callable: GameCallable<T>): CompletableFuture<T>

    override fun execute(p0: Runnable)
}

actual interface ExecutorService : Executor, GameResource {
    actual fun shutdown()
    fun cleanupAsync(): CompletableFuture<Unit>
}
