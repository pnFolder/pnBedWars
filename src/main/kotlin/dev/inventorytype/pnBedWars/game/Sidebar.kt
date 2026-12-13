package dev.inventorytype.pnBedWars.game

import io.papermc.paper.scoreboard.numbers.NumberFormat
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.scoreboard.Criteria
import org.bukkit.scoreboard.DisplaySlot

object Sidebar {
    fun show(player: Player, teams: List<GameTeam>) {
        val board = Bukkit.getScoreboardManager().newScoreboard
        val objective = board.registerNewObjective("bw", Criteria.DUMMY, Component.text("BedWars"))
        objective.displaySlot = DisplaySlot.SIDEBAR
        objective.numberFormat(NumberFormat.blank())        // убирает цифры справа

        teams.forEachIndexed { index, team ->
            val bed = if (team.bedAlive) "✔" else "✘"
            objective.getScore("${team.color}: $bed ${team.players.size}").score = teams.size - index
        }
        player.scoreboard = board
    }

    fun hide(player: Player) {
        player.scoreboard = Bukkit.getScoreboardManager().mainScoreboard
    }
}