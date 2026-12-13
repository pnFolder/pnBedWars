package dev.inventorytype.pnBedWars.shop

import dev.inventorytype.pnBedWars.game.Game
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack

enum class Upgrade(
    val icon: Material,
    val title: String,
    val price: String,
    val buy: (Game, Player) -> String,
) {
    FORGE(Material.FURNACE, "Кузница", "4 алмаза", Game::upgradeForge),
    SHARPNESS(Material.IRON_SWORD, "Острота", "8 алмазов", Game::upgradeSharpness),
    PROTECTION(Material.IRON_CHESTPLATE, "Защита", "2, 4, 8, 16 алмазов", Game::upgradeProtection),
}

class UpgradeMenu : InventoryHolder {
    private val window = Bukkit.createInventory(this, 9, Component.text("Улучшения"))

    init {
        Upgrade.entries.forEachIndexed { slot, upgrade ->
            val icon = ItemStack(upgrade.icon)
            icon.editMeta {
                it.displayName(Component.text(upgrade.title))
                it.lore(listOf(Component.text("Цена: ${upgrade.price}")))
            }
            window.setItem(slot, icon)
        }
    }

    override fun getInventory(): Inventory = window
}