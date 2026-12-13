package dev.inventorytype.pnBedWars.game

import dev.inventorytype.pnBedWars.arena.TeamColor
import java.util.UUID

class GameTeam(val color: TeamColor) {
    val players = mutableSetOf<UUID>()
    var bedAlive = true

    val forge = mutableListOf<Generator>()
    var forgeLevel = 1

    var sharpness = false
    var protection = 0
}