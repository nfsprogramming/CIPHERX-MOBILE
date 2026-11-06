package com.cipher.mobile

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val HUD_GREEN = 0xFF00FFA3.toInt()
private val HUD_PANEL_BG = 0x60001410
private val HUD_GRID_LINE = 0x3300FFA3.toInt()
private val HUD_STROKE = 0xA800FFA3.toInt()
private val HUD_MEM_ACTIVE = 0xFF00FFA3.toInt()
private val HUD_MEM_AVAIL = 0x5500FFA3.toInt()
private val HUD_MEM_FREE = 0x2400FFA3.toInt()

private const val CHART_CAPACITY = 60
private const val MEM_GRID_COLS = 55

private fun Context.dp(value: Int): Int {
    return TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).roundToInt()
}

private fun Context.hudLabel(
    text: String,
    bold: Boolean = false,
    italic: Boolean = false,
    sizeSp: Int = 10
): TextView {
    val tv = TextView(this)
    tv.text = text
    tv.setTextColor(HUD_GREEN)
    tv.textSize = sizeSp.toFloat()
    tv.typeface = Typeface.create(
        Typeface.MONOSPACE,
        when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
    )
    return tv
}

class TrendChart(context: Context) : View(context) {

    private val history = ArrayList<Float>(CHART_CAPACITY)
    private var scale = 100f

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = HUD_GRID_LINE
        strokeWidth = 1f
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = HUD_STROKE
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
    }
    private val path = Path()

    fun setScale(maxValue: Float) {
        if (maxValue > 0f) scale = maxValue
    }

    fun push(value: Float) {
        history.add(value)
        if (history.size > CHART_CAPACITY) history.removeAt(0)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 2f) return
        for (i in 1..3) {
            val gy = h * i / 4f
            canvas.drawLine(0f, gy, w, gy, gridPaint)
        }
        if (history.size < 2) return
        path.reset()
        val step = w / (CHART_CAPACITY - 1)
        var filled = false
        for (i in 0 until history.size) {
            val x = w - (history.size - 1 - i) * step
            val v = min(1f, max(0f, history[i] / scale))
            val y = h - 2f - v * (h - 4f)
            if (!filled) {
                path.moveTo(x, y)
                filled = true
            } else {
                path.lineTo(x, y)
            }
        }
        canvas.drawPath(path, strokePaint)
    }
}

class CpuPanelView(context: Context) : LinearLayout(context) {

    private val nameText: TextView
    private val groupLeft: TextView
    private val groupRight: TextView
    private val chartLeft: TrendChart
    private val chartRight: TrendChart
    private val statusText: TextView

    init {
        orientation = VERTICAL
        setBackgroundColor(HUD_PANEL_BG)
        val pad = context.dp(6)
        setPadding(pad, pad, pad, pad)
        addView(context.hudLabel("CPU USAGE [MOCK]", bold = true))
        nameText = context.hudLabel("virtual-android-arm64", italic = true)
        addView(nameText)

        groupLeft = context.hudLabel("# 1 - 4 Avg. --%")
        groupRight = context.hudLabel("# 5 - 8 Avg. --%")
        chartLeft = TrendChart(context)
        chartRight = TrendChart(context)
        chartLeft.setScale(100f)
        chartRight.setScale(100f)

        val columns = LinearLayout(context)
        columns.orientation = HORIZONTAL
        chartLeft.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            context.dp(36)
        )
        chartRight.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            context.dp(36)
        )
        for (pair in listOf(groupLeft to chartLeft, groupRight to chartRight)) {
            val column = LinearLayout(context)
            column.orientation = VERTICAL
            column.layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            )
            column.addView(pair.first)
            column.addView(pair.second)
            columns.addView(column)
        }
        for (i in 0 until columns.childCount) {
            val column = columns.getChildAt(i) as LinearLayout
            val label = column.getChildAt(0) as TextView
            val params = label.layoutParams as LinearLayout.LayoutParams
            params.topMargin = context.dp(4)
            params.bottomMargin = context.dp(2)
            label.layoutParams = params
        }
        addView(columns)

        statusText = context.hudLabel("CORES 8  SPD --GHz  MAX --GHz  TASKS ---")
        statusText.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = context.dp(4) }
        addView(statusText)
    }

    fun update(data: MockStats.CpuData) {
        nameText.text = data.name
        groupLeft.text = "# 1 - 4 Avg. ${data.leftAvg}%"
        groupRight.text = "# 5 - 8 Avg. ${data.rightAvg}%"
        chartLeft.push(data.left)
        chartRight.push(data.right)
        statusText.text = "CORES 8  SPD --GHz  MAX --GHz  TASKS ${data.tasks}"
    }
}

class MemPanelView(context: Context) : LinearLayout(context) {

    private class MemGridView(context: Context) : View(context) {

        private var grid: FloatArray? = null
        private val paint = Paint()

