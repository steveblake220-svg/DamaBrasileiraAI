package dama

object BoardReader {

    fun read(screen: Screen, left: Int, top: Int, size: Int): Board {
        val board = Board()
        val cell = size / 8.0
        for (r in 0..7) {
            for (c in 0..7) {
                if ((r + c) % 2 != 1) continue
                board.cells[r * 8 + c] = classify(screen, left, top, cell, r, c)
            }
        }
        return board
    }

    private fun classify(screen: Screen, left: Int, top: Int, cell: Double, r: Int, c: Int): Int {
        var vermelho = 0
        var branco = 0
        for (dy in intArrayOf(-1, 1)) {
            for (dx in intArrayOf(-1, 1)) {
                val x = (left + (c + 0.5 + dx * 0.22) * cell).toInt()
                val y = (top + (r + 0.5 + dy * 0.22) * cell).toInt()
                val px = screen.pixels[
                    y.coerceIn(0, screen.height - 1) * screen.width + x.coerceIn(0, screen.width - 1)
                ]
                val red = (px shr 16) and 0xFF
                val green = (px shr 8) and 0xFF
                val blue = px and 0xFF
                if (red > 150 && red > green + 70 && red > blue + 50) vermelho++
                if (red > 170 && green > 170 && blue > 170) branco++
            }
        }
        if (vermelho >= 3) return Board.BLACK
        if (branco >= 3) return Board.WHITE
        return 0
    }
}
