package com.noor.quran

import android.app.Application
import android.util.Log
import com.noor.quran.core.common.LogLevel
import com.noor.quran.core.common.LogSink
import com.noor.quran.core.common.NoorLog

class NoorApplication : Application() {
    /** Created once per process; screens get their ports from here. */
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        NoorLog.sink = if (BuildConfig.DEBUG) LogcatSink(LogLevel.DEBUG) else LogcatSink(LogLevel.WARN)
        container = AppContainer(this)
    }
}

/** Filter logcat with "Noor/" to follow one request across every module. */
private class LogcatSink(private val minimum: LogLevel) : LogSink {
    override fun write(level: LogLevel, tag: String, message: String, error: Throwable?) {
        if (level < minimum) return
        when (level) {
            LogLevel.DEBUG -> Log.d(tag, message, error)
            LogLevel.INFO -> Log.i(tag, message, error)
            LogLevel.WARN -> Log.w(tag, message, error)
            LogLevel.ERROR -> Log.e(tag, message, error)
        }
    }
}
