package dev.inventorytype.pnBedWars.shop

import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack

class ShopMenu : InventoryHolder {
    private val window = Bukkit.createInventory(this, 27, Component.text("Магазин"))

    init {
        ShopItems.all.forEachIndexed { slot, item ->
            val icon = ItemStack(item.product, item.amount)
            icon.editMeta {
                it.lore(listOf(Component.text("Цена: ${item.price} ${item.currency.name}")))
            }
            window.setItem(slot, icon)
        }
    }

    override fun getInventory(): Inventory = window
}