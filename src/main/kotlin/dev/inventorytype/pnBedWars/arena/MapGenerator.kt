package dev.inventorytype.pnBedWars.arena

import org.bukkit.util.Vector

data class MapGenerator(
    val type: GeneratorType,
    val position: Vector,
)