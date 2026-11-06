package com.cipher.mobile

import android.os.Handler
import android.os.Looper
import java.util.ArrayList
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

object MockStats {

    interface Listener {
        fun onCpu(data: CpuData)
        fun onMem(data: MemData)
        fun onNet(data: NetData)
        fun onTop(data: List<TopRow>)
    }

    class CpuData(
        val left: Float,
        val right: Float,
        val leftAvg: Int,
        val rightAvg: Int,
        val name: String,
        val tasks: Int
    )

    class MemData(
        val info: String,
        val grid: FloatArray,
        val swapPct: Int,
        val swapText: String
    )

    class NetData(
        val up: Float,
        val down: Float,
        val totals: String
    )

    class TopRow(
        val pid: Int,
        val name: String,
        val cpu: Float,
        val mem: Float
    )

    private val listeners = ArrayList<Listener>()
    private val random = Random(1337)
    private val handler = Handler(Looper.getMainLooper())

    private var coreLoad = FloatArray(8) { 5f + random.nextFloat() * 20f }
    private var temp = 42f
    private var tasks = 210
    private var memUsedMib = 4231f
    private var swapGib = 0.35f
    private var netUp = 0.8f
    private var netDown = 6f
    private var txBytes = 0L
    private var rxBytes = 0L
    private var procCpu = FloatArray(12) { 0.5f + random.nextFloat() * 24f }
    private var procMem = FloatArray(12) { 0.1f + random.nextFloat() * 28f }
    private var tick = 0
    private var running = false

    private val gridOrder = IntArray(GRID) { it }.also { shuffle(it, random) }
    private val procNames = arrayOf(
        "bash", "sshd", "Xvfb", "chrome-server", "dockerd", "vim",
        "curl", "systemd", "node", "ffmpeg", "python3", "zsh"
    )
    private val procPids = IntArray(12) { i -> 217 + i * 91 + random.nextInt(180) }

    private val tickRunnable = object : Runnable {
        override fun run() {
            step()
            handler.postDelayed(this, 500)
        }
    }

    fun add(listener: Listener) {
        if (!listeners.contains(listener)) listeners.add(listener)
        start()
    }

    fun remove(listener: Listener) {
        listeners.remove(listener)
        if (listeners.isEmpty()) stop()
    }

    fun start() {
        if (running || Looper.myLooper() != Looper.getMainLooper()) return
        running = true
        handler.postDelayed(tickRunnable, 500)
    }

    fun stop() {
        running = false
        handler.removeCallbacks(tickRunnable)
    }

    private fun step() {
        tick++
        pushCpu()
        if (tick % 2 == 0) pushNet()
        if (tick % 3 == 0) pushMem()
        if (tick % 4 == 0) pushTop()
    }

    private fun pushCpu() {
        for (i in 0 until 8) {
            coreLoad[i] = clamp(coreLoad[i] + (random.nextFloat() - 0.5f) * 18f, 0f, 100f)
        }
        var lsum = 0f
        var rsum = 0f
        for (i in 0 until 4) {
            lsum += coreLoad[i]
            rsum += coreLoad[i + 4]
        }
        tasks = clamp((tasks + random.nextInt(9) - 4).toFloat(), 150f, 320f).roundToInt()
        val data = CpuData(
            lsum / 4f,
            rsum / 4f,
            (lsum / 4f).roundToInt(),
            (rsum / 4f).roundToInt(),
            "virtual-android-arm64",
            tasks
        )
        for (l in listeners.toList()) l.onCpu(data)
    }

    private fun pushMem() {
        memUsedMib = clamp(memUsedMib + (random.nextFloat() - 0.5f) * 600f, 2048f, 7900f)
        temp = clamp(temp + (random.nextFloat() - 0.5f) * 3f, 32f, 72f)
        val activeCount = (GRID * memUsedMib / TOTAL_MIB).roundToInt()
        val availCount = ((TOTAL_MIB - memUsedMib) / 2f / TOTAL_MIB * GRID).roundToInt()
        val grid = FloatArray(GRID)
        for (i in 0 until activeCount) grid[gridOrder[i]] = 2f
        for (i in activeCount until min(activeCount + availCount, GRID)) grid[gridOrder[i]] = 1f
        swapGib = clamp(swapGib + (random.nextFloat() - 0.5f) * 0.3f, 0f, 2f)
        val data = MemData(
            "USING %.1f OUT OF 8.0 GiB".format(memUsedMib / 1024f),
            grid,
            min((100 * swapGib / 2f).roundToInt(), 100),
            "%.1f GiB".format(swapGib)
        )
        for (l in listeners.toList()) l.onMem(data)
    }

    private fun pushNet() {
        netUp += (random.nextFloat() - 0.5f) * 0.8f
        netDown += (random.nextFloat() - 0.5f) * 3.6f
        if (random.nextFloat() < 0.07f) netUp *= 2.5f
        if (random.nextFloat() < 0.07f) netDown *= 2.5f
        netUp = clamp(netUp, 0f, 40f)
        netDown = clamp(netDown, 0f, 90f)
        txBytes += (netUp * 125000L).toLong()
        rxBytes += (netDown * 125000L).toLong()
        val data = NetData(
            ("%.2f".format(netUp)).toFloat(),
            ("%.2f".format(netDown)).toFloat(),
            "${prettyBytes(txBytes)} OUT, ${prettyBytes(rxBytes)} IN"
        )
        for (l in listeners.toList()) l.onNet(data)
    }

    private fun pushTop() {
        val rows = ArrayList<TopRow>(12)
        for (i in 0 until 12) {
            procCpu[i] = clamp(procCpu[i] + (random.nextFloat() - 0.5f) * 6f, 0f, 60f)
            procMem[i] = clamp(procMem[i] + (random.nextFloat() - 0.5f) * 1.6f, 0f, 45f)
            rows.add(
                TopRow(
                    procPids[i],
                    procNames[i],
                    (procCpu[i] * 10).roundToInt() / 10f,
                    (procMem[i] * 10).roundToInt() / 10f
                )
            )
        }
        val top = rows.sortedByDescending { it.cpu * 100f + it.mem }.take(5)
        for (l in listeners.toList()) l.onTop(top)
    }

    private fun prettyBytes(bytes: Long): String {
        val b = max(bytes, 0L)
        return when {
            b < 1000L -> "$b B"
            b < 1000000L -> "%.1f KB".format(b / 1000f)
            b < 1000000000L -> "%.1f MB".format(b / 1000000f)
            else -> "%.1f GB".format(b / 1000000000f)
        }
    }

    private fun shuffle(arr: IntArray, rnd: Random) {
        for (i in arr.size - 1 downTo 1) {
            val j = rnd.nextInt(i + 1)
            val t = arr[i]
            arr[i] = arr[j]
            arr[j] = t
        }
    }

    private fun clamp(v: Float, lo: Float, hi: Float) = min(hi, max(lo, v))

    private const val GRID = 440
    private const val TOTAL_MIB = 8192f
}
