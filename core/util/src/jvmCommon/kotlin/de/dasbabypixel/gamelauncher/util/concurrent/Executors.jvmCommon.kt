package de.dasbabypixel.gamelauncher.util.concurrent

import de.dasbabypixel.gamelauncher.resource.AbstractGameResource
import de.dasbabypixel.gamelauncher.resource.ResourceTracker
import de.dasbabypixel.gamelauncher.util.function.GameCallable
import de.dasbabypixel.gamelauncher.util.function.GameRunnable
import de.dasbabypixel.gamelauncher.util.function.toCallable
import java.util.concurrent.ForkJoinPool
import java.util.concurrent.ForkJoinWorkerThread
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

import java.lang.Thread as JThread

actual fun Executors.newWorkStealingPool(tracker: ResourceTracker, name: String, parallelism: UInt): ExecutorService {
    val idCtr = AtomicInteger(0)
    return ForkJoinPool(parallelism.toInt(), {
        ForkJoinPool.defaultForkJoinWorkerThreadFactory.newThread(it)
            .also { t -> t.name = "$name-${idCtr.incrementAndGet()}" }
    }, null, true).wrap(tracker)
}

fun java.util.concurrent.ExecutorService.wrap(tracker: ResourceTracker): ExecutorService {
    return object : AbstractGameResource(tracker), ExecutorService {
        override fun shutdown() {
            this@wrap.shutdown()
        }

        override fun submitGR(runnable: GameRunnable): CompletableFuture<Unit> = submitGC { runnable() }

        override fun <T> submitGC(callable: GameCallable<T>): CompletableFuture<T> {
            return CompletableFuture<T>().apply {
                execute {
                    try {
                        complete(callable())
                    } catch (t: Throwable) {
                        completeExceptionally(t)
                    }
                }
            }
        }

        override fun execute(p0: Runnable) {
            this@wrap.execute(p0)
        }

        override fun cleanup0(): CompletableFuture<Unit> {
            shutdown()
            val future = CompletableFuture<Unit>()
            JThread.startVirtualThread {
                try {
                    this@wrap.awaitTermination(Long.MAX_VALUE, TimeUnit.MILLISECONDS)
                    future.complete(Unit)
                } catch (t: Throwable) {
                    future.completeExceptionally(t)
                }
            }
            return future
        }
    }
}

fun java.util.concurrent.Executor.wrap(): Executor {
    return object : Executor {
        override fun submitGR(runnable: GameRunnable): CompletableFuture<Unit> {
            return submitGC(runnable.toCallable())
        }

        override fun <T> submitGC(callable: GameCallable<T>): CompletableFuture<T> {
            return CompletableFuture<T>().apply {
                this@wrap.execute {
                    try {
                        complete(callable())
                    } catch (t: Throwable) {
                        completeExceptionally(t)
                    }
                }
            }
        }

        override fun execute(p0: Runnable) {
            this@wrap.execute(p0)
        }
    }
}
