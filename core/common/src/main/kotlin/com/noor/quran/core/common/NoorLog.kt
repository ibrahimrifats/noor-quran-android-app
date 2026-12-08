package com.noor.quran.core.common

public enum class LogLevel { DEBUG, INFO, WARN, ERROR }

/** Where log lines go. The app installs one at launch; tests keep the silent default. */
public fun interface LogSink {
    public fun write(level: LogLevel, tag: String, message: String, error: Throwable?)
}

/**
 * The one logging entry point for every module, so a bug can be followed
 * across modules with one logcat filter ("Noor/") and nothing logs by
 * accident in release builds.
 *
 * Never log personal data (INVARIANTS: privacy): no emails, tokens, user ids
 * or recitation audio, only what happened and where.
 */
public object NoorLog {
    @Volatile
    public var sink: LogSink = LogSink { _, _, _, _ -> }

    public fun d(tag: String, message: String): Unit = sink.write(LogLevel.DEBUG, tag, message, null)

    public fun i(tag: String, message: String): Unit = sink.write(LogLevel.INFO, tag, message, null)

    public fun w(tag: String, message: String, error: Throwable? = null): Unit =
        sink.write(LogLevel.WARN, tag, message, error)

    public fun e(tag: String, message: String, error: Throwable? = null): Unit =
        sink.write(LogLevel.ERROR, tag, message, error)
}
