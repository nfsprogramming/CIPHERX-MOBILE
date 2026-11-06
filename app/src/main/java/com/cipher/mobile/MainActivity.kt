package com.cipher.mobile

import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.termux.terminal.TerminalSession
import com.termux.view.TerminalView

class MainActivity :
    AppCompatActivity(),
    CipherTerminalClient.Callbacks,
    SystemStats.Listener,
    MockStats.Listener {

    private lateinit var terminalView: TerminalView
    private lateinit var statsText: TextView
    private lateinit var client: CipherTerminalClient
    private lateinit var session: TerminalSession
    private lateinit var stats: SystemStats
    private lateinit var cpuPanel: CpuPanelView
    private lateinit var memPanel: MemPanelView
    private lateinit var netPanel: NetPanelView
    private lateinit var topPanel: TopPanelView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        terminalView = findViewById(R.id.terminal_view)
        val defaultFontSize = (12 * resources.displayMetrics.scaledDensity).toInt().coerceAtLeast(16)
        terminalView.setTextSize(defaultFontSize)
        statsText = findViewById(R.id.stats_text)

        val hudContainer = findViewById<LinearLayout>(R.id.hud_container)
        cpuPanel = CpuPanelView(this)
        memPanel = MemPanelView(this)
        netPanel = NetPanelView(this)
        topPanel = TopPanelView(this)
        for (panel in arrayOf(cpuPanel, memPanel, netPanel, topPanel)) {
            hudContainer.addView(
                panel,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            )
        }

        client = CipherTerminalClient(this)
        val keyboardArea = findViewById<LinearLayout>(R.id.keyboard_area)
        val keyboardPanel = KeyboardPanelView(this) { cmd ->
            // Final strings only; KeyboardPanelView resolves shortcuts and modifier state.
            val bytes = if (cmd == "\n") "\r" else cmd
            val data = bytes.toByteArray(Charsets.UTF_8)
            session.write(data, 0, data.size)
        }
        keyboardArea.addView(
            keyboardPanel,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        val home = filesDir.absolutePath
        filesDir.mkdirs()
        session = TerminalSession(
            "/system/bin/sh",
            home,
            arrayOf("/system/bin/sh"),
            arrayOf(
                "TERM=xterm-256color",
                "HOME=$home",
                "PWD=$home",
                "PATH=/system/bin:/system/xbin:/vendor/bin",
                "SHELL=/system/bin/sh"
            ),
            null,
            client
        )

        terminalView.setTerminalViewClient(client)
        terminalView.setTerminalCursorBlinkerRate(500)
        terminalView.setTextSize((14 * resources.displayMetrics.density).toInt().coerceAtLeast(1))
        terminalView.attachSession(session)
        terminalView.requestFocus()

        stats = SystemStats(this)
        stats.start()
    }

    override fun onStart() {
        super.onStart()
        MockStats.add(this)
    }

    override fun onStop() {
        MockStats.remove(this)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        terminalView.setTerminalCursorBlinkerState(true, false)
    }

    override fun onPause() {
        terminalView.setTerminalCursorBlinkerState(false, false)
        super.onPause()
    }

    override fun onDestroy() {
        stats.stop()
        session.finishIfRunning()
        super.onDestroy()
    }

    override fun onScreenUpdated() {
        terminalView.post { terminalView.onScreenUpdated() }
    }

    override fun onSessionTitleChanged(title: String) {
        // Stats bar displays system stats only; terminal title is not shown.
    }

    override fun onSessionFinished(exitCode: Int) {
        // Session machinery handles process exit internally.
    }

    override fun onCursorStateChange(visible: Boolean) {
        // Cursor visibility is handled internally by TerminalView.
    }

    override fun onCtrlToggleRequested() {
        // Intentionally a no-op: KeyboardPanelView is self-contained and handles all
        // Shift/Ctrl/Alt/Fn/CapsLock state internally (Design decision in PHASE-2-REPORT.md).
    }

    override fun onStats(text: String) {
        runOnUiThread { statsText.text = text }
    }

    override fun onCpu(data: MockStats.CpuData) {
        cpuPanel.update(data)
    }

    override fun onMem(data: MockStats.MemData) {
        memPanel.update(data)
    }

    override fun onNet(data: MockStats.NetData) {
        netPanel.update(data)
    }

    override fun onTop(top: List<MockStats.TopRow>) {
        topPanel.update(top)
    }
}