        fun setGrid(values: FloatArray) {
            grid = values
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            val values = grid ?: return
            if (w <= 1f || h <= 1f) return
            val cellW = w / MEM_GRID_COLS
            val rows = values.size / MEM_GRID_COLS
            val cellH = h / rows
            for (i in values.indices) {
                paint.color = when (values[i]) {
                    2f -> HUD_MEM_ACTIVE
                    1f -> HUD_MEM_AVAIL
                    else -> HUD_MEM_FREE
                }
                val x = (i % MEM_GRID_COLS) * cellW + 1f
                val y = (i / MEM_GRID_COLS) * cellH + 1f
                canvas.drawRect(x, y, x + cellW - 2f, y + cellH - 2f, paint)
            }
        }
    }

    private val infoText: TextView
    private val gridView: MemGridView
    private val swapBar: ProgressBar
    private val swapText: TextView

    init {
        orientation = VERTICAL
        setBackgroundColor(HUD_PANEL_BG)
        val pad = context.dp(6)
        setPadding(pad, pad, pad, pad)
        addView(context.hudLabel("MEMORY [MOCK]", bold = true))
        infoText = context.hudLabel("USING --.- OUT OF 8.0 GiB")
        infoText.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = context.dp(4) }
        addView(infoText)

        gridView = MemGridView(context)
        gridView.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            context.dp(32)
        ).apply { topMargin = context.dp(4) }
        addView(gridView)

        val swapRow = LinearLayout(context)
        swapRow.orientation = HORIZONTAL
        swapRow.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = context.dp(4) }
        swapBar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal)
        swapBar.max = 100
        swapBar.progress = 0
        swapBar.progressTintList = ColorStateList.valueOf(HUD_GREEN)
        swapBar.progressBackgroundTintList = ColorStateList.valueOf(0x4400FFA3.toInt())
        swapBar.layoutParams = LinearLayout.LayoutParams(0, context.dp(10), 1f)
        swapRow.addView(swapBar)
        swapText = context.hudLabel("--.- GiB", italic = true)
        swapText.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = context.dp(6) }
        swapRow.addView(swapText)
        addView(swapRow)
    }

    fun update(data: MockStats.MemData) {
        infoText.text = data.info
        gridView.setGrid(data.grid)
        swapBar.progress = data.swapPct
        swapText.text = data.swapText
    }
}

class NetPanelView(context: Context) : LinearLayout(context) {

    private val subtitleText: TextView
    private val chartUp: TrendChart
    private val chartDown: TrendChart
    private val totalsText: TextView

    init {
        orientation = VERTICAL
        setBackgroundColor(HUD_PANEL_BG)
        val pad = context.dp(6)
        setPadding(pad, pad, pad, pad)
        addView(context.hudLabel("NETWORK TRAFFIC [MOCK]", bold = true))
        subtitleText = context.hudLabel("UP / DOWN, MB/S", italic = true)
        addView(subtitleText)

        val charts = LinearLayout(context)
        charts.orientation = HORIZONTAL
        charts.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = context.dp(4) }
        chartUp = TrendChart(context)
        chartDown = TrendChart(context)
        chartUp.setScale(40f)
        chartDown.setScale(90f)
        for (chart in listOf(chartUp, chartDown)) {
            chart.layoutParams = LinearLayout.LayoutParams(0, context.dp(32), 1f).apply {
                setMargins(context.dp(2), 0, context.dp(2), 0)
            }
            charts.addView(chart)
        }
        addView(charts)

        totalsText = context.hudLabel("TOTAL -- OUT, -- IN", italic = true)
        totalsText.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = context.dp(4) }
        addView(totalsText)
    }

    fun update(data: MockStats.NetData) {
        subtitleText.text = "UP ${data.up} DOWN ${data.down}"
        chartUp.push(data.up)
        chartDown.push(data.down)
        totalsText.text = "TOTAL ${data.totals}"
    }
}

class TopPanelView(context: Context) : LinearLayout(context) {

    private val rows = ArrayList<TextView>(5)

    init {
        orientation = VERTICAL
        setBackgroundColor(HUD_PANEL_BG)
        val pad = context.dp(6)
        setPadding(pad, pad, pad, pad)
        addView(context.hudLabel("TOP PROCESSES [MOCK]", bold = true))
        val subtitle = context.hudLabel("PID | NAME | CPU | MEM", italic = true)
        subtitle.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = context.dp(2) }
        addView(subtitle)
        for (i in 0 until 5) {
            val row = context.hudLabel("--- | --- | --% --%")
            row.layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = context.dp(if (i == 0) 4 else 1) }
            addView(row)
            rows.add(row)
        }
    }

    fun update(data: List<MockStats.TopRow>) {
        for (i in rows.indices) {
            val row = data.getOrNull(i)
            rows[i].text = if (row != null) {
                "${row.pid} | ${row.name} | ${"%.1f".format(row.cpu)}% ${"%.1f".format(row.mem)}%"
            } else {
                "--- | --- | --% --%"
            }
        }
    }
}
