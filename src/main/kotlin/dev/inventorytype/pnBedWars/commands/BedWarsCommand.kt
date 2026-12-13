package dev.inventorytype.pnBedWars.commands

import com.mojang.brigadier.Command
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.tree.LiteralCommandNode
import dev.inventorytype.pnBedWars.arena.Arena
import dev.inventorytype.pnBedWars.arena.Arenas
import dev.inventorytype.pnBedWars.game.Game
import dev.inventorytype.pnBedWars.game.GameManager
import dev.inventorytype.pnBedWars.shop.ShopMenu
import dev.inventorytype.pnBedWars.shop.UpgradeMenu
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import org.bukkit.entity.Player

fun bedWarsCommand(games: GameManager): LiteralCommandNode<CommandSourceStack> =
    Commands.literal("bw")
        .then(arenaAction("start", games::start))
        .then(arenaAction("stop", games::stop))
        .then(Commands.literal("games").executes { ctx ->
            ctx.source.sender.sendMessage("Идут игры: ${games.running()}")
            Command.SINGLE_SUCCESS
        })
        .then(Commands.literal("join").then(
            Commands.argument("arena", StringArgumentType.word()).executes { ctx ->
                val player = ctx.source.sender as? Player ?: return@executes 0
                val arena = Arenas.find(StringArgumentType.getString(ctx, "arena"))
                val ok = arena != null && games.join(arena, player.uniqueId)
                player.sendMessage(if (ok) "Ты в игре" else "Не получилось")
                Command.SINGLE_SUCCESS
            }
        ))
        .then(Commands.literal("leave").executes { ctx ->
            val player = ctx.source.sender as? Player ?: return@executes 0
            val ok = games.leave(player.uniqueId)
            player.sendMessage(if (ok) "Ты вышел из игры" else "Ты не в игре")
            Command.SINGLE_SUCCESS
        })
        .then(Commands.literal("list").then(
            Commands.argument("arena", StringArgumentType.word()).executes { ctx ->
                val arena = Arenas.find(StringArgumentType.getString(ctx, "arena"))
                ctx.source.sender.sendMessage(arena?.let(games::info) ?: "Нет такой арены")
                Command.SINGLE_SUCCESS
            }
        ))
        .then(arenaAction("forcestart", games::forceStart))
        .then(setupCommand())
        .then(Commands.literal("shop").executes { ctx ->
            val player = ctx.source.sender as? Player ?: return@executes 0
            if (games.gameOf(player.uniqueId) == null) {
                player.sendMessage("Ты не в игре")
                return@executes 0
            }
            player.openInventory(ShopMenu().inventory)
            Command.SINGLE_SUCCESS
        })
        .then(Commands.literal("upgrade")
            .executes { ctx ->
                val player = ctx.source.sender as? Player ?: return@executes 0
                if (games.gameOf(player.uniqueId) == null) {
                    player.sendMessage("Ты не в игре")
                } else {
                    player.openInventory(UpgradeMenu().inventory)
                }
                Command.SINGLE_SUCCESS
            }
        )
        .then(Commands.literal("upgrade")
            .then(upgrade("forge", games) { game, player -> game.upgradeForge(player) })
            .then(upgrade("sharpness", games) { game, player -> game.upgradeSharpness(player) })
            .then(upgrade("protection", games) { game, player -> game.upgradeProtection(player) }))
        .build()

private fun upgrade(name: String, games: GameManager, action: (Game, Player) -> String) =
    Commands.literal(name).executes { ctx ->
        val player = ctx.source.sender as? Player ?: return@executes 0
        val game = games.gameOf(player.uniqueId)
        player.sendMessage(if (game == null) "Ты не в игре" else action(game, player))
        Command.SINGLE_SUCCESS
    }

private fun arenaAction(name: String, action: (Arena) -> Boolean) =
    Commands.literal(name)
        .requires { it.sender.hasPermission("bedwars.admin") }
        .then(
        Commands.argument("arena", StringArgumentType.word()).executes { ctx ->
            val arena = Arenas.find(StringArgumentType.getString(ctx, "arena"))
            val ok = arena != null && action(arena)
            ctx.source.sender.sendMessage(if (ok) "Готово" else "Не получилось")
            Command.SINGLE_SUCCESS
        }
    )