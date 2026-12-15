package de.dasbabypixel.gamelauncher.util.concurrent

import de.dasbabypixel.gamelauncher.resource.ResourceTracker
import de.dasbabypixel.gamelauncher.util.ComputerInformation
import de.dasbabypixel.gamelauncher.util.availableCores

object Executors

expect fun Executors.newWorkStealingPool(
    tracker: ResourceTracker, name: String, parallelism: UInt = ComputerInformation.availableCores()
): ExecutorService
