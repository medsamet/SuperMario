package com.example.game

data class StageDefinition(
    val stageId: String,
    val world: Int,
    val stage: Int,
    val title: String,
    val theme: WorldTheme,
    val timeLimitSeconds: Int,
    val threeStarScore: Int,
    val twoStarScore: Int,
    val rows: List<String>
)

data class ParsedLevel(
    val definition: StageDefinition,
    val cols: Int,
    val rows: Int,
    val tiles: Array<Array<TileKind>>,
    val coinPickups: Set<Long>,
    val spawnX: Float,
    val spawnY: Float,
    val initialEnemies: List<EnemyEntity>
)

/**
 * @brief Catalogue des niveaux : 5 mondes de 3 niveaux, et analyse des grilles.
 */
object LevelCatalog {

    /** @brief Nombre de mondes. */
    const val WORLD_COUNT = 5

    /** @brief Nombre de niveaux par monde. */
    const val STAGES_PER_WORLD = 3

    val stages: List<StageDefinition> by lazy {
        listOf(
            // WORLD 1: SUNNY MEADOWS
            StageDefinition(
                stageId = "1-1",
                world = 1,
                stage = 1,
                title = "Acorn Plains",
                theme = WorldTheme.SUNNY_MEADOWS,
                timeLimitSeconds = 180,
                threeStarScore = 4500,
                twoStarScore = 2500,
                rows = buildStageRows(
                    length = 92,
                    pits = listOf(34..35, 58..59),
                    lavaPits = emptyList(),
                    structures = { g ->
                        // Intro coins & mystery blocks
                        g.set(14, 9, '?')
                        g.set(18, 9, 'B'); g.set(19, 9, 'P'); g.set(20, 9, 'B'); g.set(21, 9, '?'); g.set(22, 9, 'B')
                        g.set(20, 5, '?')
                        g.set(15, 11, 'C'); g.set(16, 11, 'C')
                        // Pipes
                        g.pipe(26, 11)
                        g.pipe(40, 10)
                        // Mid bridge
                        g.set(33, 9, 'C'); g.set(34, 8, 'C'); g.set(35, 8, 'C'); g.set(36, 9, 'C')
                        g.bricks(46..51, 9)
                        g.set(48, 9, '?'); g.set(50, 5, 'P')
                        g.set(53, 5, 'C'); g.set(54, 5, 'C'); g.set(55, 5, 'C')
                        // Stair & coins before gap
                        g.stairUp(63, 12, 3)
                        g.bricks(69..73, 9)
                        g.set(71, 9, '?')
                        // Final stair to flagpole
                        g.stairUp(77, 12, 4)
                        g.flag(85)
                    },
                    enemies = listOf(
                        17 to EnemyKind.SHROOMLING,
                        29 to EnemyKind.SHROOMLING,
                        44 to EnemyKind.SHROOMLING,
                        49 to EnemyKind.SHELLBACK,
                        61 to EnemyKind.SHROOMLING,
                        72 to EnemyKind.SHROOMLING
                    )
                )
            ),
            StageDefinition(
                stageId = "1-2",
                world = 1,
                stage = 2,
                title = "Brick Bridge",
                theme = WorldTheme.SUNNY_MEADOWS,
                timeLimitSeconds = 180,
                threeStarScore = 5200,
                twoStarScore = 3000,
                rows = buildStageRows(
                    length = 98,
                    pits = listOf(24..26, 48..50, 70..72),
                    lavaPits = emptyList(),
                    structures = { g ->
                        g.set(12, 9, '?'); g.set(14, 9, 'P'); g.set(16, 9, '?')
                        g.bricks(20..22, 9)
                        g.bricks(24..27, 8) // bridge over pit 1
                        g.set(25, 7, 'C'); g.set(26, 7, 'C')
                        g.pipe(32, 10)
                        g.bricks(38..43, 9)
                        g.set(40, 9, '?'); g.set(42, 5, 'P')
                        g.set(49, 8, 'B'); g.set(50, 8, '?'); g.set(51, 8, 'B')
                        g.pipe(57, 9)
                        g.bricks(63..66, 9)
                        g.set(64, 5, 'C'); g.set(65, 5, 'C')
                        g.stairUp(75, 12, 4)
                        g.stairDown(80, 12, 3)
                        g.flag(90)
                    },
                    enemies = listOf(
                        15 to EnemyKind.SHROOMLING,
                        21 to EnemyKind.SHELLBACK,
                        36 to EnemyKind.SHROOMLING,
                        41 to EnemyKind.SHROOMLING,
                        54 to EnemyKind.SHELLBACK,
                        65 to EnemyKind.SHROOMLING,
                        84 to EnemyKind.SHELLBACK
                    )
                )
            ),
            StageDefinition(
                stageId = "1-3",
                world = 1,
                stage = 3,
                title = "Pipe Valley",
                theme = WorldTheme.SUNNY_MEADOWS,
                timeLimitSeconds = 190,
                threeStarScore = 5800,
                twoStarScore = 3400,
                rows = buildStageRows(
                    length = 104,
                    pits = listOf(22..24, 42..44, 60..63, 79..81),
                    lavaPits = emptyList(),
                    structures = { g ->
                        g.set(11, 9, 'P'); g.set(14, 9, '?')
                        g.pipe(18, 11)
                        g.set(23, 8, 'C'); g.set(24, 8, 'C')
                        g.pipe(28, 10)
                        g.pipe(34, 9)
                        g.bricks(38..40, 9)
                        g.bricks(42..45, 7)
                        g.set(43, 6, 'C'); g.set(44, 6, 'C')
                        g.set(49, 9, 'P'); g.set(51, 9, '?'); g.set(53, 9, 'B')
                        g.pipe(56, 10)
                        g.set(61, 8, 'B'); g.set(62, 8, 'B')
                        g.pipe(67, 9)
                        g.bricks(72..76, 9); g.set(74, 5, '?')
                        g.stairUp(84, 12, 5)
                        g.flag(96)
                    },
                    enemies = listOf(
                        15 to EnemyKind.SHROOMLING,
                        31 to EnemyKind.SHELLBACK,
                        39 to EnemyKind.SHROOMLING,
                        48 to EnemyKind.SHROOMLING,
                        52 to EnemyKind.SHELLBACK,
                        69 to EnemyKind.SHROOMLING,
                        75 to EnemyKind.SHELLBACK,
                        90 to EnemyKind.SHROOMLING
                    )
                )
            ),

            // WORLD 2: TWILIGHT CAVERNS
            StageDefinition(
                stageId = "2-1",
                world = 2,
                stage = 1,
                title = "Crystal Grotto",
                theme = WorldTheme.TWILIGHT_CAVERNS,
                timeLimitSeconds = 190,
                threeStarScore = 6200,
                twoStarScore = 3600,
                rows = buildStageRows(
                    length = 102,
                    pits = listOf(20..22, 38..40, 56..59, 76..78),
                    lavaPits = emptyList(),
                    structures = { g ->
                        // Cavern ceiling blocks for atmosphere
                        g.stoneCeiling(0..96)
                        g.set(11, 9, '?'); g.set(13, 9, 'P'); g.set(15, 9, 'B')
                        g.set(21, 8, 'C'); g.set(22, 8, 'C')
                        g.bricks(25..31, 9); g.set(28, 9, '?')
                        g.set(27, 5, 'C'); g.set(29, 5, 'C')
                        g.pipe(34, 10)
                        g.bricks(38..41, 8); g.set(39, 8, 'P')
                        g.stairUp(45, 12, 3)
                        g.bricks(51..54, 9)
                        g.set(57, 8, 'B'); g.set(58, 8, '?')
                        g.pipe(62, 10)
                        g.bricks(67..73, 9); g.set(70, 5, 'P')
                        g.stairUp(82, 12, 4)
                        g.flag(93)
                    },
                    enemies = listOf(
                        16 to EnemyKind.SHELLBACK,
                        27 to EnemyKind.SHROOMLING,
                        30 to EnemyKind.SHROOMLING,
                        49 to EnemyKind.SHELLBACK,
                        65 to EnemyKind.SHROOMLING,
                        70 to EnemyKind.SHELLBACK,
                        87 to EnemyKind.SHROOMLING
                    )
                )
            ),
            StageDefinition(
                stageId = "2-2",
                world = 2,
                stage = 2,
                title = "Shell Gallery",
                theme = WorldTheme.TWILIGHT_CAVERNS,
                timeLimitSeconds = 190,
                threeStarScore = 6800,
                twoStarScore = 4000,
                rows = buildStageRows(
                    length = 106,
                    pits = listOf(25..27, 46..49, 68..71, 84..86),
                    lavaPits = emptyList(),
                    structures = { g ->
                        g.stoneCeiling(0..100)
                        g.set(10, 9, 'P'); g.set(13, 9, '?')
                        g.bricks(17..22, 9); g.set(19, 9, '?')
                        g.set(26, 8, 'C')
                        g.pipe(30, 10)
                        g.bricks(35..43, 9); g.set(39, 5, 'P')
                        g.set(37, 8, 'C'); g.set(41, 8, 'C')
                        g.bricks(47..49, 8)
                        g.pipe(54, 9)
                        g.bricks(59..65, 9); g.set(62, 9, '?')
                        g.set(69, 8, 'B'); g.set(70, 8, 'B')
                        g.stairUp(74, 12, 3)
                        g.stairDown(78, 12, 2)
                        g.stairUp(89, 12, 4)
                        g.flag(98)
                    },
                    enemies = listOf(
                        18 to EnemyKind.SHELLBACK,
                        21 to EnemyKind.SHROOMLING,
                        37 to EnemyKind.SHELLBACK,
                        41 to EnemyKind.SHELLBACK,
                        57 to EnemyKind.SHROOMLING,
                        61 to EnemyKind.SHELLBACK,
                        64 to EnemyKind.SHROOMLING,
                        81 to EnemyKind.SHELLBACK
                    )
                )
            ),
            StageDefinition(
                stageId = "2-3",
                world = 2,
                stage = 3,
                title = "Abyssal Pillars",
                theme = WorldTheme.TWILIGHT_CAVERNS,
                timeLimitSeconds = 200,
                threeStarScore = 7200,
                twoStarScore = 4300,
                rows = buildStageRows(
                    length = 110,
                    pits = listOf(18..21, 30..33, 44..47, 60..63, 76..79),
                    lavaPits = emptyList(),
                    structures = { g ->
                        g.stoneCeiling(0..104)
                        g.set(10, 9, 'P'); g.set(12, 9, '?')
                        g.pillar(20, 9); g.set(19, 11, 'S');
                        g.bricks(24..28, 9); g.set(26, 9, '?')
                        g.pillar(32, 8); g.set(31, 10, 'S'); g.set(30, 12, 'S');
                        g.pipe(37, 10)
                        g.set(41, 9, 'P')
                        g.pillar(46, 9); g.set(45, 11, 'S');
                        g.bricks(50..57, 9); g.set(53, 5, '?'); g.set(55, 5, 'P')
                        g.pillar(62, 8); g.set(61, 10, 'S'); g.set(60, 12, 'S');
                        g.bricks(66..73, 9); g.set(69, 9, '?')
                        g.pillar(78, 9); g.set(77, 11, 'S');
                        g.stairUp(84, 12, 5)
                        g.flag(100)
                    },
                    enemies = listOf(
                        14 to EnemyKind.SHROOMLING,
                        25 to EnemyKind.SHELLBACK,
                        40 to EnemyKind.SHROOMLING,
                        52 to EnemyKind.SHELLBACK,
                        56 to EnemyKind.SHROOMLING,
                        68 to EnemyKind.SHELLBACK,
                        72 to EnemyKind.SHROOMLING,
                        92 to EnemyKind.SHELLBACK
                    )
                )
            ),

            // WORLD 3: EMBER FORTRESS
            StageDefinition(
                stageId = "3-1",
                world = 3,
                stage = 1,
                title = "Magma Causeway",
                theme = WorldTheme.EMBER_FORTRESS,
                timeLimitSeconds = 200,
                threeStarScore = 7600,
                twoStarScore = 4600,
                rows = buildStageRows(
                    length = 108,
                    pits = emptyList(),
                    lavaPits = listOf(19..22, 37..40, 56..60, 77..80),
                    structures = { g ->
                        g.stoneCeiling(0..102)
                        g.set(10, 9, 'P'); g.set(13, 9, '?')
                        g.bricks(20..22, 9); g.set(21, 8, 'C')
                        g.bricks(26..33, 9); g.set(29, 9, '?'); g.set(31, 5, 'P')
                        g.bricks(38..40, 8)
                        g.pipe(45, 10)
                        g.bricks(50..54, 9)
                        g.pillar(58, 9)
                        g.bricks(63..72, 9); g.set(67, 9, '?'); g.set(70, 5, 'P')
                        g.bricks(78..80, 9)
                        g.stairUp(85, 12, 5)
                        g.flag(99)
                    },
                    enemies = listOf(
                        15 to EnemyKind.SHROOMLING,
                        28 to EnemyKind.SHELLBACK,
                        32 to EnemyKind.SHROOMLING,
                        49 to EnemyKind.SHELLBACK,
                        65 to EnemyKind.SHROOMLING,
                        69 to EnemyKind.SHELLBACK,
                        82 to EnemyKind.SHROOMLING,
                        92 to EnemyKind.SHELLBACK
                    )
                )
            ),
            StageDefinition(
                stageId = "3-2",
                world = 3,
                stage = 2,
                title = "Obsidian Keep",
                theme = WorldTheme.EMBER_FORTRESS,
                timeLimitSeconds = 210,
                threeStarScore = 8200,
                twoStarScore = 5000,
                rows = buildStageRows(
                    length = 112,
                    pits = emptyList(),
                    lavaPits = listOf(17..20, 32..36, 51..55, 69..73, 85..88),
                    structures = { g ->
                        g.stoneCeiling(0..106)
                        g.set(9, 9, 'P'); g.set(11, 9, '?')
                        g.bricks(18..20, 9)
                        g.pipe(24, 10)
                        g.bricks(28..30, 9)
                        g.pillar(34, 9)
                        g.bricks(39..47, 9); g.set(43, 5, 'P'); g.set(45, 9, '?')
                        g.bricks(52..54, 8); g.set(53, 7, 'C')
                        g.pipe(59, 9)
                        g.bricks(63..67, 9); g.set(65, 9, '?')
                        g.pillar(71, 9)
                        g.bricks(76..82, 9); g.set(79, 5, 'P')
                        g.bricks(86..88, 9)
                        g.stairUp(92, 12, 5)
                        g.flag(103)
                    },
                    enemies = listOf(
                        14 to EnemyKind.SHELLBACK,
                        29 to EnemyKind.SHROOMLING,
                        41 to EnemyKind.SHELLBACK,
                        45 to EnemyKind.SHROOMLING,
                        62 to EnemyKind.SHELLBACK,
                        66 to EnemyKind.SHROOMLING,
                        78 to EnemyKind.SHELLBACK,
                        81 to EnemyKind.SHROOMLING,
                        97 to EnemyKind.SHELLBACK
                    )
                )
            ),
            StageDefinition(
                stageId = "3-3",
                world = 3,
                stage = 3,
                title = "Final Bastion",
                theme = WorldTheme.EMBER_FORTRESS,
                timeLimitSeconds = 220,
                threeStarScore = 9000,
                twoStarScore = 5500,
                rows = buildStageRows(
                    length = 118,
                    pits = emptyList(),
                    lavaPits = listOf(16..19, 29..33, 45..49, 62..66, 78..82, 91..94),
                    structures = { g ->
                        g.stoneCeiling(0..112)
                        g.set(9, 9, 'P'); g.set(11, 9, '?'); g.set(13, 9, 'P')
                        g.bricks(17..19, 9)
                        g.bricks(22..26, 9); g.set(24, 5, '?')
                        g.pillar(31, 8); g.set(30, 10, 'S'); g.set(29, 12, 'S');
                        g.pipe(37, 10)
                        g.bricks(41..43, 9); g.set(42, 9, 'P')
                        g.pillar(47, 9); g.set(46, 11, 'S');
                        g.bricks(52..59, 9); g.set(55, 9, '?'); g.set(57, 5, 'P')
                        g.bricks(63..65, 8); g.set(64, 7, 'C')
                        g.pipe(70, 9)
                        g.bricks(74..76, 9)
                        g.pillar(80, 9); g.set(79, 11, 'S');
                        g.bricks(85..89, 9); g.set(87, 9, '?')
                        g.bricks(92..94, 8)
                        g.stairUp(98, 12, 5)
                        g.flag(109)
                    },
                    enemies = listOf(
                        12 to EnemyKind.SHROOMLING,
                        23 to EnemyKind.SHELLBACK,
                        26 to EnemyKind.SHROOMLING,
                        40 to EnemyKind.SHELLBACK,
                        54 to EnemyKind.SHROOMLING,
                        58 to EnemyKind.SHELLBACK,
                        73 to EnemyKind.SHROOMLING,
                        76 to EnemyKind.SHELLBACK,
                        87 to EnemyKind.SHROOMLING,
                        103 to EnemyKind.SHELLBACK
                    )
                )
            ),
            // WORLD 4: FROZEN PEAKS
            StageDefinition(
                stageId = "4-1",
                world = 4,
                stage = 1,
                title = "Frostbite Slopes",
                theme = WorldTheme.FROZEN_PEAKS,
                timeLimitSeconds = 200,
                threeStarScore = 7600,
                twoStarScore = 4600,
                rows = buildStageRows(
                    length = 108,
                    pits = listOf(22..24, 40..43, 64..67, 86..88),
                    lavaPits = emptyList(),
                    structures = { g ->
                        g.set(10, 9, 'P'); g.set(12, 9, '?')
                        g.bricks(14..16, 9); g.set(15, 9, '?')
                        g.pipe(30, 10)
                        g.bricks(38..45, 9); g.set(41, 5, '?')
                        g.stairUp(50, 12, 3)
                        g.stairDown(53, 12, 3)
                        g.pillar(65, 10)
                        g.bricks(72..76, 9); g.set(74, 9, 'P')
                        g.pipe(80, 10)
                        g.stairUp(92, 12, 4)
                        g.flag(102)
                    },
                    enemies = listOf(
                        18 to EnemyKind.SHROOMLING,
                        28 to EnemyKind.SHELLBACK,
                        35 to EnemyKind.SHROOMLING,
                        47 to EnemyKind.SHROOMLING,
                        58 to EnemyKind.SHELLBACK,
                        70 to EnemyKind.SHROOMLING,
                        77 to EnemyKind.SHROOMLING,
                        84 to EnemyKind.SHELLBACK,
                        97 to EnemyKind.SHROOMLING
                    )
                )
            ),
            StageDefinition(
                stageId = "4-2",
                world = 4,
                stage = 2,
                title = "Glacier Grotto",
                theme = WorldTheme.FROZEN_PEAKS,
                timeLimitSeconds = 200,
                threeStarScore = 7900,
                twoStarScore = 4800,
                rows = buildStageRows(
                    length = 112,
                    pits = listOf(20..23, 36..40, 58..61, 78..82, 96..98),
                    lavaPits = emptyList(),
                    structures = { g ->
                        g.stoneCeiling(0..106)
                        g.set(9, 9, '?'); g.set(11, 9, 'P'); g.set(13, 9, '?')
                        g.pipe(26, 10)
                        g.bricks(30..33, 9); g.set(32, 9, '?')
                        g.pillar(38, 10)
                        g.bricks(44..50, 9); g.set(47, 5, 'P')
                        g.stairUp(53, 12, 3)
                        g.pillar(60, 9); g.set(59, 11, 'S')
                        g.pipe(66, 10)
                        g.bricks(70..74, 8); g.set(72, 7, 'C')
                        g.pillar(80, 10)
                        g.bricks(86..90, 9); g.set(88, 9, '?')
                        g.stairUp(100, 12, 3)
                        g.flag(106)
                    },
                    enemies = listOf(
                        15 to EnemyKind.SHROOMLING,
                        25 to EnemyKind.SHELLBACK,
                        31 to EnemyKind.SHROOMLING,
                        45 to EnemyKind.SHELLBACK,
                        49 to EnemyKind.SHROOMLING,
                        64 to EnemyKind.SHROOMLING,
                        72 to EnemyKind.SHELLBACK,
                        86 to EnemyKind.SHROOMLING,
                        90 to EnemyKind.SHELLBACK,
                        104 to EnemyKind.SHROOMLING
                    )
                )
            ),
            StageDefinition(
                stageId = "4-3",
                world = 4,
                stage = 3,
                title = "Avalanche Ridge",
                theme = WorldTheme.FROZEN_PEAKS,
                timeLimitSeconds = 210,
                threeStarScore = 8300,
                twoStarScore = 5100,
                rows = buildStageRows(
                    length = 118,
                    pits = listOf(16..19, 30..34, 47..50, 63..67, 82..86, 100..103),
                    lavaPits = emptyList(),
                    structures = { g ->
                        g.set(9, 9, 'P'); g.set(11, 9, '?')
                        g.stairUp(24, 12, 3)
                        g.stairDown(27, 12, 3)
                        g.bricks(31..33, 9)
                        g.pipe(40, 10)
                        g.bricks(44..52, 9); g.set(48, 5, '?')
                        g.stairUp(56, 12, 4)
                        g.stairDown(60, 12, 3)
                        g.pillar(65, 9); g.set(64, 11, 'S')
                        g.bricks(72..77, 9); g.set(75, 9, 'P')
                        g.pillar(84, 10)
                        g.pipe(91, 10)
                        g.bricks(95..99, 9); g.set(97, 5, '?')
                        g.stairUp(106, 12, 5)
                        g.flag(114)
                    },
                    enemies = listOf(
                        13 to EnemyKind.SHELLBACK,
                        22 to EnemyKind.SHROOMLING,
                        37 to EnemyKind.SHROOMLING,
                        43 to EnemyKind.SHELLBACK,
                        53 to EnemyKind.SHROOMLING,
                        70 to EnemyKind.SHELLBACK,
                        74 to EnemyKind.SHROOMLING,
                        78 to EnemyKind.SHROOMLING,
                        89 to EnemyKind.SHELLBACK,
                        94 to EnemyKind.SHROOMLING,
                        111 to EnemyKind.SHELLBACK
                    )
                )
            ),

            // WORLD 5: SKY KINGDOM
            StageDefinition(
                stageId = "5-1",
                world = 5,
                stage = 1,
                title = "Cloud Steps",
                theme = WorldTheme.SKY_KINGDOM,
                timeLimitSeconds = 210,
                threeStarScore = 8600,
                twoStarScore = 5300,
                rows = buildStageRows(
                    length = 114,
                    pits = listOf(14..17, 26..30, 41..45, 57..61, 73..77, 90..94),
                    lavaPits = emptyList(),
                    structures = { g ->
                        g.set(8, 9, 'P'); g.set(10, 9, '?')
                        g.bricks(27..29, 10)
                        g.pipe(35, 10)
                        g.bricks(42..44, 9); g.set(43, 5, '?')
                        g.stairUp(49, 12, 3)
                        g.bricks(58..60, 10); g.set(59, 10, 'P')
                        g.stairUp(65, 12, 4)
                        g.stairDown(69, 12, 3)
                        g.pillar(75, 10)
                        g.bricks(81..86, 9); g.set(84, 9, '?')
                        g.bricks(91..93, 10)
                        g.stairUp(100, 12, 5)
                        g.flag(110)
                    },
                    enemies = listOf(
                        12 to EnemyKind.SHROOMLING,
                        21 to EnemyKind.SHELLBACK,
                        24 to EnemyKind.SHROOMLING,
                        38 to EnemyKind.SHROOMLING,
                        52 to EnemyKind.SHELLBACK,
                        55 to EnemyKind.SHROOMLING,
                        79 to EnemyKind.SHELLBACK,
                        83 to EnemyKind.SHROOMLING,
                        87 to EnemyKind.SHROOMLING,
                        97 to EnemyKind.SHELLBACK
                    )
                )
            ),
            StageDefinition(
                stageId = "5-2",
                world = 5,
                stage = 2,
                title = "Storm Bridges",
                theme = WorldTheme.SKY_KINGDOM,
                timeLimitSeconds = 210,
                threeStarScore = 8900,
                twoStarScore = 5500,
                rows = buildStageRows(
                    length = 116,
                    pits = listOf(12..16, 24..30, 40..44, 54..60, 70..74, 84..90, 98..101),
                    lavaPits = emptyList(),
                    structures = { g ->
                        g.set(7, 9, '?'); g.set(9, 9, 'P')
                        g.bricks(25..29, 10); g.set(27, 6, '?')
                        g.pipe(34, 10)
                        g.pillar(42, 10)
                        g.bricks(46..50, 9); g.set(48, 9, '?')
                        g.bricks(55..59, 10); g.set(57, 6, 'P')
                        g.stairUp(63, 12, 3)
                        g.pillar(72, 9); g.set(71, 11, 'S')
                        g.bricks(77..80, 9)
                        g.bricks(85..89, 10); g.set(87, 10, '?')
                        g.pillar(99, 10)
                        g.stairUp(104, 12, 4)
                        g.flag(112)
                    },
                    enemies = listOf(
                        10 to EnemyKind.SHROOMLING,
                        19 to EnemyKind.SHELLBACK,
                        22 to EnemyKind.SHROOMLING,
                        37 to EnemyKind.SHELLBACK,
                        47 to EnemyKind.SHROOMLING,
                        51 to EnemyKind.SHROOMLING,
                        66 to EnemyKind.SHELLBACK,
                        68 to EnemyKind.SHROOMLING,
                        78 to EnemyKind.SHROOMLING,
                        82 to EnemyKind.SHELLBACK,
                        94 to EnemyKind.SHROOMLING
                    )
                )
            ),
            StageDefinition(
                stageId = "5-3",
                world = 5,
                stage = 3,
                title = "Sky Citadel",
                theme = WorldTheme.SKY_KINGDOM,
                timeLimitSeconds = 220,
                threeStarScore = 9400,
                twoStarScore = 5800,
                rows = buildStageRows(
                    length = 124,
                    pits = listOf(13..17, 27..32, 44..48, 58..64, 76..80, 92..97, 108..111),
                    lavaPits = emptyList(),
                    structures = { g ->
                        g.set(8, 9, 'P'); g.set(10, 9, '?')
                        g.pillar(15, 10)
                        g.bricks(28..31, 10); g.set(30, 6, '?')
                        g.pipe(37, 10)
                        g.stairUp(40, 12, 3)
                        g.pillar(46, 9); g.set(45, 11, 'S')
                        g.bricks(51..55, 9); g.set(53, 9, 'P')
                        g.bricks(59..63, 10); g.set(61, 6, '?')
                        g.stairUp(67, 12, 4)
                        g.stairDown(71, 12, 3)
                        g.pillar(78, 10)
                        g.bricks(83..88, 9); g.set(86, 5, 'P')
                        g.bricks(93..96, 10)
                        g.pipe(101, 10)
                        g.pillar(110, 10)
                        g.stairUp(113, 12, 5)
                        g.flag(120)
                    },
                    enemies = listOf(
                        11 to EnemyKind.SHELLBACK,
                        21 to EnemyKind.SHROOMLING,
                        24 to EnemyKind.SHELLBACK,
                        35 to EnemyKind.SHROOMLING,
                        50 to EnemyKind.SHELLBACK,
                        54 to EnemyKind.SHROOMLING,
                        66 to EnemyKind.SHROOMLING,
                        74 to EnemyKind.SHELLBACK,
                        84 to EnemyKind.SHROOMLING,
                        88 to EnemyKind.SHELLBACK,
                        100 to EnemyKind.SHROOMLING,
                        105 to EnemyKind.SHELLBACK
                    )
                )
            )

        )
    }

