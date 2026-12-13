package dev.inventorytype.pnBedWars.game

import dev.inventorytype.pnBedWars.arena.Arena
import dev.inventorytype.pnBedWars.arena.ArenaWorlds
import dev.inventorytype.pnBedWars.arena.GeneratorType
import dev.inventorytype.pnBedWars.arena.TeamColor
import net.kyori.adventure.text.Component
import net.kyori.adventure.title.Title
import org.bukkit.Color
import org.bukkit.GameMode
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.Tag
import org.bukkit.block.Block
import org.bukkit.enchantments.Enchantment
import org.bukkit.entity.Player
import org.bukkit.entity.Villager
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.LeatherArmorMeta
import org.bukkit.plugin.Plugin
import java.util.UUID

class Game(private val plugin: Plugin, private val arena: Arena, private val onEnd: () -> Unit) {
    var state = GameState.WAITING
    private val generators = mutableListOf<Generator>()
    private val teams = arena.bases.map { GameTeam(it.color) }
    private val countdown = Countdown(plugin, ::onlinePlayers, ::begin)

    private val placed = mutableSetOf<Location>()

    /** Выбывшие игроки (кровать сломана, умерли): наблюдают за матчем, пока он идёт. */
    private val eliminated = mutableSetOf<UUID>()


    private fun teamOf(player: Player) = teams.firstOrNull { player.uniqueId in it.players }

    private fun pay(player: Player, diamonds: Int): Boolean {
        if (!player.inventory.containsAtLeast(ItemStack(Material.DIAMOND), diamonds)) return false
        player.inventory.removeItem(ItemStack(Material.DIAMOND, diamonds))
        return true
    }

    fun applyUpgrades(player: Player) {
        val team = teamOf(player) ?: return
        if (team.sharpness) {
            player.inventory.contents.filterNotNull()
                .filter { Tag.ITEMS_SWORDS.isTagged(it.type) }
                .forEach { it.addEnchantment(Enchantment.SHARPNESS, 1) }
        }
        if (team.protection > 0) {
            player.inventory.armorContents.filterNotNull()
                .forEach { it.addEnchantment(Enchantment.PROTECTION, team.protection) }
        }
    }

    private fun applyToTeam(team: GameTeam) =
        team.players.mapNotNull { plugin.server.getPlayer(it) }.forEach(::applyUpgrades)

    fun upgradeSharpness(player: Player): String {
        if (state != GameState.RUNNING) return "Игра ещё не началась"
        val team = teamOf(player) ?: return "Ты не в игре"
        if (team.sharpness) return "Острота уже куплена"
        if (!pay(player, 8)) return "Нужно 8 алмазов"

        team.sharpness = true
        applyToTeam(team)
        return "Мечи команды заточены"
    }

    fun upgradeProtection(player: Player): String {
        if (state != GameState.RUNNING) return "Игра ещё не началась"
        val team = teamOf(player) ?: return "Ты не в игре"
        if (team.protection >= 4) return "Защита уже максимальная"
        val price = 2 shl team.protection          // 2, 4, 8, 16
        if (!pay(player, price)) return "Нужно алмазов: $price"

        team.protection++
        applyToTeam(team)
        return "Защита брони: уровень ${team.protection}"
    }


    fun placeBlock(block: Block): Boolean {
        if (state != GameState.RUNNING) return false
        if (block.y > arena.maxY || isProtected(block)) return false
        placed.add(block.location)
        return true
    }

    data class Hit(val attacker: UUID, val time: Long)

    private val lastHits = mutableMapOf<UUID, Hit>()

    // false = удар надо отменить
    fun hit(victim: UUID, attacker: UUID): Boolean {
        if (victim == attacker) return true      // свой фаербол: урон есть, но не записываем
        if (teams.any { victim in it.players && attacker in it.players }) return false
        lastHits[victim] = Hit(attacker, System.currentTimeMillis())
        return true
    }

    fun loot(victim: Player, drops: MutableList<ItemStack>) {
        val resources = GeneratorType.entries.map { it.material }
        drops.removeIf { it.type !in resources }            // остаются только ресурсы

        val hit = lastHits.remove(victim.uniqueId)
        if (!isVoid(victim.location.y)) return              // обычная смерть: выпадут на землю

        if (hit != null && System.currentTimeMillis() - hit.time <= 10_000) {
            plugin.server.getPlayer(hit.attacker)?.let { killer ->
                drops.forEach { killer.inventory.addItem(it) }
                onlinePlayers().forEach { it.sendMessage("${killer.name} скинул ${victim.name}") }
            }
        }
        drops.clear()                                       // в пустоте ничего не выпадает
    }

