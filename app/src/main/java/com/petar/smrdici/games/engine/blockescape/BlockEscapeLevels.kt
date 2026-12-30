package com.petar.smrdici.games.engine.blockescape

object BlockEscapeLevels {

    private val rawLevels = listOf(
        6 to "BBBoooooGooHAAGooHFoCCDDFoooooEEoooo",
        6 to "oBBEooooDEFGAADEFGoooooooCCooooooooo",
        7 to "oIBBBooIoJCCAAoJoKDDDEEKooFFooooGGHH",
        7 to "oBBooHooGooHAAGooHFoCCDDFoooEEoooooo",
        7 to "DBBoFoDoooFoDAAoFoooEoooooECCooooooo",
        7 to "oooooGooooFGooAAFGoDoEBBoDoEoooDoCCC",
        8 to "oBBBoIoCCCoIAAoHoIoooHooGDDDooGEEFFF",
        8 to "oBBBoGooCCoGooEAAGooEFoooooFDDoooooo",
        8 to "ooDFBBooDFGooAAoGoooCCHoooEoHoooEooo",
        8 to "oooooHooFBBHAAFoGHoEooGooEoCCCoooDDD",
        8 to "ooEBBHooEoFHoAAoFHooooGoCCCoGooooDDD",
        8 to "BBoCCooooHIJAAoHIJoGDDEEoGooooFFoooo",
        8 to "oooooGooooFGAAooFGEBBBCCEoooooEoooDD",
        8 to "ooGooJoEGooJoEAAoJDEHBBBDFHoIoDFCCIo",
        8 to "ooEooIooEFGIAAEFGIoDBBHooDooHooCCooo",
        8 to "oooooHBBoooHFAAooHFoooooGoooCCGDDDEE",
        9 to "DoEBBBDoEoFHDAAoFHCCCoGoooooGooooooo",
        9 to "oBBBCCDDoKoLAAoKoLJEEEFFJoGGooHHIIoo",
        9 to "oFoBBBoFoIooAAoIJKoGCCJKoGHoooDDHEEo",
        9 to "GoooooGBBCCCGAAoHIDDEEHIoooooJooFFFJ",
        9 to "oooFBBoooFHoAAoGHoEooGooECCCDDEooooo",
        9 to "ooooIoBBBoIoGAAoIoGoCCCoHoDDDoHEEFFo",
        9 to "ooBBCCooDDEEAAGHoIooGHoIooGooJoFFooJ",
        10 to "EoFBBoEoFoHIEAAoHIooooooooGCCoDDGooo",
        10 to "FBBBCCFooDDDFAAHIJoooHIJooGoIKooGEEK",
        10 to "oooooIoBBoHIAAGoHIoFGooooFCCDDoooEEE",
        10 to "BBCCCoDDooJoHAAoJoHoooJoIEEFFoIoGGGo",
        10 to "EooBBBECCDDDAAGHoIFoGHoIFoGooJoooooJ",
        10 to "oooooKBBoHJKEAAHJKEGCCCoFGoIooFooIDD",
        10 to "GBBBCCGIDDEEGIAAoJHIoooJHooooKFFFooK",
        10 to "oooooJBBBooJHAAooJHoCCDDIoooEEIFFFGG",
        10 to "oDBBBooDCCCJAAFGHJoEFGHooEFGIoooooIo",
        10 to "oBBBoJCCDDoJAAoIooEEoIooHFFGGGHooooo",
        10 to "FoHBBoFoHCCCFAAIJooGoIJooGDDDoEEEooo",
        10 to "oooooIooGHoIAAGHoIFooBBBFCCCDDFoooEE",
        10 to "oBBBoJCCCDDJAAFGIJooFGIooooHIooooHEE",
        10 to "FBBBIoFoCCIJFAAHIJDDDHooGoEEEoGooooo",
        10 to "ooIooKEGIooKEGJAAKFHJBBBFHCCDDoooooo",
        10 to "ooFBBBooFGCCAAFGIoEDDHIoEooHJoooooJo",
        10 to "DoEGBBDoEGIoDAAHIoooFHooooFHCCoooooo",
        10 to "oFoooooFBBBIAAoGHIEooGHoECCCDDEooooo",
        11 to "oBBBCCoDDDEEAAHIJKooHIJKoGoIJLoGFFFL",
        11 to "ooooooBBooHoAAooHoFCCCHoFGDDEEFGoooo",
        11 to "ooHBBBFoHoJoFAAIJooooICCGDDIooGEEEoo",
        11 to "ooooIKEGooIKEGAAJKFBBoJoFoHCCoooHoDD",
        11 to "BBCCCoFoooIoFoAAIoFoGoooooGHDDEEEHoo",
        11 to "FBBBooFoooIJAAooIJCCCDDJoGoHEEoGoHoo",
        11 to "FBBCCJFoHDDJAAHooJGoooIoGEEoIoGooooo",
        11 to "ooooJKBBCCJKAAGIoKEoGIooEFHIooEFHDDD",
        11 to "oDEFoooDEFBBoDAAGIooooGICCooHoooooHo",
        11 to "HooBBLHCCCKLAAoJKLDDoJEEIooFFFIGGGoo",
        12 to "ooooJoFooIJKFAAIJKGHooooGHBBCCoHDDEE",
        12 to "oooooKBBCCJKooAAJKoooIDDHooIEEHFFFGG",
        12 to "GoBBoLGCCCKLAAoJKLHIoJDDHIoEEEoIoFFF",
        12 to "oIBBCCoIoKDDAAoKLoHEEELoHoJFFoGGJooo",
        12 to "ooBBBKoooCCKAAooJKDDooJoIEEFFFIGGGHH",
        12 to "ooFoooooFBBBAAFoHIECCGHIEooGoJDDoGoJ",
        12 to "BBCCCIooFGHIAAFGHJEoDDHJEoooooEooooo",
        12 to "oBBICCoDDIJKoAAIJKEEHooLGoHooLGFFFoo",
        12 to "oFBBIJoFoHIJAAoHIoEGooooEGCCDDoooooo",
        12 to "oBBoJKCCDDJKAAFHJKooFHooooGIooooGIEE",
        12 to "FBBooKFCCDDKoGHAAKoGHJoooGIJEEooIooo",
        12 to "GIoBBBGIoJKLHAAJKLHooCCCDDoooMEEEFFM",
        12 to "oBBCCMoDDEEMAAIJLMHoIJLoHFFKoooooKGG",
        13 to "EoGBBBEoGHCCFAAHooFooooIFDDDoIoooooo",
        13 to "oIoooooIBBCCAAoJKoDDoJKoHEEEFFHGGGoo",
        13 to "GoHBBBGoHIoMAAHIKMoCCJKMoDDJLoEEFFLo",
        13 to "ooBBCCDDDoKLHAAoKLHJooKMIJEEEMIFFGGo",
        13 to "BBBooMHCCDDMHJAALoIJEELoIJoKLoIFFKGG",
        13 to "oooooKEGooJKEGAAJKEGHIBBFoHIooFCCCDD",
        14 to "FooIooFBBICCAAoIJoGHDDJoGHooKoEEooKo",
        14 to "BBJooMoHJoLMoHAALMoHKCCCGIKoDDGIEEFF",
        14 to "IBBCCMIoDDDMJAAoLMJEEELooKFFGGoKoHHH",
        14 to "oooHBBoooHCCoAAIJKoDDIJKooGEELooGFFL",
        14 to "oBBoooooGCCoAAGHooooGHDDoEEEIooFFoIo",
        14 to "EoHBBLEoHoJLFAAoJLFGCCKoFGoIKooooIDD",
        14 to "BBBCCLIDDDoLIAAKoLIJoKEEoJoFFFoJGGHH",
        14 to "FGoJBBFGHJoLoGHAALCCCKooooIKDDooIEEo",
        14 to "ooBBCCooHooJooHAAJDDHEEJoooIFFoGGIoo",
        15 to "BBCCKLooGIKLAAGIoLooHJooooHJDDoEEEFF",
        15 to "oBBCCKooDDDKAAooJLGHEEJLGHIoJLGHIFFo",
        15 to "DoFoooDoFBBBAAoGHIoEoGHIoECCCIoEoooo",
        15 to "BBCCCJFDDoIJFGAAIKFGHooKoGHEEKoooooo",
        16 to "JBBCCNJoLooNKoLAANKDDDEEFFoMGGHHoMII",
        17 to "GHIBBBGHICCLGHAAKLoooJKLoooJDDEEFFoo",
        17 to "oooHIoBBBHIoAAGoooCCGoJoFoDDJoFoEEEo",
        18 to "oBBCCNDDKEENAAKoMNJFFFMoJGGLHHIIoLoo",
        18 to "HJBBCCHJoLooAAoLooIKDDEEIKFFMNGGooMN",
        18 to "GooooMGBBKLMAAJKLMooJCCCHIJDDDHIEEFF",
        18 to "BBBoHIooGoHIAAGoHJFoCCCJFoDDEEFooooo",
        18 to "GHBBoLGHIKoLAAIKooooJCCCDDJoooEEEFFo",
        18 to "oIBBCCoIJoooAAJoKLHDDoKLHEEEoLHFFFGG",
        18 to "BBCCLMHoooLMHJAALMIJoDDoIooKEEIFFKGG",
        19 to "HBBCCCHooDDLIooAALIEEoKMFFJoKMooJGGo",
        20 to "BBCCJLoDDIJLoAAIKooEEIKooGHooooGHFFF",
        20 to "GHBBCCGHDDJKAAooJKEEEoJLooIFFLooIooo",
        22 to "IoJoBBIoJooLIAAoKLCCDDKMEEFFFMGGGHHo",
        23 to "IBBoKoIoJoKLAAJooLCCCDDLEEFFoooGGGHH",
        24 to "GHIoBBGHIoCCAAJooLDDJoKLEEEoKMFFoooM",
        27 to "BBCCCKoooJoKAAoJoLHDDEELHoIFFFGGIooo"
    )

