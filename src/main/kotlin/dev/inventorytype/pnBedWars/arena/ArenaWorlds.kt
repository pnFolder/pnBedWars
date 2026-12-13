package dev.inventorytype.pnBedWars.arena

import org.bukkit.Bukkit
import org.bukkit.World
import org.bukkit.WorldCreator
import java.io.File

object ArenaWorlds {
    private fun folder(arena: Arena) = File(Bukkit.getWorldContainer(), "bw_${arena.name}")

    fun create(arena: Arena): World? {
        val template = File("templates", arena.worldName)
        if (!template.isDirectory) return null

        val target = folder(arena)
        target.deleteRecursively()                 // остатки прошлого раза
        template.copyRecursively(target)
        File(target, "uid.dat").delete()           // иначе сервер примет за дубликат
        File(target, "session.lock").delete()
        return Bukkit.createWorld(WorldCreator(target.name))
    }

    fun delete(arena: Arena) {
        Bukkit.unloadWorld("bw_${arena.name}", false)   // false = не сохранять
        folder(arena).deleteRecursively()
    }
}