package com.cipher.mobile

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class KeyDef(
    val name: String,
    val cmd: String,
    val shiftName: String?,
    val shiftCmd: String?,
    val ctrlCmd: String?,
    val altCmd: String?,
    val fnName: String?,
    val fnCmd: String?,
    val altShiftCmd: String?
)

class KeyboardLayout(
    val rowNumbers: List<KeyDef>,
    val row1: List<KeyDef>,
    val row2: List<KeyDef>,
    val row3: List<KeyDef>,
    val rowSpace: List<KeyDef>
) {
    fun rows(): List<List<KeyDef>> = listOf(rowNumbers, row1, row2, row3, rowSpace)

    companion object {
        val CTRLSEQ = intArrayOf(
            0x00, 0x1B, 0x1C, 0x1D, 0x1E, 0x1F, 0x11,
            0x17, 0x12, 0x12, 0x19, 0x15, 0x10,
            0x01, 0x13, 0x04, 0x06,
            0x1A, 0x18, 0x03, 0x16, 0x02
        )

        const val CTRLSEQ_MARKER = "~CTRLSEQ~"
        const val ESCAPED_PREFIX = "ESCAPED|-- "

        fun load(context: Context): KeyboardLayout {
            val raw = context.assets.open("en-US.json").bufferedReader().use { it.readText() }
            val root = JSONObject(raw)
            return KeyboardLayout(
                rowNumbers = parseRow(root.getJSONArray("row_numbers")),
                row1 = parseRow(root.getJSONArray("row_1")),
                row2 = parseRow(root.getJSONArray("row_2")),
                row3 = parseRow(root.getJSONArray("row_3")),
                rowSpace = parseRow(root.getJSONArray("row_space"))
            )
        }

        private fun parseRow(arr: JSONArray): List<KeyDef> {
            val out = ArrayList<KeyDef>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    KeyDef(
                        name = o.optString("name", ""),
                        cmd = o.optString("cmd", ""),
                        shiftName = optStringOrNull(o, "shift_name"),
                        shiftCmd = optStringOrNull(o, "shift_cmd"),
                        ctrlCmd = optStringOrNull(o, "ctrl_cmd"),
                        altCmd = optStringOrNull(o, "alt_cmd"),
                        fnName = optStringOrNull(o, "fn_name"),
                        fnCmd = optStringOrNull(o, "fn_cmd"),
                        altShiftCmd = optStringOrNull(o, "altshift_cmd")
                    )
                )
            }
            return out
        }

        private fun optStringOrNull(o: JSONObject, key: String): String? =
            if (o.has(key)) o.optString(key) else null

        private val CTRLSEQ_RE = Regex("~~~CTRLSEQ(\\d+)~~~")

        fun resolveCmd(cmd: String): String = substituteCtrlSeq(cmd)

        fun substituteCtrlSeq(cmd: String): String =
            CTRLSEQ_RE.replace(cmd) { m -> ctrlSeqValue(m.groupValues[1].toIntOrNull()) }

        private fun ctrlSeqValue(n: Int?): String {
            if (n == null || n < 0 || n >= CTRLSEQ.size) return ""
            val c = CTRLSEQ[n]
            if (c == 0) return ""
            return c.toChar().toString()
        }
    }
}
