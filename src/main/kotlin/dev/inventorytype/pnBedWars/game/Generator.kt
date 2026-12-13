package dev.inventorytype.pnBedWars.game

import dev.inventorytype.pnBedWars.arena.GeneratorType
import org.bukkit.Location
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.Plugin
import org.bukkit.scheduler.BukkitTask

class Generator(
    private val type: GeneratorType,
    private val location: Location,
) {
    private var task: BukkitTask? = null
    private var level = 1


    fun start(plugin: Plugin) {
        val period = type.periodTicks / level

        task = plugin.server.scheduler.runTaskTimer(
            plugin,
            Runnable {
                location.world.dropItem(location, ItemStack(type.material))
            },
            period,
            period,
        )
    }

    fun stop() {
        task?.cancel()
    }

    fun upgrade(plugin: Plugin) {
        level++          // подняли уровень
        stop()           // выключили старый таймер
        start(plugin)    // включили новый, уже быстрее
    }
}