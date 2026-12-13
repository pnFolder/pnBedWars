package dev.inventorytype.pnBedWars.arena

import org.bukkit.util.Vector

data class TeamBase(
    val color: TeamColor,
    val spawn: Vector,
    val bed: Vector,
    val generator: Vector,
    val shop: Vector,
    val upgrades: Vector,
)