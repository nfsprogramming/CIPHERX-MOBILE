# CIPHER Mobile — release R8 rules.
# Keep the vendored Termux terminal stack; it is accessed from Kotlin and
# inflated/serialized by the framework (TerminalView is in XML layouts).
-keep class com.termux.terminal.** { *; }
-keep class com.termux.view.** { *; }
