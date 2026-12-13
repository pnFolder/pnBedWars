package dev.inventorytype.pnBedWars.arena

import org.bukkit.util.Vector

object Arenas {
    val test = Arena(
        name = "test",
        worldName = "test",
        lobby = Vector(10.5, 100.0, 10.5),
        minPlayers = 4,
        teamSize = 2,
        voidY = 40.0,
        maxY = 90,
        protectRadius = 1.5,
        bases = listOf(
            TeamBase(
                TeamColor.RED,
                Vector(0.5, 70.0, 10.5),
                Vector(2.5, 70.0, 10.5),
                Vector(-2.5, 70.0, 10.5),
                Vector(0.5, 70.0, 13.5),
                Vector(0.5, 70.0, 7.5),
            ),
            TeamBase(
                TeamColor.BLUE,
                Vector(20.5, 70.0, 10.5),
                Vector(18.5, 70.0, 10.5),
                Vector(22.5, 70.0, 10.5),
                Vector(20.5, 70.0, 13.5),
                Vector(20.5, 70.0, 7.5),
            ),
        ),
        generators = listOf(
            MapGenerator(GeneratorType.DIAMOND, Vector(0.5, 70.0, 0.5)),
            MapGenerator(GeneratorType.IRON, Vector(5.5, 70.0, 0.5))
        ),
    )

    val bedwars = Arena(
        name = "bedwars",
        worldName = "bedwars",
        lobby = Vector(1204.5, 170.0, 1191.5),
        minPlayers = 4,
        teamSize = 2,
        voidY = 45.0,
        maxY = 96,
        protectRadius = 1.5,
        bases = listOf(
            // GREEN и YELLOW выключены, чтобы вчетвером играть 2 на 2; раскомментируй для 4 команд
            TeamBase(
                TeamColor.RED,
                Vector(1043.5, 71.0, 1138.5),
                Vector(1046.5, 71.0, 1138.5),
                Vector(1040.5, 71.0, 1138.5),
                Vector(1043.5, 71.0, 1134.5),
                Vector(1043.5, 71.0, 1142.5),
            ),
            TeamBase(
                TeamColor.BLUE,
                Vector(1366.5, 71.0, 1144.5),
                Vector(1363.5, 71.0, 1144.5),
                Vector(1369.5, 71.0, 1144.5),
                Vector(1366.5, 71.0, 1148.5),
                Vector(1366.5, 71.0, 1140.5),
            ),
            // TeamBase(
            //     TeamColor.GREEN,
            //     Vector(1251.5, 71.0, 1342.5),
            //     Vector(1251.5, 71.0, 1339.5),
            //     Vector(1251.5, 71.0, 1345.5),
            //     Vector(1247.5, 71.0, 1342.5),
            //     Vector(1255.5, 71.0, 1342.5),
            // ),
            // TeamBase(
            //     TeamColor.YELLOW,
            //     Vector(1157.5, 71.0, 1035.5),
            //     Vector(1157.5, 71.0, 1038.5),
            //     Vector(1157.5, 71.0, 1032.5),
            //     Vector(1161.5, 71.0, 1035.5),
            //     Vector(1153.5, 71.0, 1035.5),
            // ),
        ),
        generators = listOf(
            MapGenerator(GeneratorType.DIAMOND, Vector(1087.5, 71.0, 1073.5)),
            MapGenerator(GeneratorType.DIAMOND, Vector(1322.5, 71.0, 1078.5)),
            MapGenerator(GeneratorType.DIAMOND, Vector(1086.5, 71.0, 1299.5)),
            MapGenerator(GeneratorType.DIAMOND, Vector(1323.5, 71.0, 1309.5)),
            MapGenerator(GeneratorType.EMERALD, Vector(1180.5, 74.0, 1175.5)),
            MapGenerator(GeneratorType.EMERALD, Vector(1214.5, 71.0, 1211.5)),
        ),
    )

    val all = listOf(test, bedwars)
    fun find(name: String) = all.firstOrNull { it.name == name }
}