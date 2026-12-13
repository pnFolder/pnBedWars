package dev.inventorytype.pnBedWars.commands

import com.mojang.brigadier.Command
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import dev.inventorytype.pnBedWars.arena.ArenaSetup
import dev.inventorytype.pnBedWars.arena.GeneratorType
import dev.inventorytype.pnBedWars.arena.TeamColor
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Tag
import org.bukkit.entity.Player
import org.bukkit.util.Vector

fun setupCommand(): LiteralArgumentBuilder<CommandSourceStack> {
    val setup = Commands.literal("setup").requires { it.sender.hasPermission("bedwars.admin") }

    setup.then(point("lobby") { player -> set(player, "lobby", feet(player)) })

    for (kind in listOf("spawn", "forge", "shop", "upgrades")) {
        setup.then(teamPoint(kind) { player, color -> set(player, "$kind:$color", feet(player)) })
    }
    setup.then(teamPoint("bed") { player, color ->
        val block = player.getTargetBlockExact(6)
        if (block == null || !Tag.BEDS.isTagged(block.type)) {
            player.sendMessage("Посмотри на кровать")
        } else {
            set(player, "bed:$color", Vector(block.x + 0.5, block.y.toDouble(), block.z + 0.5))
        }
    })

    val generator = Commands.literal("generator")
    for (type in GeneratorType.entries) {
        generator.then(point(type.name.lowercase()) { player ->
            ArenaSetup.addGenerator(type, feet(player))
            player.sendMessage("Генератор $type добавлен")
        })
    }
    setup.then(generator)

    setup.then(Commands.literal("show").executes { ctx ->
        ctx.source.sender.sendMessage(ArenaSetup.show())
        Command.SINGLE_SUCCESS
    })
    setup.then(Commands.literal("undo").executes { ctx ->
        ctx.source.sender.sendMessage(if (ArenaSetup.undo()) "Отменено" else "Отменять нечего")
        Command.SINGLE_SUCCESS
    })
    setup.then(Commands.literal("clear").executes { ctx ->
        ArenaSetup.clear()
        ctx.source.sender.sendMessage("Разметка очищена (вернуть: /bw setup undo)")
        Command.SINGLE_SUCCESS
    })
    setup.then(Commands.literal("export").then(
        Commands.argument("name", StringArgumentType.word()).executes { ctx ->
            val sender = ctx.source.sender
            val name = StringArgumentType.getString(ctx, "name")
            val code = if (name.matches(Regex("[a-z][a-zA-Z0-9]*"))) ArenaSetup.export(name) else null

            if (code == null) {
                sender.sendMessage("Имя — латиницей с маленькой буквы, и все точки должны быть заданы")
                sender.sendMessage(ArenaSetup.show())
            } else {
                sender.sendMessage(code)
                sender.sendMessage(
                    Component.text("[Скопировать код]", NamedTextColor.GREEN)
                        .clickEvent(ClickEvent.copyToClipboard(code))
                )
                sender.sendMessage("Файл: ${ArenaSetup.backup.absolutePath}")
            }
            Command.SINGLE_SUCCESS
        }
    ))
    return setup
}

// центр блока, на котором стоит игрок
private fun feet(player: Player): Vector {
    val location = player.location
    return Vector(location.blockX + 0.5, location.blockY.toDouble(), location.blockZ + 0.5)
}

private fun set(player: Player, key: String, position: Vector) {
    ArenaSetup.set(key, position)
    player.sendMessage("Точка $key задана")
}

private fun point(name: String, action: (Player) -> Unit): LiteralArgumentBuilder<CommandSourceStack> =
    Commands.literal(name).executes { ctx ->
        val player = ctx.source.sender as? Player ?: return@executes 0
        action(player)
        Command.SINGLE_SUCCESS
    }

private fun teamPoint(name: String, action: (Player, TeamColor) -> Unit): LiteralArgumentBuilder<CommandSourceStack> {
    val node = Commands.literal(name)
    for (color in TeamColor.entries) {
        node.then(point(color.name.lowercase()) { action(it, color) })
    }
    return node
}
