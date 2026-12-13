package dev.inventorytype.pnBedWars.arena

import org.bukkit.Material

enum class GeneratorType(val material: Material, val periodTicks: Long) {
    IRON(Material.IRON_INGOT, 20L),
    GOLD(Material.GOLD_INGOT, 160L),
    DIAMOND(Material.DIAMOND, 600L),
    EMERALD(Material.EMERALD, 1200L),
}