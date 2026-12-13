package dev.inventorytype.pnBedWars.shop

import org.bukkit.Material

object ShopItems {
    val all = listOf(
        ShopItem(Material.WHITE_WOOL, 16, Material.IRON_INGOT, 4),   // выдаётся цветом команды
        ShopItem(Material.STONE_SWORD, 1, Material.IRON_INGOT, 10),
        ShopItem(Material.IRON_SWORD, 1, Material.GOLD_INGOT, 7),
        ShopItem(Material.ENDER_PEARL, 1, Material.EMERALD, 4),
        ShopItem(Material.BOW, 1, Material.GOLD_INGOT, 12),
        ShopItem(Material.ARROW, 8, Material.GOLD_INGOT, 2),
        ShopItem(Material.FIRE_CHARGE, 1, Material.IRON_INGOT, 40),
        ShopItem(Material.TNT, 1, Material.GOLD_INGOT, 4),
    )
}