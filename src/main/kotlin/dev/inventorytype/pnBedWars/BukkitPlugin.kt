package dev.inventorytype.pnBedWars

import dev.inventorytype.pnBedWars.commands.bedWarsCommand
import dev.inventorytype.pnBedWars.game.GameManager
import dev.inventorytype.pnBedWars.listener.GameListener
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents
import org.bukkit.plugin.java.JavaPlugin

class BukkitPlugin : JavaPlugin() {

    private val games = GameManager(this)

    override fun onEnable() {
        lifecycleManager.registerEventHandler(LifecycleEvents.COMMANDS) { event ->
            event.registrar().register(bedWarsCommand(games), "BedWars")
        }
        server.pluginManager.registerEvents(GameListener(games), this)
    }

    override fun onDisable() {
        games.stopAll()
    }
}
