package dev.inventorytype.pnBedWars.game

import dev.inventorytype.pnBedWars.arena.Arena
import org.bukkit.World
import org.bukkit.plugin.Plugin
import java.util.UUID

class GameManager(private val plugin: Plugin) {
    private val games = mutableMapOf<String, Game>()

    fun join(arena: Arena, player: UUID): Boolean {
        if (games.values.any { it.has(player) }) return false   // уже в какой-то игре
        val game = games[arena.name] ?: return false            // игра не запущена
        return game.join(player)
    }

    fun leave(player: UUID): Boolean = games.values.any { it.leave(player) }

    fun info(arena: Arena): String = games[arena.name]?.teamsInfo() ?: "Игра не запущена"

    fun gameOf(player: UUID): Game? = games.values.firstOrNull { it.has(player) }

    fun gameIn(world: World): Game? = games[world.name.removePrefix("bw_")]

    fun forceStart(arena: Arena): Boolean {
        val game = games[arena.name] ?: return false
        return game.forceStart()
    }

    fun start(arena: Arena): Boolean {
        if (games.containsKey(arena.name)) return false
        val game = Game(plugin, arena) { games.remove(arena.name) }
        if (!game.start()) return false
        games[arena.name] = game
        return true
    }

    fun stop(arena: Arena): Boolean {
        if (!games.containsKey(arena.name)) return false
        games.remove(arena.name)!!.stop()
        return true
    }

    fun stopAll() {
        games.values.forEach(Game::stop)
        games.clear()
    }

    fun running(): Set<String> = games.keys

}