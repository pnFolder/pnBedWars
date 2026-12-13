package dev.inventorytype.pnBedWars.game

import dev.inventorytype.pnBedWars.arena.TeamBase
import net.kyori.adventure.bossbar.BossBar
import net.kyori.adventure.text.Component
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import org.bukkit.scheduler.BukkitTask

class Countdown(
    private val plugin: Plugin,
    private val players: () -> List<Player>,
    private val onFinish: () -> Unit
) {
    private val total = 10
    private var left = total
    private var task: BukkitTask? = null
    private var bar = BossBar.bossBar(
        Component.empty(), 1f,
        BossBar.Color.GREEN, BossBar.Overlay.PROGRESS
    )

    fun start() {
        if (task != null) return
        left = total
        task = plugin.server.scheduler.runTaskTimer(plugin, Runnable { tick() }, 0L, 20L)
    }

    private fun tick() {
        if (left <= 0) {
            stop()
            onFinish()
            return
        }
        bar.name(Component.text("До начала: $left"))
        bar.progress(left.toFloat() / total)
        players().forEach { it.showBossBar(bar) }
        if (left <= 5) {
            players().forEach {
                it.playSound(it.location, org.bukkit.Sound.UI_BUTTON_CLICK, 1f, 1f)
                it.sendActionBar(Component.text("Старт через $left"))
            }
        }
        left--
    }

    fun hide(player: Player) = player.hideBossBar(bar)

    fun stop() {
        task?.cancel()
        task = null
        players().forEach(::hide)
    }

}