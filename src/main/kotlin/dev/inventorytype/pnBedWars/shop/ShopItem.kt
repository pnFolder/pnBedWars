package dev.inventorytype.pnBedWars.shop

import org.bukkit.Material

data class ShopItem(
    val product: Material,
    val amount: Int,
    val currency: Material,
    val price: Int,
) {
}