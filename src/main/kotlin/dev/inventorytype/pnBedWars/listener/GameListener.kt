package dev.inventorytype.pnBedWars.listener

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent
import dev.inventorytype.pnBedWars.game.GameManager
import dev.inventorytype.pnBedWars.game.GameState
import dev.inventorytype.pnBedWars.shop.ShopItems
import dev.inventorytype.pnBedWars.shop.ShopMenu
import dev.inventorytype.pnBedWars.shop.Upgrade
import dev.inventorytype.pnBedWars.shop.UpgradeMenu
import io.papermc.paper.event.player.AsyncChatEvent
import org.bukkit.GameMode
import org.bukkit.Material
import org.bukkit.Tag
import org.bukkit.entity.Fireball
import org.bukkit.entity.Player
import org.bukkit.entity.Projectile
import org.bukkit.entity.TNTPrimed
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.entity.EntityExplodeEvent
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryType
import org.bukkit.event.player.*
import org.bukkit.inventory.ItemStack

class GameListener(private val games: GameManager) : Listener {



    @EventHandler
    fun onBreak(event: BlockBreakEvent) {
        val game = games.gameOf(event.player.uniqueId) ?: return

        if (!Tag.BEDS.isTagged(event.block.type)) {
            if (!game.isPlaced(event.block)) event.isCancelled = true
            return
        }

        if (game.breakBed(event.player, event.block)) {
            event.isDropItems = false
        } else {
            event.isCancelled = true
        }
    }

    @EventHandler(ignoreCancelled = true)
    fun onDamage(event: EntityDamageEvent) {
        val victim = event.entity as? Player ?: return
        val game = games.gameOf(victim.uniqueId) ?: return

        if (game.state != GameState.RUNNING) {
            event.isCancelled = true
            return
        }
        if (event !is EntityDamageByEntityEvent) return

        val damager = event.damager
        val source = when (damager) {
            is Projectile -> damager.shooter
            is TNTPrimed -> damager.source
            else -> damager
        }
        val attacker = source as? Player ?: return
        if (!game.hit(victim.uniqueId, attacker.uniqueId)) event.isCancelled = true
    }

    @EventHandler
    fun onFireball(event: PlayerInteractEvent) {
        if (!event.action.isRightClick) return
        val item = event.item ?: return
        if (item.type != Material.FIRE_CHARGE) return
        val game = games.gameOf(event.player.uniqueId) ?: return

        event.isCancelled = true
        if (game.state != GameState.RUNNING) return
        item.amount -= 1
        val ball = event.player.launchProjectile(Fireball::class.java)
        ball.setYield(2f)
        ball.setIsIncendiary(false)
    }

    @EventHandler
    fun onExplode(event: EntityExplodeEvent) {
        val game = games.gameIn(event.entity.world) ?: return
        event.blockList().removeIf { !game.isPlaced(it) }     // карта и кровати целы
    }


    @EventHandler
    fun onPlace(event: BlockPlaceEvent) {
        val game = games.gameOf(event.player.uniqueId) ?: return
        if (!game.placeBlock(event.block)) event.isCancelled = true
        if (!event.isCancelled && event.block.type == Material.TNT) {
            event.block.type = Material.AIR
            val place = event.block.location.toCenterLocation()
            place.world.spawn(place, TNTPrimed::class.java) {
                it.fuseTicks = 60
                it.source = event.player
            }
        }
    }


    @EventHandler
    fun onMove(event: PlayerMoveEvent) {
        if (event.player.gameMode == GameMode.SPECTATOR) return
        val player = event.player
        val game = games.gameOf(player.uniqueId) ?: return
        if (!game.isVoid(event.from.y) || player.isDead) return
        game.fall(player)
    }

    @EventHandler
    fun onChat(event: AsyncChatEvent) {
        event.viewers().removeIf { it is Player && it.world != event.player.world }
    }

    @EventHandler
    fun onDeath(event: PlayerDeathEvent) {
        val game = games.gameOf(event.player.uniqueId) ?: return
        event.deathMessage()?.let { event.player.world.sendMessage(it) }
        event.deathMessage(null)
        game.loot(event.player, event.drops)
        game.die(event.player)
    }

    @EventHandler
    fun onPostRespawn(event: PlayerPostRespawnEvent) {
        games.gameOf(event.player.uniqueId)?.respawned(event.player)
    }

    @EventHandler
    fun onDrop(event: PlayerDropItemEvent) {
        if (games.gameOf(event.player.uniqueId) == null) return
        if (event.itemDrop.itemStack.type == Material.WOODEN_SWORD) event.isCancelled = true
    }

    @EventHandler
    fun onArmorClick(event: InventoryClickEvent) {
        if (games.gameOf(event.whoClicked.uniqueId) == null) return
        if (event.slotType == InventoryType.SlotType.ARMOR) event.isCancelled = true
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        games.leave(event.player.uniqueId)
    }

    @EventHandler
    fun onClick(event: InventoryClickEvent) {
        if (event.view.topInventory.holder !is ShopMenu) return
        event.isCancelled = true                        // забрать товар даром нельзя

        if (event.clickedInventory != event.view.topInventory) return
        val item = ShopItems.all.getOrNull(event.slot) ?: return
        val player = event.whoClicked as? Player ?: return

        // Сначала проверяем, что игрок в матче: иначе ресурсы списались бы без покупки.
        val game = games.gameOf(player.uniqueId) ?: return
        if (game.state != GameState.RUNNING) return
        if (!player.inventory.containsAtLeast(ItemStack(item.currency), item.price)) {
            player.sendMessage("Не хватает ресурсов")
            return
        }
        player.inventory.removeItem(ItemStack(item.currency, item.price))
        val product = if (item.product == Material.WHITE_WOOL) game.woolFor(player.uniqueId) else item.product
        game.give(player, ItemStack(product, item.amount))
        game.applyUpgrades(player)
    }

    @EventHandler
    fun onTrader(event: PlayerInteractEntityEvent) {
        val tags = event.rightClicked.scoreboardTags
        val menu = when {
            "bw_shop" in tags -> ShopMenu().inventory
            "bw_upgrades" in tags -> UpgradeMenu().inventory
            else -> return
        }
        event.isCancelled = true          // без обычного окна торговли
        if (games.gameOf(event.player.uniqueId) != null) event.player.openInventory(menu)
    }

    @EventHandler
    fun onUpgradeClick(event: InventoryClickEvent) {
        if (event.view.topInventory.holder !is UpgradeMenu) return
        event.isCancelled = true

        if (event.clickedInventory != event.view.topInventory) return
        val upgrade = Upgrade.entries.getOrNull(event.slot) ?: return
        val player = event.whoClicked as? Player ?: return
        val game = games.gameOf(player.uniqueId) ?: return
        player.sendMessage(upgrade.buy(game, player))
    }

    @EventHandler
    fun onRespawn(event: PlayerRespawnEvent) {
        val point = games.gameOf(event.player.uniqueId)?.respawnPoint(event.player.uniqueId)
        if (point != null) event.respawnLocation = point
    }
}