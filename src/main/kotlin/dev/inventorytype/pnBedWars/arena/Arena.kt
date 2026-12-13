package dev.inventorytype.pnBedWars.arena

import org.bukkit.util.Vector

data class Arena(
    val name: String,
    val worldName: String,
    val lobby: Vector,
    val minPlayers: Int,
    val teamSize: Int,
    val voidY: Double,
    val maxY: Int,
    val protectRadius: Double,
    val bases: List<TeamBase>,
    val generators: List<MapGenerator>,
)