package com.cipher.mobile

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.widget.AppCompatButton

class KeyboardPanelView(
    context: Context,
    private val emitter: (String) -> Unit
) : LinearLayout(context) {

    private data class KeyEntry(val button: AppCompatButton, val def: KeyDef)

    private val keys = ArrayList<KeyEntry>()
    private val handler = Handler(Looper.getMainLooper())

    private var isShiftOn = false
    private var isCtrlOn = false
    private var isAltOn = false
    private var isCapsLockOn = false
    private var isFnOn = false

    private var isNextCircum = false
    private var isNextTrema = false
    private var isNextAcute = false
    private var isNextGrave = false
    private var isNextCaron = false

    private var repeatRunnable: Runnable? = null

    private val escapeChar: Char = KeyboardLayout.CTRLSEQ[1].toChar()

    private val keyBackground = GradientDrawable().apply {
        setColor(0xFF122B24.toInt())
    }

    init {
        orientation = VERTICAL
        val layout = KeyboardLayout.load(context)
        for (row in layout.rows()) {
            if (row.isEmpty()) continue
            val rowView = LinearLayout(context).apply { orientation = HORIZONTAL }
            for (def in row) {
                val btn = AppCompatButton(context, null, 0).apply {
                    background = keyBackground
                    setTextColor(0xFF00FFA3.toInt())
                    textSize = 10f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    gravity = Gravity.CENTER
                    minWidth = 0
                    minHeight = 0
                    setPadding(0, 0, 0, 0)
                    isAllCaps = false
                    isClickable = true
                    layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f).apply {
                        setMargins(dp(2), dp(2), dp(3), dp(3))
                    }
                    setOnTouchListener { v, ev ->
                        when (ev.actionMasked) {
                            MotionEvent.ACTION_DOWN -> {
                                v.isPressed = true
                                onKeyTouchDown(def)
                            }
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                v.isPressed = false
                                onKeyTouchUp(def)
                            }
                        }
                        true
                    }
                }
                keys.add(KeyEntry(btn, def))
                rowView.addView(btn)
            }
            addView(rowView)
        }
        refreshLabels()
    }

    private fun dp(v: Int): Int =
        (v * resources.displayMetrics.density + 0.5f).toInt()

    private fun isMomentary(cmd: String): Boolean {
        if (!cmd.startsWith(KeyboardLayout.ESCAPED_PREFIX)) return false
        val suffix = cmd.removePrefix(KeyboardLayout.ESCAPED_PREFIX)
        return suffix.startsWith("SHIFT:") ||
            suffix.startsWith("CTRL:") ||
            suffix.startsWith("ALT:")
    }

    private fun onKeyTouchDown(def: KeyDef) {
        if (isMomentary(def.cmd)) {
            when {
                def.cmd.removePrefix(KeyboardLayout.ESCAPED_PREFIX).startsWith("CTRL:") -> isCtrlOn = true
                def.cmd.removePrefix(KeyboardLayout.ESCAPED_PREFIX).startsWith("ALT:") -> isAltOn = true
                else -> isShiftOn = true
            }
        } else {
            pressKey(def)
            startRepeat(def)
        }
        refreshLabels()
    }

    private fun onKeyTouchUp(def: KeyDef) {
        if (isMomentary(def.cmd)) {
            when {
                def.cmd.removePrefix(KeyboardLayout.ESCAPED_PREFIX).startsWith("CTRL:") -> isCtrlOn = false
                def.cmd.removePrefix(KeyboardLayout.ESCAPED_PREFIX).startsWith("ALT:") -> isAltOn = false
                else -> isShiftOn = false
            }
            refreshLabels()
        } else {
            cancelRepeat()
        }
    }

    private fun startRepeat(def: KeyDef) {
        cancelRepeat()
        val r = object : Runnable {
            override fun run() {
                pressKey(def)
                handler.postDelayed(this, 70)
            }
        }
        repeatRunnable = r
        handler.postDelayed(r, 400)
    }

    private fun cancelRepeat() {
        repeatRunnable?.let { handler.removeCallbacks(it) }
        repeatRunnable = null
    }

    override fun onDetachedFromWindow() {
        cancelRepeat()
        super.onDetachedFromWindow()
    }

    fun refreshLabels() {
        for ((btn, def) in keys) {
            val label = when {
                isFnOn && def.fnName != null -> def.fnName
                (isShiftOn || isCapsLockOn) && def.shiftName != null -> def.shiftName
                else -> def.name
            }
            btn.text = sanitizeLabel(label)
        }
    }

    private fun sanitizeLabel(label: String): String {
        if (!label.startsWith(KeyboardLayout.ESCAPED_PREFIX)) return label
        val raw = label.removePrefix(KeyboardLayout.ESCAPED_PREFIX)
        if (!raw.startsWith("ICON: ")) return "?"
        return when (raw.removePrefix("ICON: ")) {
            "ARROW_UP" -> "\u2191"
            "ARROW_LEFT" -> "\u2190"
            "ARROW_DOWN" -> "\u2193"
            "ARROW_RIGHT" -> "\u2192"
            else -> "?"
        }
    }

    private fun pressKey(def: KeyDef) {
        var cmd = def.cmd

        if (isShiftOn || isCapsLockOn) {
            if (def.shiftCmd != null) cmd = def.shiftCmd
        }
        if (isCtrlOn) {
            if (def.ctrlCmd != null) cmd = def.ctrlCmd
        }
        if (isAltOn) {
            if (def.altCmd != null) cmd = def.altCmd
        }
        if (isShiftOn && isAltOn) {
            if (def.altShiftCmd != null) cmd = def.altShiftCmd
        }
        if (isFnOn) {
            if (def.fnCmd != null) cmd = def.fnCmd
        }

        if (cmd.length == 1) {
            if (isNextCircum) {
                cmd = addCircum(cmd)
                isNextCircum = false
            }
            if (isNextTrema) {
                cmd = addTrema(cmd)
                isNextTrema = false
            }
            if (isNextAcute) {
                cmd = addAcute(cmd)
                isNextAcute = false
            }
            if (isNextGrave) {
                cmd = addGrave(cmd)
                isNextGrave = false
            }
            if (isNextCaron) {
                cmd = addCaron(cmd)
                isNextCaron = false
            }
        }

        if (cmd.startsWith(KeyboardLayout.ESCAPED_PREFIX)) {
            handleEscaped(cmd.removePrefix(KeyboardLayout.ESCAPED_PREFIX))
            refreshLabels()
            return
        }

        cmd = normalizeCmd(cmd)
        cmd = KeyboardLayout.substituteCtrlSeq(cmd)

        if (cmd.isEmpty()) return
        emitter(if (cmd == "\n") "\r" else cmd)
    }

    private fun handleEscaped(suffix: String) {
        when {
            suffix == "CAPSLCK: ON" -> isCapsLockOn = true
            suffix == "CAPSLCK: OFF" -> isCapsLockOn = false
            suffix == "FN: ON" -> isFnOn = true
            suffix == "FN: OFF" -> isFnOn = false
            suffix == "CIRCUM" -> isNextCircum = true
            suffix == "TREMA" -> isNextTrema = true
            suffix == "ACUTE" -> isNextAcute = true
            suffix == "GRAVE" -> isNextGrave = true
            suffix == "CARON" -> isNextCaron = true
            suffix == "SHIFT: LEFT" || suffix == "SHIFT: RIGHT" -> isShiftOn = true
            suffix == "CTRL: LEFT" || suffix == "CTRL: RIGHT" -> isCtrlOn = true
            suffix == "ALT: LEFT" || suffix == "ALT: RIGHT" -> isAltOn = true
            suffix == "ICON: ARROW_UP" -> emitter("$escapeChar[A")
            suffix == "ICON: ARROW_LEFT" -> emitter("$escapeChar[D")
            suffix == "ICON: ARROW_DOWN" -> emitter("$escapeChar[B")
            suffix == "ICON: ARROW_RIGHT" -> emitter("$escapeChar[C")
            else -> {}
        }
    }

    private fun normalizeCmd(cmdRaw: String): String =
        cmdRaw
            .replace(" plus ", "+")
            .replace("space", " ")
            .replace("tab", "\t")
            .replace("backspace", "\b")
            .replace("delete", "\b")
            .replace("esc", escapeChar.toString())
            .replace("return", "\r")
            .replace("enter", "\r")

    private fun addCircum(ch: String): String {
        if (ch.length != 1) return ch
        return when (ch[0]) {
            '0' -> "⁰"
            '1' -> "¹"
            '2' -> "²"
            '3' -> "³"
            '4' -> "⁴"
            '5' -> "⁵"
            '6' -> "⁶"
            '7' -> "⁷"
            '8' -> "⁸"
            '9' -> "⁹"
            'a' -> "â"
            'A' -> "Â"
            'z' -> "ẑ"
            'Z' -> "Ẑ"
            'e' -> "ê"
            'E' -> "Ê"
            'y' -> "ŷ"
            'Y' -> "Ŷ"
            'u' -> "û"
            'U' -> "Û"
            'i' -> "î"
            'I' -> "Î"
            'o' -> "ô"
            'O' -> "Ô"
            's' -> "ŝ"
            'S' -> "Ŝ"
            'g' -> "ĝ"
            'G' -> "Ĝ"
            'h' -> "ĥ"
            'H' -> "Ĥ"
            'j' -> "ĵ"
            'J' -> "Ĵ"
            'w' -> "ŵ"
            'W' -> "Ŵ"
            'c' -> "ĉ"
            'C' -> "Ĉ"
            else -> ch
        }
    }

    private fun addTrema(ch: String): String {
        if (ch.length != 1) return ch
        return when (ch[0]) {
            'a' -> "ä"
            'A' -> "Ä"
            'e' -> "ë"
            'E' -> "Ë"
            'i' -> "ï"
            'I' -> "Ï"
            'o' -> "ö"
            'O' -> "Ö"
            'u' -> "ü"
            'U' -> "Ü"
            'y' -> "ÿ"
            'Y' -> "Ÿ"
            't' -> "ẗ"
            'h' -> "ḧ"
            'H' -> "Ḧ"
            'w' -> "ẅ"
            'W' -> "Ẅ"
            'x' -> "ẍ"
            'X' -> "Ẍ"
            else -> ch
        }
    }

    private fun addAcute(ch: String): String {
        if (ch.length != 1) return ch
        return when (ch[0]) {
            'a' -> "á"
            'A' -> "Á"
            'c' -> "ć"
            'C' -> "Ć"
            'e' -> "é"
            'E' -> "E"
            'g' -> "ǵ"
            'G' -> "Ǵ"
            'i' -> "í"
            'I' -> "Í"
            'k' -> "ḱ"
            'K' -> "Ḱ"
            'l' -> "ĺ"
            'L' -> "Ĺ"
            'm' -> "ḿ"
            'M' -> "Ḿ"
            'n' -> "ń"
            'N' -> "Ń"
            'o' -> "ó"
            'O' -> "Ó"
            'p' -> "ṕ"
            'P' -> "Ṕ"
            'r' -> "ŕ"
            'R' -> "Ŕ"
            's' -> "ś"
            'S' -> "Ś"
            'u' -> "ú"
            'U' -> "Ú"
            'w' -> "ẃ"
            'W' -> "Ẃ"
            'y' -> "ý"
            'Y' -> "Ý"
            'z' -> "ź"
            'Z' -> "Ź"
            'ê' -> "ế"
            'Ê' -> "Ế"
            'ç' -> "ḉ"
            'Ç' -> "Ḉ"
            'j' -> "ȷ\u0301"
            'J' -> "J\u0301"
            'v' -> "v\u0301"
            'V' -> "V\u0301"
            else -> ch
        }
    }

    private fun addGrave(ch: String): String {
        if (ch.length != 1) return ch
        return when (ch[0]) {
            'a' -> "à"
            'A' -> "À"
            'e' -> "è"
            'E' -> "È"
            'i' -> "ì"
            'I' -> "Ì"
            'n' -> "ǹ"
            'N' -> "Ǹ"
            'o' -> "ò"
            'O' -> "Ò"
            'u' -> "ù"
            'U' -> "Ù"
            'w' -> "ẁ"
            'W' -> "Ẁ"
            'y' -> "ỳ"
            'Y' -> "Ỳ"
            'm' -> "m\u0300"
            'M' -> "M\u0300"
            'v' -> "v\u0300"
            'V' -> "V\u0300"
            'ê' -> "ề"
            'Ê' -> "Ề"
            else -> ch
        }
    }

    private fun addCaron(ch: String): String {
        if (ch.length != 1) return ch
        return when (ch[0]) {
            '0' -> "₀"
            '1' -> "₁"
            '2' -> "₂"
            '3' -> "₃"
            '4' -> "₄"
            '5' -> "₅"
            '6' -> "₆"
            '7' -> "₇"
            '8' -> "₈"
            '9' -> "₉"
            'a' -> "ǎ"
            'A' -> "Ǎ"
            'c' -> "č"
            'C' -> "Č"
            'd' -> "ď"
            'D' -> "Ď"
            'e' -> "ě"
            'E' -> "Ě"
            'g' -> "ǧ"
            'G' -> "Ǧ"
            'h' -> "ȟ"
            'H' -> "Ȟ"
            'i' -> "ǐ"
            'I' -> "Ǐ"
            'j' -> "ǰ"
            'k' -> "ǩ"
            'K' -> "Ǩ"
            'l' -> "ľ"
            'L' -> "Ľ"
            'n' -> "ň"
            'N' -> "Ň"
            'o' -> "ǒ"
            'O' -> "Ǒ"
            'r' -> "ř"
            'R' -> "Ř"
            's' -> "š"
            'S' -> "Š"
            't' -> "ť"
            'T' -> "Ť"
            'u' -> "ǔ"
            'U' -> "Ǔ"
            'z' -> "ž"
            'Z' -> "Ž"
            else -> ch
        }
    }
}
