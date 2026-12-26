package com.anggasastra.keuanganku.data

/**
 * Parser ekspresi nominal ringan ala web app (src/calc.ts).
 * Mendukung: 50rb+25rb, 1,5jt, 100k-20rb, 100000*2, 100000-10%, tanda kurung.
 */
object ExpressionCalc {
    private val MULTIPLIER_REGEX = Regex("""(\d+(?:[.,]\d+)?)\s*(jt|juta|rb|ribu|k|m)\b""", RegexOption.IGNORE_CASE)

    fun evaluate(raw: String): Double? {
        var s = raw.trim()
            .replace("Rp", "", ignoreCase = true)
            .replace("rp", "")
            .replace(" ", "")
        if (s.isEmpty()) return null

        // Konversi shorthand: 1,5jt -> (1.5*1000000), 50rb -> (50*1000)
        s = MULTIPLIER_REGEX.replace(s) { m ->
            val numStr = m.groupValues[1].replace(",", ".")
            val mult = when (m.groupValues[2].lowercase()) {
                "jt", "juta", "m" -> 1_000_000.0
                "rb", "ribu", "k" -> 1_000.0
                else -> 1.0
            }
            val n = numStr.toDoubleOrNull() ?: return@replace m.value
            val v = n * mult
            if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
        }

        // Hapus pemisah ribuan titik bila diikuti 3 digit
        s = s.replace(Regex("""(?<=\d)\.(?=\d{3}(?!\d))"""), "")
        s = s.replace(",", ".")
        s = s.replace("x", "*", ignoreCase = true).replace("×", "*").replace("÷", "/")

        return try {
            val result = Parser(s).parse()
            if (result.isFinite() && result >= 0.0) result else null
        } catch (_: Exception) {
            null
        }
    }

    private class Parser(private val input: String) {
        private var pos = 0

        fun parse(): Double {
            val value = parseExpr()
            if (pos != input.length) throw IllegalArgumentException("Unexpected char")
            return value
        }

        private fun parseExpr(): Double {
            var left = parseTerm()
            while (pos < input.length) {
                val op = input[pos]
                if (op != '+' && op != '-') break
                pos++
                val pctStart = pos
                val right = parseTerm()
                // Support relative percentage: 100000-10% -> 90000
                left = if (pos > pctStart && input.getOrNull(pos - 1) == '%') {
                    if (op == '+') left + (left * right) else left - (left * right)
                } else {
                    if (op == '+') left + right else left - right
                }
            }
            return left
        }

        private fun parseTerm(): Double {
            var left = parseFactor()
            while (pos < input.length) {
                val op = input[pos]
                if (op != '*' && op != '/') break
                pos++
                val right = parseFactor()
                left = if (op == '*') left * right else left / right
            }
            return left
        }

        private fun parseFactor(): Double {
            if (pos >= input.length) throw IllegalArgumentException("EOF")
            val c = input[pos]
            if (c == '+') {
                pos++
                return parseFactor()
            }
            if (c == '-') {
                pos++
                return -parseFactor()
            }
            var value: Double
            if (c == '(') {
                pos++
                value = parseExpr()
                if (input.getOrNull(pos) != ')') throw IllegalArgumentException("Missing )")
                pos++
            } else {
                val start = pos
                while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
                if (start == pos) throw IllegalArgumentException("Expected number")
                value = input.substring(start, pos).toDouble()
            }
            if (pos < input.length && input[pos] == '%') {
                pos++
                value /= 100.0
            }
            return value
        }
    }
}
