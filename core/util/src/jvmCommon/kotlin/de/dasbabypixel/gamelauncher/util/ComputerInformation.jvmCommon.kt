package de.dasbabypixel.gamelauncher.util

private val availableCores: UInt = Runtime.getRuntime().availableProcessors().toUInt()

actual fun ComputerInformation.availableCores(): UInt = availableCores
