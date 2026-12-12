package com.example.game

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

object PixelSprites {

    private fun buildBitmap(rows: List<String>, palette: Map<Char, Int>): ImageBitmap {
        val h = rows.size
        val w = rows.first().length
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            val row = rows[y]
            for (x in 0 until w) {
                val ch = if (x < row.length) row[x] else '.'
                pixels[y * w + x] = palette[ch] ?: 0x00000000
            }
        }
        val bmp = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
        return bmp.asImageBitmap()
    }

    private fun buildFlipped(rows: List<String>, palette: Map<Char, Int>): ImageBitmap {
        val h = rows.size
        val w = rows.first().length
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            val row = rows[y]
            for (x in 0 until w) {
                val srcX = w - 1 - x
                val ch = if (srcX < row.length) row[srcX] else '.'
                pixels[y * w + x] = palette[ch] ?: 0x00000000
            }
        }
        val bmp = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
        return bmp.asImageBitmap()
    }

    private val normalPalette = mapOf(
        '.' to 0x00000000,
        'K' to 0xFF1A1412.toInt(), // dark outline
        'R' to 0xFFE52521.toInt(), // red cap / shirt
        'H' to 0xFFFF5C58.toInt(), // red highlight
        'S' to 0xFFFFC994.toInt(), // skin
        'B' to 0xFF2860D8.toInt(), // blue overalls
        'L' to 0xFF4B8BFF.toInt(), // blue highlight
        'Y' to 0xFFFBD000.toInt(), // gold buttons
        'N' to 0xFF6E3B1A.toInt(), // brown boots / hair
        'W' to 0xFFFFFFFF.toInt()  // white
    )

    private val firePalette = normalPalette.toMutableMap().apply {
        put('R', 0xFFF8F9FA.toInt()) // white cap / trim
        put('H', 0xFFFFFFFF.toInt())
        put('B', 0xFFE52521.toInt()) // fiery red overalls
        put('L', 0xFFFF6A4D.toInt())
    }

    private val smallIdleRows = listOf(
        ".....RRRRRR.....",
        "....RRRRRRRR....",
        "....NNNNSNK.....",
        "...NSNSSSNSS....",
        "...NSNNSSSNSS...",
        "...NNSSSSNNNN...",
        ".....SSSSSS.....",
        "....RRBRRBR.....",
        "...RRRBRRBRRR...",
        "..RRRRBBBBBRRR..",
        "..SS.BYBBYB.SS..",
        ".....BBBBBB.....",
        "....BBB..BBB....",
        "...NNN....NNN...",
        "..NNNN....NNNN..",
        "................"
    )

    private val smallRunRows = listOf(
        ".....RRRRRR.....",
        "....RRRRRRRR....",
        "....NNNNSNK.....",
        "...NSNSSSNSS....",
        "...NSNNSSSNSS...",
        "...NNSSSSNNNN...",
        ".....SSSSSS.....",
        "....RRRBRRB.....",
        "...RRRRBBBBSS...",
        "..SS.RBYBBY.....",
        ".....BBBBBB.....",
        "....BBBBBBBB....",
        "...NNN....NNN...",
        "..NNNN.....NNN..",
        "................",
        "................"
    )

    private val smallJumpRows = listOf(
        ".....RRRRRR..SS.",
        "....RRRRRRRR.SS.",
        "....NNNNSNK..RR.",
        "...NSNSSSNSSRRR.",
        "...NSNNSSSNSSR..",
        "...NNSSSSNNNN...",
        ".....SSSSSS.....",
        "..SSRRRRBRRB....",
        "..SSRRRBBBB.....",
        ".....BYBBBB.....",
        "....BBBBBBBB....",
        "...NN.BBBB.NNN..",
        "..NNN......NNN..",
        "................",
        "................",
        "................"
    )

    private val bigIdleRows = listOf(
        ".....RRRRRR.....",
        "....RRRRRRRR....",
        "....HRRRRRRH....",
        "....NNNNSNK.....",
        "...NSNSSSNSS....",
        "...NSNNSSSNSS...",
        "...NNSSSSNNNN...",
        ".....SSSSSS.....",
        "....RRBRRBR.....",
        "...RRRBRRBRRR...",
        "..RRRRBRRBRRRR..",
        "..SS.RBBBBBR.SS.",
        "..SS.BYBBYB..SS.",
        ".....BBBBBB.....",
        "....BBBBBBBB....",
        "....BBBBBBBB....",
        "....BBB..BBB....",
        "....BBB..BBB....",
        "...NNN....NNN...",
        "...NNN....NNN...",
        "..NNNN....NNNN..",
        "................"
    )

    private val bigRunRows = listOf(
        ".....RRRRRR.....",
        "....RRRRRRRR....",
        "....HRRRRRRH....",
        "....NNNNSNK.....",
        "...NSNSSSNSS....",
        "...NSNNSSSNSS...",
        "...NNSSSSNNNN...",
        ".....SSSSSS.....",
        "....RRRBRRB.....",
        "...RRRRBRRBR....",
        "..SS.RRBBBBSS...",
        ".....RBYBBY.....",
        ".....BBBBBB.....",
        "....BBBBBBBB....",
        "....BBBBBBBB....",
        "...BBBB..BBBB...",
        "..NNN......NNN..",
        "..NNNN.....NNNN.",
        "................",
        "................",
        "................",
        "................"
    )

    private val bigJumpRows = listOf(
        ".....RRRRRR..SS.",
        "....RRRRRRRR.SS.",
        "....HRRRRRRHRRR.",
        "....NNNNSNK.RRR.",
        "...NSNSSSNSSRR..",
        "...NSNNSSSNSS...",
        "...NNSSSSNNNN...",
        ".....SSSSSS.....",
        "..SSRRRRBRRB....",
        "..SSRRRBRRBB....",
        ".....RBYBBBB....",
        ".....BBBBBBBB...",
        "....BBBBBBBB....",
        "...NNN.BBBB.....",
        "..NNN.....NNN...",
        "..NNN.....NNNN..",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................"
    )

    val heroSmallIdleR by lazy { buildBitmap(smallIdleRows, normalPalette) }
    val heroSmallIdleL by lazy { buildFlipped(smallIdleRows, normalPalette) }
    val heroSmallRunR by lazy { buildBitmap(smallRunRows, normalPalette) }
    val heroSmallRunL by lazy { buildFlipped(smallRunRows, normalPalette) }
    val heroSmallJumpR by lazy { buildBitmap(smallJumpRows, normalPalette) }
    val heroSmallJumpL by lazy { buildFlipped(smallJumpRows, normalPalette) }

    val heroBigIdleR by lazy { buildBitmap(bigIdleRows, normalPalette) }
    val heroBigIdleL by lazy { buildFlipped(bigIdleRows, normalPalette) }
    val heroBigRunR by lazy { buildBitmap(bigRunRows, normalPalette) }
    val heroBigRunL by lazy { buildFlipped(bigRunRows, normalPalette) }
    val heroBigJumpR by lazy { buildBitmap(bigJumpRows, normalPalette) }
    val heroBigJumpL by lazy { buildFlipped(bigJumpRows, normalPalette) }

    val heroFireIdleR by lazy { buildBitmap(bigIdleRows, firePalette) }
    val heroFireIdleL by lazy { buildFlipped(bigIdleRows, firePalette) }
    val heroFireRunR by lazy { buildBitmap(bigRunRows, firePalette) }
    val heroFireRunL by lazy { buildFlipped(bigRunRows, firePalette) }
    val heroFireJumpR by lazy { buildBitmap(bigJumpRows, firePalette) }
    val heroFireJumpL by lazy { buildFlipped(bigJumpRows, firePalette) }

    private val shroomPalette = mapOf(
        '.' to 0x00000000,
        'K' to 0xFF1F110B.toInt(),
        'B' to 0xFFA64A1E.toInt(),
        'L' to 0xFFD97236.toInt(),
        'C' to 0xFFFAD8A8.toInt(),
        'W' to 0xFFFFFFFF.toInt()
    )

    val shroomWalk1 by lazy {
        buildBitmap(
            listOf(
                "......KKKK......",
                "....KKBBBBKK....",
                "...KBBLLLLBBK...",
                "..KBBBBBBBBBBK..",
                ".KBBKKBBBBKKBBK.",
                ".KBKWWKBBKWWKBK.",
                "KBBKWKKBBKKWKBBK",
                "KBBBBBBBBBBBBBBK",
                "KBBBBBBBBBBBBBBK",
                ".KKKKCCCCCCKKKK.",
                "...KCCCCCCCCK...",
                "...KCCCCCCCCK...",
                "..KKKCCCCCCKKK..",
                ".KKKKK....KKKKK.",
                ".KKKKK....KKKKK.",
                "................"
            ),
            shroomPalette
        )
    }

    val shroomWalk2 by lazy {
        buildBitmap(
            listOf(
                "......KKKK......",
                "....KKBBBBKK....",
                "...KBBLLLLBBK...",
                "..KBBBBBBBBBBK..",
                ".KBBKKBBBBKKBBK.",
                ".KBKWWKBBKWWKBK.",
                "KBBKWKKBBKKWKBBK",
                "KBBBBBBBBBBBBBBK",
                "KBBBBBBBBBBBBBBK",
                ".KKKKCCCCCCKKKK.",
                "...KCCCCCCCCK...",
                "...KCCCCCCCCK...",
                "...KKKK..KKKK...",
                "..KKKKK..KKKKK..",
                "................",
                "................"
            ),
            shroomPalette
        )
    }

    val shroomSquished by lazy {
        buildBitmap(
            listOf(
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "....KKKKKKKK....",
                "..KKBBBBBBBBKK..",
                ".KBBKKBBBBKKBBK.",
                "KBBBBBBBBBBBBBBK",
                "KBBBCCCCCCCCBBBK",
                ".KKKKKKKKKKKKKK.",
                "................",
                "................"
            ),
            shroomPalette
        )
    }

    private val shellPalette = mapOf(
        '.' to 0x00000000,
        'K' to 0xFF102414.toInt(),
        'G' to 0xFF33B249.toInt(),
        'H' to 0xFF75EA68.toInt(),
        'Y' to 0xFFFCE272.toInt(),
        'W' to 0xFFFFFFFF.toInt(),
        'N' to 0xFFCC8B3C.toInt()
    )

    private val shellWalkRows = listOf(
        ".........KKKK...",
        "........KYYYYK..",
        ".......KYWKKYYK.",
        ".......KYWKYYYYK",
        "..KKKKKKYYYYYYYK",
        ".KGGGGGGKKYYYYK.",
        "KGGHHGGGGGKKYYK.",
        "KGGGGGGGGGGKYYK.",
        "KGGHHGGGGGGKYYK.",
        "KGGGGGGGGGGKYYK.",
        ".KKKKKKKKKKKKK..",
        "..KYYYYYYYYYK...",
        "..KYYYYYYYYYK...",
        "..KNN....KNN....",
        ".KNNN....KNNN...",
        "................"
    )

    val shellWalkR by lazy { buildBitmap(shellWalkRows, shellPalette) }
    val shellWalkL by lazy { buildFlipped(shellWalkRows, shellPalette) }

    val shellTucked by lazy {
        buildBitmap(
            listOf(
                "................",
                "................",
                "....KKKKKKKK....",
                "..KKGGGGGGGGKK..",
                ".KGGHHGGGGGGHHK.",
                "KGGGGGGGGGGGGGGK",
                "KGGHHGGGGGGHHGGK",
                "KGGGGGGGGGGGGGGK",
                "KWWWWWWWWWWWWWWK",
                ".KYYYYYYYYYYYYK.",
                ".KYYYYYYYYYYYYK.",
                "..KKKKKKKKKKKK..",
                "................",
                "................",
                "................",
                "................"
            ),
            shellPalette
        )
    }

    private val mushroomPalette = mapOf(
        '.' to 0x00000000,
        'K' to 0xFF21130E.toInt(),
        'R' to 0xFFE52521.toInt(),
        'W' to 0xFFFFFFFF.toInt(),
        'C' to 0xFFFFDDA8.toInt()
    )

    val superMushroom by lazy {
        buildBitmap(
            listOf(
                ".....KKKKKK.....",
                "...KKRRRRRRKK...",
                "..KRRWWWRRWWWK..",
                ".KRWWWWWRRWWWWK.",
                "KRWWWWWWRRWWWWWK",
                "KRRRRRRRRRRRRRRK",
                "KRWWWRRRRRRWWWRK",
                "KRRRRRRRRRRRRRRK",
                ".KKKKKKKKKKKKKK.",
                "...KCCCCCCCCK...",
                "...KCCKCCKCCK...",
                "...KCCKCCKCCK...",
                "...KCCCCCCCCK...",
                "....KCCCCCCK....",
                ".....KKKKKK.....",
                "................"
            ),
            mushroomPalette
        )
    }

    private val flowerPalette = mapOf(
        '.' to 0x00000000,
        'K' to 0xFF1F160D.toInt(),
        'R' to 0xFFFF3B1F.toInt(),
        'O' to 0xFFFF9B19.toInt(),
        'Y' to 0xFFFFEA47.toInt(),
        'W' to 0xFFFFFFFF.toInt(),
        'G' to 0xFF3CB043.toInt()
    )

    val fireFlower by lazy {
        buildBitmap(
            listOf(
                "....KKKKKKKK....",
                "..KKRRRRRRRRKK..",
                ".KRRROOOOOORRRK.",
                "KRROOYYYYYYOORRK",
                "KROYWWKKKKWWYORK",
                "KROYWWKKKKWWYORK",
                "KRROOYYYYYYOORRK",
                ".KRRROOOOOORRRK.",
                "..KKKKKKKKKKKK..",
                "......KKKK......",
                ".KK...KGGK...KK.",
                "KGGK..KGGK..KGGK",
                "KGGGK.KGGK.KGGGK",
                ".KGGGGGGGGGGGGK.",
                "...KKKKKKKKKK...",
                "................"
            ),
            flowerPalette
        )
    }

    private val blockPalette = mapOf(
        '.' to 0x00000000,
        'K' to 0xFF24140B.toInt(),
        'Y' to 0xFFFBD000.toInt(),
        'H' to 0xFFFFF08A.toInt(),
        'D' to 0xFFD17D00.toInt(),
        'B' to 0xFFC84C0C.toInt(),
        'M' to 0xFFA13504.toInt(),
        'L' to 0xFFE6783C.toInt(),
        'G' to 0xFF7D859C.toInt(),
        'S' to 0xFF4F576E.toInt(),
        'W' to 0xFFB8C0D9.toInt()
    )

    val questionBlock1 by lazy {
        buildBitmap(
            listOf(
                "KKKKKKKKKKKKKKKK",
                "KHHHHHHHHHHHHHHK",
                "KHYYKYYYYYYKYYDK",
                "KHYYYYKKKKYYYYDK",
                "KHYYYKKHHKKYYYDK",
                "KHYYYKKYYKKYYYDK",
                "KHYYYYYYKKYYYYDK",
                "KHYYYYYKKYYYYYDK",
                "KHYYYYYKKYYYYYDK",
                "KHYYYYYYYYYYYYDK",
                "KHYYYYYKKYYYYYDK",
                "KHYYYYYKKYYYYYDK",
                "KHYYKYYYYYYKYYDK",
                "KHYYYYYYYYYYYYDK",
                "KDDDDDDDDDDDDDDK",
                "KKKKKKKKKKKKKKKK"
            ),
            blockPalette
        )
    }

    val questionBlock2 by lazy {
        buildBitmap(
            listOf(
                "KKKKKKKKKKKKKKKK",
                "KYYYYYYYYYYYYYYK",
                "KYDDKDDDDDDKDDDK",
                "KYDDDDKKKKDDDDDK",
                "KYDDDKKYYKKDDDDK",
                "KYDDDKKDDKKDDDDK",
                "KYDDDDDDKKDDDDDK",
                "KYDDDDDKKDDDDDDK",
                "KYDDDDDKKDDDDDDK",
                "KYDDDDDDDDDDDDDK",
                "KYDDDDDKKDDDDDDK",
                "KYDDDDDKKDDDDDDK",
                "KYDDKDDDDDDKDDDK",
                "KYDDDDDDDDDDDDDK",
                "KDDDDDDDDDDDDDDK",
                "KKKKKKKKKKKKKKKK"
            ),
            blockPalette
        )
    }

    val usedBlock by lazy {
        buildBitmap(
            listOf(
                "KKKKKKKKKKKKKKKK",
                "KGGGGGGGGGGGGGGK",
                "KGSSKSSSSSSKSSSK",
                "KGSSSSSSSSSSSSSK",
                "KGSSSSSSSSSSSSSK",
                "KGSSSSSSSSSSSSSK",
                "KGSSSSSSSSSSSSSK",
                "KGSSSSSSSSSSSSSK",
                "KGSSSSSSSSSSSSSK",
                "KGSSSSSSSSSSSSSK",
                "KGSSSSSSSSSSSSSK",
                "KGSSSSSSSSSSSSSK",
                "KGSSKSSSSSSKSSSK",
                "KGSSSSSSSSSSSSSK",
                "KSSSSSSSSSSSSSSK",
                "KKKKKKKKKKKKKKKK"
            ),
            blockPalette
        )
    }

    val brickBlock by lazy {
        buildBitmap(
            listOf(
                "LLLLLLLLLLLLLLLK",
                "LBBBBBBKBBBBBBBK",
                "LBBBBBBKBBBBBBBK",
                "LMMMMMMKMMMMMMMK",
                "KKKKKKKKKKKKKKKK",
                "BBKBBBBBBBKBBBBK",
                "BBKBBBBBBBKBBBBK",
                "MMKMMMMMMMKMMMMK",
                "KKKKKKKKKKKKKKKK",
                "LBBBBBBKBBBBBBBK",
                "LBBBBBBKBBBBBBBK",
                "LMMMMMMKMMMMMMMK",
                "KKKKKKKKKKKKKKKK",
                "BBKBBBBBBBKBBBBK",
                "MMKMMMMMMMKMMMMK",
                "KKKKKKKKKKKKKKKK"
            ),
            blockPalette
        )
    }

    val stoneBlock by lazy {
        buildBitmap(
            listOf(
                "WWWWWWWWWWWWWWWK",
                "WGGGGGGGGGGGGGSK",
                "WGGWWWWWWWWGGGSK",
                "WGWGGGGGGGGWGSK.",
                "WGWGSSSSSSGWGSK.",
                "WGWGSGGGGSGWGSK.",
                "WGWGSGGGGSGWGSK.",
                "WGWGSSSSSSGWGSK.",
                "WGWGGGGGGGGWGSK.",
                "WGWGGGGGGGGWGSK.",
                "WGWSSSSSSSSWGSK.",
                "WGGSSSSSSSSGGGSK",
                "WGGGGGGGGGGGGGSK",
                "WSSSSSSSSSSSSSSK",
                "WSSSSSSSSSSSSSSK",
                "KKKKKKKKKKKKKKKK"
            ),
            blockPalette
        )
    }

    private val coinPalette = mapOf(
        '.' to 0x00000000,
        'K' to 0xFF332000.toInt(),
        'Y' to 0xFFFBD000.toInt(),
        'H' to 0xFFFFF59D.toInt(),
        'D' to 0xFFD48800.toInt()
    )

    val coinFrame1 by lazy {
        buildBitmap(
            listOf(
                ".....KKKKKK.....",
                "...KKHHHHYYKK...",
                "..KHHYYYYYYDDK..",
                ".KHHYYDDDDYYDDK.",
                ".KHYYDHHHHYDYYK.",
                "KHHYYDH..HYDYDDK",
                "KHHYYDH..HYDYDDK",
                "KHHYYDH..HYDYDDK",
                "KHHYYDH..HYDYDDK",
                "KHHYYDH..HYDYDDK",
                ".KHYYDHHHHYDYYK.",
                ".KHHYYDDDDYYDDK.",
                "..KHHYYYYYYDDK..",
                "...KKDDDDDDKK...",
                ".....KKKKKK.....",
                "................"
            ),
            coinPalette
        )
    }

    val coinFrame2 by lazy {
        buildBitmap(
            listOf(
                "......KKKK......",
                ".....KHHHHK.....",
                "....KHHYYDDK....",
                "....KHYDDYDK....",
                "....KHYDHYDK....",
                "....KHYDHYDK....",
                "....KHYDHYDK....",
                "....KHYDHYDK....",
                "....KHYDHYDK....",
                "....KHYDHYDK....",
                "....KHYDDYDK....",
                "....KHHYYDDK....",
                ".....KDDDDK.....",
                "......KKKK......",
                "................",
                "................"
            ),
            coinPalette
        )
    }

    val coinFrame3 by lazy {
        buildBitmap(
            listOf(
                ".......KK.......",
                "......KHHK......",
                "......KHYK......",
                "......KHYK......",
                "......KHYK......",
                "......KHYK......",
                "......KHYK......",
                "......KHYK......",
                "......KHYK......",
                "......KHYK......",
                "......KHYK......",
                "......KYDK......",
                "......KDDK......",
                ".......KK.......",
                "................",
                "................"
            ),
            coinPalette
        )
    }
}