    fun getStage(world: Int, stage: Int): StageDefinition =
        stages.firstOrNull { it.world == world && it.stage == stage } ?: stages.first()

    /**
     * @brief Niveau suivant dans la campagne.
     * @param world Monde courant.
     * @param stage Niveau courant.
     * @return (monde, niveau) suivant, ou null après le dernier niveau.
     */
    fun getNextStage(world: Int, stage: Int): Pair<Int, Int>? {
        val nextStage = if (stage < STAGES_PER_WORLD) stage + 1 else 1
        val nextWorld = if (stage < STAGES_PER_WORLD) world else world + 1
        return if (nextWorld <= WORLD_COUNT) nextWorld to nextStage else null
    }

    fun parse(def: StageDefinition): ParsedLevel {
        val rowCount = def.rows.size
        val colCount = def.rows.maxOf { it.length }
        val tiles = Array(colCount) { Array(rowCount) { TileKind.EMPTY } }
        val coins = mutableSetOf<Long>()
        val enemies = mutableListOf<EnemyEntity>()
        var spawnX = 3f
        var spawnY = 11f
        var nextEnemyId = 1

        // First pass: simple tiles, coins, spawn, enemies
        for (r in 0 until rowCount) {
            val rowStr = def.rows[r]
            for (c in 0 until colCount) {
                val ch = if (c < rowStr.length) rowStr[c] else '.'
                when (ch) {
                    'G' -> tiles[c][r] = TileKind.GROUND
                    'B' -> tiles[c][r] = TileKind.BRICK
                    '?' -> tiles[c][r] = TileKind.QUESTION_COIN
                    'P' -> tiles[c][r] = TileKind.QUESTION_POWERUP
                    'S' -> tiles[c][r] = TileKind.STONE
                    'V' -> tiles[c][r] = TileKind.LAVA
                    'C' -> coins.add(GameWorldSnapshot.tileKey(c, r))
                    'H' -> {
                        spawnX = c.toFloat()
                        spawnY = r.toFloat()
                    }
                    'E' -> {
                        enemies.add(
                            EnemyEntity(
                                id = nextEnemyId++,
                                kind = EnemyKind.SHROOMLING,
                                x = c.toFloat(),
                                y = r.toFloat(),
                                vx = -1.9f
                            )
                        )
                    }
                    'K' -> {
                        enemies.add(
                            EnemyEntity(
                                id = nextEnemyId++,
                                kind = EnemyKind.SHELLBACK,
                                x = c.toFloat(),
                                y = r.toFloat(),
                                vx = -2.1f
                            )
                        )
                    }
                }
            }
        }

        // Second pass: multi-tile structures (T pipes and F flagpole)
        for (r in 0 until rowCount) {
            val rowStr = def.rows[r]
            for (c in 0 until colCount) {
                val ch = if (c < rowStr.length) rowStr[c] else '.'
                if (ch == 'T' && c + 1 < colCount) {
                    tiles[c][r] = TileKind.PIPE_TOP_LEFT
                    tiles[c + 1][r] = TileKind.PIPE_TOP_RIGHT
                    for (pr in (r + 1) until (rowCount - 2)) {
                        tiles[c][pr] = TileKind.PIPE_BODY_LEFT
                        tiles[c + 1][pr] = TileKind.PIPE_BODY_RIGHT
                    }
                } else if (ch == 'F') {
                    tiles[c][4] = TileKind.FLAG_TOP
                    for (fr in 5..11) {
                        tiles[c][fr] = TileKind.FLAG_POLE
                    }
                    tiles[c][12] = TileKind.STONE
                }
            }
        }

        return ParsedLevel(
            definition = def,
            cols = colCount,
            rows = rowCount,
            tiles = tiles,
            coinPickups = coins,
            spawnX = spawnX,
            spawnY = spawnY,
            initialEnemies = enemies
        )
    }