    private fun isProtected(block: Block): Boolean {
        val place = block.location.toCenterLocation().toVector()
        val points = arena.bases.flatMap { listOf(it.spawn, it.generator) } +
                arena.generators.map { it.position }
        return points.any { it.distance(place) <= arena.protectRadius }
    }

    fun isVoid(y: Double): Boolean = y <= arena.voidY

    fun isPlaced(block: Block): Boolean = block.location in placed

    fun fall(player: Player) {
        if (state == GameState.RUNNING) {
            player.health = 0.0
        } else {
            world()?.let { player.teleport(arena.lobby.toLocation(it)) }
            player.fallDistance = 0f
        }
    }

    private fun world() = plugin.server.getWorld("bw_${arena.name}")

    private fun onlinePlayers() = teams.flatMap { it.players }.mapNotNull { plugin.server.getPlayer(it) }

    fun giveKit(player: Player) {
        val team = teams.firstOrNull { player.uniqueId in it.players } ?: return
        val color = when (team.color) {
            TeamColor.RED -> Color.RED
            TeamColor.BLUE -> Color.BLUE
            TeamColor.GREEN -> Color.GREEN
            TeamColor.YELLOW -> Color.YELLOW
        }
        fun leather(material: Material) = ItemStack(material).apply {
            editMeta(LeatherArmorMeta::class.java) { it.setColor(color) }
        }

        player.inventory.clear()
        player.inventory.helmet = leather(Material.LEATHER_HELMET)
        player.inventory.chestplate = leather(Material.LEATHER_CHESTPLATE)
        player.inventory.leggings = leather(Material.LEATHER_LEGGINGS)
        player.inventory.boots = leather(Material.LEATHER_BOOTS)
        player.inventory.addItem(ItemStack(Material.WOODEN_SWORD))
        applyUpgrades(player)
    }

    private fun spawnTrader(location: Location, name: String, tag: String) {
        location.world.spawn(location, Villager::class.java) {
            it.setAI(false)
            it.isInvulnerable = true
            it.customName(Component.text(name))
            it.isCustomNameVisible = true
            it.addScoreboardTag(tag)
        }
    }

    fun teamsInfo(): String =
        teams.joinToString("\n") { "${it.color}: ${it.players.size} игр." }

    fun respawnPoint(player: UUID): Location? {
        val team = teams.firstOrNull { player in it.players } ?: return null
        val world = world() ?: return null
        return arena.bases.first { it.color == team.color }.spawn.toLocation(world)
    }

    fun die(player: Player) {
        if (state != GameState.RUNNING) return
        val team = teams.firstOrNull { player.uniqueId in it.players } ?: return
        if (team.bedAlive) return          // кровать цела, возродится

        team.players.remove(player.uniqueId)
        eliminated.add(player.uniqueId)
        player.sendMessage("Ты выбыл! Можешь наблюдать за матчем, пока он идёт.")
        Sidebar.hide(player)
        updateBoard()
        plugin.server.scheduler.runTask(plugin, Runnable { checkWin() })
    }

    private fun checkWin() {
        if (state != GameState.RUNNING) return
        val alive = teams.filter { it.players.isNotEmpty() }
        if (alive.isEmpty()) {             // все вышли: закрываем матч, иначе мир арены останется навсегда
            stop()
            onEnd()
            return
        }
        if (alive.size != 1) return        // играют две и больше команд

        onlinePlayers().forEach {
            reset(it)
            it.sendMessage("Победили ${alive.first().color}!")
            it.teleport(plugin.server.worlds[0].spawnLocation)
        }
        stop()
        onEnd()                            // убрать игру из менеджера
    }

    fun forceStart(): Boolean {
        if (state == GameState.RUNNING) return false
        countdown.stop()
        begin()
        return true
    }

    /** Отдаёт предмет игроку; что не влезло — падает под ноги, а не пропадает. */
    fun give(player: Player, stack: ItemStack) {
        player.inventory.addItem(stack).values.forEach { player.world.dropItemNaturally(player.location, it) }
    }

    fun woolFor(player: UUID): Material {
        val team = teams.firstOrNull { player in it.players } ?: return Material.WHITE_WOOL
        return Material.valueOf("${team.color}_WOOL")
    }

    // всё, что надо снять с игрока при выходе из матча
    private fun reset(player: Player) {
        player.inventory.clear()
        player.gameMode = GameMode.SURVIVAL
        Sidebar.hide(player)
    }



