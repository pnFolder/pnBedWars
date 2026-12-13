package dev.inventorytype.pnBedWars.arena

import org.bukkit.util.Vector
import java.io.File
import java.util.Locale

// Черновик разметки новой арены. Результат — готовый код для Arenas.kt.
object ArenaSetup {
    private val basePoints = listOf("spawn", "bed", "forge", "shop", "upgrades")
    private val points = linkedMapOf<String, Vector>()
    private val history = ArrayDeque<Map<String, Vector>>()   // для undo

    // копия на случай перезапуска сервера до того, как код перенесли в Arenas.kt
    val backup = File("arena-export.kt")

    fun set(key: String, position: Vector) = change { points[key] = position }

    fun addGenerator(type: GeneratorType, position: Vector) = change {
        val number = generateSequence(1) { it + 1 }.first { "generator:$type:$it" !in points }
        points["generator:$type:$number"] = position
    }

    fun clear() = change { points.clear() }

    fun undo(): Boolean {
        val previous = history.removeLastOrNull() ?: return false
        points.clear()
        points.putAll(previous)
        save()
        return true
    }

    fun show(): String {
        val set = points.entries.joinToString("\n") { "  ${it.key} = ${format(it.value)}" }
        val missing = missing()
        return "Задано:\n${set.ifEmpty { "  пока ничего" }}\n" +
            if (missing.isEmpty()) "Всё готово: /bw setup export <имя>" else "Не хватает: ${missing.joinToString()}"
    }

    // у начатой базы должны быть все пять точек, а баз нужно хотя бы две
    fun missing(): List<String> {
        val result = mutableListOf<String>()
        if ("lobby" !in points) result += "lobby"
        for (color in startedColors()) {
            basePoints.map { "$it:$color" }.filter { it !in points }.forEach { result += it }
        }
        if (startedColors().size < 2) result += "минимум две базы"
        return result
    }

    private fun startedColors() = TeamColor.entries.filter { color -> points.keys.any { it.endsWith(":$color") } }

    fun export(name: String): String? {
        if (missing().isNotEmpty()) return null
        val colors = startedColors()
        val heights = colors.map { points.getValue("spawn:$it").blockY }

        val bases = colors.joinToString("\n") { color ->
            val vectors = basePoints.joinToString("\n") { "                ${format(points.getValue("$it:$color"))}," }
            "            TeamBase(\n                TeamColor.$color,\n$vectors\n            ),"
        }
        val generators = points.entries.filter { it.key.startsWith("generator:") }.joinToString("\n") {
            "            MapGenerator(GeneratorType.${it.key.split(":")[1]}, ${format(it.value)}),"
        }

        val code = """
            |    val $name = Arena(
            |        name = "$name",
            |        worldName = "$name",
            |        lobby = ${format(points.getValue("lobby"))},
            |        minPlayers = 4,
            |        teamSize = 2,
            |        voidY = ${heights.min() - 30}.0,
            |        maxY = ${heights.max() + 20},
            |        protectRadius = 1.5,
            |        bases = listOf(
            |$bases
            |        ),
            |        generators = listOf(
            |$generators
            |        ),
            |    )
        """.trimMargin()
        backup.writeText(code)
        return code
    }

    private fun change(action: () -> Unit) {
        history.addLast(LinkedHashMap(points))
        action()
        save()
    }

    private fun save() = backup.writeText(show())

    private fun format(v: Vector) = String.format(Locale.US, "Vector(%.1f, %.1f, %.1f)", v.x, v.y, v.z)
}
