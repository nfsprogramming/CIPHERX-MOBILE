package com.cipher.mobile

import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import com.termux.terminal.TerminalEmulator
import com.termux.terminal.TerminalSession
import com.termux.terminal.TerminalSessionClient
import com.termux.view.TerminalViewClient

private const val TAG = "CipherTerminal"

class CipherTerminalClient(
    private val callbacks: Callbacks
) : TerminalSessionClient, TerminalViewClient {

    interface Callbacks {
        fun onScreenUpdated()
        fun onSessionTitleChanged(title: String)
        fun onSessionFinished(exitCode: Int)
        fun onCursorStateChange(visible: Boolean)
        fun onCtrlToggleRequested()
    }

    @Volatile
    var pendingCtrl: Boolean = false
        private set

    fun consumeCtrl(): Boolean {
        val was = pendingCtrl
        pendingCtrl = false
        return was
    }

    fun tapCtrl() {
        pendingCtrl = !pendingCtrl
        callbacks.onCtrlToggleRequested()
    }

    override fun onTextChanged(changedSession: TerminalSession) {
        callbacks.onScreenUpdated()
    }

    override fun onTitleChanged(changedSession: TerminalSession) {
        callbacks.onSessionTitleChanged(changedSession.title)
    }

    override fun onSessionFinished(finishedSession: TerminalSession) {
        callbacks.onSessionFinished(finishedSession.exitStatus)
    }

    override fun onCopyTextToClipboard(session: TerminalSession, text: String) {
        callbacks.onScreenUpdated()
    }

    override fun onPasteTextFromClipboard(session: TerminalSession?) {
        callbacks.onScreenUpdated()
    }

    override fun onBell(session: TerminalSession) {
        Log.d(TAG, "Bell from session")
    }

    override fun onColorsChanged(session: TerminalSession) {
        callbacks.onScreenUpdated()
    }

    override fun onTerminalCursorStateChange(state: Boolean) {
        callbacks.onCursorStateChange(state)
    }

    override fun setTerminalShellPid(session: TerminalSession, pid: Int) {
        Log.d(TAG, "Shell pid: $pid")
    }

    override fun getTerminalCursorStyle(): Int = TerminalEmulator.DEFAULT_TERMINAL_CURSOR_STYLE

    override fun logError(tag: String, message: String) {
        Log.e(TAG, "$tag: $message")
    }

    override fun logWarn(tag: String, message: String) {
        Log.w(TAG, "$tag: $message")
    }

    override fun logInfo(tag: String, message: String) {
        Log.i(TAG, "$tag: $message")
    }

    override fun logDebug(tag: String, message: String) {
        Log.d(TAG, "$tag: $message")
    }

    override fun logVerbose(tag: String, message: String) {
        Log.v(TAG, "$tag: $message")
    }

    override fun logStackTraceWithMessage(tag: String, message: String, e: Exception) {
        Log.e(TAG, "$tag: $message", e)
    }

    override fun logStackTrace(tag: String, e: Exception) {
        Log.e(TAG, tag, e)
    }

    override fun onScale(scale: Float): Float = 1.0f

    override fun onSingleTapUp(e: MotionEvent) {
        callbacks.onScreenUpdated()
    }

    override fun shouldBackButtonBeMappedToEscape(): Boolean = false

    override fun shouldEnforceCharBasedInput(): Boolean = true

    override fun shouldUseCtrlSpaceWorkaround(): Boolean = false

    override fun isTerminalViewSelected(): Boolean = true

    override fun copyModeChanged(copyMode: Boolean) {
        Log.d(TAG, "Copy mode: $copyMode")
    }

    override fun onKeyDown(keyCode: Int, e: KeyEvent, session: TerminalSession): Boolean = false

    override fun onKeyUp(keyCode: Int, e: KeyEvent): Boolean = false

    override fun onLongPress(event: MotionEvent): Boolean = false

    override fun readControlKey(): Boolean = consumeCtrl()

    override fun readAltKey(): Boolean = false

    override fun readShiftKey(): Boolean = false

    override fun readFnKey(): Boolean = false

    override fun onCodePoint(codePoint: Int, ctrlDown: Boolean, session: TerminalSession): Boolean {
        if (ctrlDown) {
            pendingCtrl = false
        }
        if (pendingCtrl) {
            pendingCtrl = false
            val controlChar: Int = when (codePoint) {
                in ('a'.code)..('z'.code) -> codePoint - ('a'.code) + 1
                in ('@'.code)..('_'.code) -> codePoint and 0x1f
                ' '.code -> 0
                else -> codePoint
            }
            session.writeCodePoint(false, controlChar)
            return true
        }
        return false
    }

    override fun onEmulatorSet() {
        callbacks.onScreenUpdated()
    }
}