    private class GridBuilder(val length: Int) {
        val grid = Array(15) { CharArray(length) { '.' } }

        fun set(c: Int, r: Int, ch: Char) {
            if (c in 0 until length && r in 0 until 15) {
                grid[r][c] = ch
            }
        }

        fun bricks(cols: IntRange, row: Int) {
            for (c in cols) set(c, row, 'B')
        }

        fun pipe(col: Int, topRow: Int) {
            set(col, topRow, 'T')
        }

        fun pillar(col: Int, topRow: Int) {
            for (r in topRow until 15) {
                set(col, r, 'S')
                set(col + 1, r, 'S')
            }
        }

        fun stairUp(startCol: Int, baseRow: Int, height: Int) {
            for (step in 0 until height) {
                val c = startCol + step
                for (h in 0..step) {
                    set(c, baseRow - h, 'S')
                }
            }
        }

        fun stairDown(startCol: Int, baseRow: Int, height: Int) {
            for (step in 0 until height) {
                val c = startCol + step
                for (h in 0 until (height - step)) {
                    set(c, baseRow - h, 'S')
                }
            }
        }

        fun stoneCeiling(cols: IntRange) {
            for (c in cols) set(c, 0, 'S')
        }

        fun flag(col: Int) {
            set(col, 4, 'F')
        }
    }

    private fun buildStageRows(
        length: Int,
        pits: List<IntRange>,
        lavaPits: List<IntRange>,
        structures: (GridBuilder) -> Unit,
        enemies: List<Pair<Int, EnemyKind>>
    ): List<String> {
        val g = GridBuilder(length)
        for (c in 0 until length) {
            val isPit = pits.any { c in it }
            val isLava = lavaPits.any { c in it }
            if (isLava) {
                g.set(c, 13, 'V')
                g.set(c, 14, 'V')
            } else if (!isPit) {
                g.set(c, 13, 'G')
                g.set(c, 14, 'G')
            }
        }
        g.set(3, 12, 'H')
        structures(g)
        for ((col, kind) in enemies) {
            val ch = if (kind == EnemyKind.SHROOMLING) 'E' else 'K'
            g.set(col, 12, ch)
        }
        return g.grid.map { String(it) }
    }
}
