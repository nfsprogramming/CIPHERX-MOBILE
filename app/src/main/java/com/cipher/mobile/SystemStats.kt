package com.cipher.mobile

import java.io.File

class SystemStats(private val listener: Listener) {

    interface Listener {
        fun onStats(text: String)
    }

    private object Cpu {
        var idle = 0L
        var total = 0L
    }

    private var thread: Thread? = null

    @Volatile
    private var running = false

    fun start() {
        if (running) return
        running = true
        thread = object : Thread("cipher-stats") {
            override fun run() {
                while (running) {
                    val line = formatStats()
                    if (line != null) listener.onStats(line)
                    try {
                        Thread.sleep(1000)
                    } catch (e: InterruptedException) {
                        return
                    }
                }
            }
        }
        thread?.start()
    }

    fun stop() {
        running = false
        thread?.interrupt()
        thread = null
    }

    private fun formatStats(): String? {
        val cpu = readCpuPercent() ?: "--"
        val (usedKb, totalKb) = readMemory() ?: return null
        val usedMb = usedKb / 1024.0
        val totalMb = totalKb / 1024.0
        return String.format("CPU %s%%  RAM %.0f/%.0f MB", cpu, usedMb, totalMb)
    }

    private fun readCpuPercent(): String? {
        val line = try {
            File("/proc/stat").useLines { lines -> lines.firstOrNull() } ?: return null
        } catch (e: Exception) {
            return null
        }
        if (!line.startsWith("cpu ")) return null
        val fields = line.trim().split(Regex(" +")).drop(1).mapNotNull { it.toLongOrNull() }
        if (fields.size < 5) return null
        val idleCurrent = fields[3] + (fields.getOrNull(4) ?: 0L)
        val totalCurrent = fields.sum()
        val idlePrev = Cpu.idle
        val totalPrev = Cpu.total
        Cpu.idle = idleCurrent
        Cpu.total = totalCurrent
        if (totalPrev == 0L) return "--"
        val totalDelta = totalCurrent - totalPrev
        val idleDelta = idleCurrent - idlePrev
        if (totalDelta <= 0) return "--"
        val busy = 1000L * (totalDelta - idleDelta) / totalDelta
        return busy.coerceIn(0, 1000).toString().let {
            val whole = it.dropLast(1)
            val frac = it.takeLast(1)
            if (frac == "0") whole else "$whole.${frac}"
        }
    }

    private fun readMemory(): Pair<Long, Long>? {
        val memTotal: Long
        val memAvailable: Long
        try {
            var total = 0L
            var available = 0L
            File("/proc/meminfo").useLines { lines ->
                for (l in lines) {
                    when {
                        l.startsWith("MemTotal:") -> total = parseKb(l) ?: 0L
                        l.startsWith("MemAvailable:") -> available = parseKb(l) ?: 0L
                        total > 0 && available > 0 -> break
                    }
                }
            }
            if (total <= 0) return null
            memTotal = total
            memAvailable = if (available > 0) available else total
        } catch (e: Exception) {
            return null
        }
        val used = (memTotal - memAvailable).coerceAtLeast(0L)
        return Pair(used, memTotal)
    }

    private fun parseKb(line: String): Long? {
        val fields = line.split(Regex(" +"))
        return fields.getOrNull(1)?.toLongOrNull()
    }
}