    val levels: List<BlockEscapeLevel> by lazy {
        rawLevels.mapIndexed { index, (moves, board) ->
            BlockEscapeLevel(
                number = index + 1,
                name = "Nivo ${index + 1} ($moves poteza)",
                blocks = parseBoardString(board)
            )
        }
    }

    fun createState(levelIndex: Int): BlockEscapeGameState {
        val safeIndex = levelIndex.coerceIn(0, levels.lastIndex)
        val level = levels[safeIndex]
        return BlockEscapeGameState(
            levelIndex = safeIndex,
            gridSize = level.gridSize,
            exitRow = level.exitRow,
            blocks = level.blocks,
            moves = 0,
            isWon = false
        )
    }

    private fun parseBoardString(board: String): List<EscapeBlock> {
        val blocks = mutableListOf<EscapeBlock>()
        val visited = BooleanArray(36)

        for (r in 0 until 6) {
            for (c in 0 until 6) {
                val idx = r * 6 + c
                val ch = board[idx]
                if (ch == 'o' || ch == 'x' || visited[idx]) continue

                val isHorizontal = (c + 1 < 6 && board[r * 6 + (c + 1)] == ch)
                var length = 0

                if (isHorizontal) {
                    while (c + length < 6 && board[r * 6 + (c + length)] == ch) {
                        visited[r * 6 + (c + length)] = true
                        length++
                    }
                } else {
                    while (r + length < 6 && board[(r + length) * 6 + c] == ch) {
                        visited[(r + length) * 6 + c] = true
                        length++
                    }
                }

                blocks.add(
                    EscapeBlock(
                        id = if (ch == 'A') "target" else "b_$ch",
                        row = r,
                        col = c,
                        length = length,
                        orientation = if (isHorizontal) BlockOrientation.HORIZONTAL else BlockOrientation.VERTICAL,
                        isTarget = (ch == 'A')
                    )
                )
            }
        }
        return blocks
    }
}