    fun respawned(player: Player) {
        if (state != GameState.RUNNING) return
        if (player.uniqueId in eliminated) {
            // Выбывший не возрождается: наблюдает с лобби арены.
            player.gameMode = GameMode.SPECTATOR
            world()?.let { player.teleport(arena.lobby.toLocation(it)) }
            return
        }
        player.gameMode = GameMode.SPECTATOR
        player.showTitle(Title.title(Component.text("Ты умер"), Component.text("Возрождение через 5 секунд")))

        plugin.server.scheduler.runTaskLater(plugin, Runnable {
            if (state != GameState.RUNNING || !has(player.uniqueId) || !player.isOnline) return@Runnable
            respawnPoint(player.uniqueId)?.let { player.teleport(it) }
            player.gameMode = GameMode.SURVIVAL
            giveKit(player)
        }, 100L)                                    // 20 тиков = 1 секунда
    }

    fun breakBed(player: Player, block: Block): Boolean {
        val place = block.location.toCenterLocation().toVector()
        val base = arena.bases.firstOrNull { it.bed.distance(place) <= 1.5 } ?: return false
        val team = teams.first { it.color == base.color }

        if (player.uniqueId in team.players) {
            player.sendMessage("Это твоя кровать!")
            return false
        }
        team.bedAlive = false
        updateBoard()
        onlinePlayers().forEach { it.sendMessage("Кровать ${team.color} сломана!") }
        return true
    }



    fun start(): Boolean {
        if (ArenaWorlds.create(arena) != null) return true
        plugin.logger.warning("Нет шаблона templates/${arena.worldName}")
        return false
    }

    fun has(player: UUID): Boolean = teams.any { player in it.players } || player in eliminated

    fun leave(player: UUID): Boolean {
        val wasEliminated = eliminated.remove(player)
        if (!teams.any { it.players.remove(player) } && !wasEliminated) return false

        plugin.server.getPlayer(player)?.let {
            countdown.hide(it)
            reset(it)
            it.teleport(plugin.server.worlds[0].spawnLocation)
        }
        if (state == GameState.STARTING && onlinePlayers().size < arena.minPlayers) {
            countdown.stop()
            state = GameState.WAITING
        }
        if (state == GameState.RUNNING) {
            updateBoard()
            checkWin()
        }
        return true
    }

    fun join(player: UUID): Boolean {
        if (state == GameState.RUNNING || state == GameState.ENDED || has(player)) return false
        val world = world() ?: return false

        val team = teams.filter { it.players.size < arena.teamSize }
            .minByOrNull { it.players.size } ?: return false    // мест нет
        team.players.add(player)

        plugin.server.getPlayer(player)?.teleport(arena.lobby.toLocation(world))

        if (onlinePlayers().size >= arena.minPlayers) {
            state = GameState.STARTING
            countdown.start()
        }
        return true
    }

    private fun begin() {
        val world = world() ?: return
        state = GameState.RUNNING

        for (team in teams) {
            val base = arena.bases.first { it.color == team.color }
            spawnTrader(base.shop.toLocation(world), "Магазин", "bw_shop")
            spawnTrader(base.upgrades.toLocation(world), "Улучшения", "bw_upgrades")
            team.players.mapNotNull { plugin.server.getPlayer(it) }.forEach {
                it.teleport(base.spawn.toLocation(world))
                giveKit(it)
            }
            val location = base.generator.toLocation(world)
            team.forge.add(Generator(GeneratorType.IRON, location))
            team.forge.add(Generator(GeneratorType.GOLD, location))
            generators.addAll(team.forge)
        }

        arena.generators.forEach { generators.add(Generator(it.type, it.position.toLocation(world))) }
        generators.forEach { it.start(plugin) }
        updateBoard()
    }

    fun upgradeForge(player: Player): String {
        if (state != GameState.RUNNING) return "Игра ещё не началась"
        val team = teams.firstOrNull { player.uniqueId in it.players } ?: return "Ты не в игре"
        if (team.forgeLevel >= 3) return "Кузница уже максимальная"
        if (!player.inventory.containsAtLeast(ItemStack(Material.DIAMOND), 4)) return "Нужно 4 алмаза"

        player.inventory.removeItem(ItemStack(Material.DIAMOND, 4))
        team.forgeLevel++
        team.forge.forEach { it.upgrade(plugin) }
        return "Кузница улучшена до уровня ${team.forgeLevel}"
    }

    private fun updateBoard() = onlinePlayers().forEach { Sidebar.show(it, teams) }

    fun stop() {
        countdown.stop()
        generators.forEach(Generator::stop)
        generators.clear()
        state = GameState.ENDED
        world()?.players?.forEach {
            reset(it)
            it.spigot().respawn()          // если на экране смерти
            it.teleport(plugin.server.worlds[0].spawnLocation)
        }
        ArenaWorlds.delete(arena)          // только после того, как все вышли
    }
}