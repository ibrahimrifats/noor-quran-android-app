package com.noor.quran.feature.reader

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * What the bar shows while the AI model downloads. A port of the web's
 * `lib/pronunciation/setup-progress.ts` (and iOS `SetupProgress`):
 *
 *     intro    → 0–20 % fills in 3 s, so the tap feels answered at once
 *     download → the real download fills the other 80 %
 *     creep    → between two real updates the bar inches on, 5 points at most
 *
 * 100 % only when the real download is complete; the tracker never moves back.
 */
internal object SetupProgress {
    const val INTRO_SHARE = 20.0
    const val INTRO_DURATION_S = 3.0
    const val CREEP_PER_SECOND = 0.6
    const val CREEP_MAX = 5.0
    const val CEILING = 99.0

    /** [elapsedS] since the download started, [idleS] since the real value last changed. */
    fun displayedPercent(realPercent: Double, elapsedS: Double, idleS: Double): Int {
        val real = min(100.0, max(0.0, realPercent))
        if (real >= 100.0) return 100
        val intro = INTRO_SHARE * min(1.0, max(0.0, elapsedS) / INTRO_DURATION_S)
        val download = real * ((100.0 - INTRO_SHARE) / 100.0)
        // The creep starts once the intro is done, so the two never add up to a jump.
        val creep = if (intro < INTRO_SHARE) 0.0 else min(CREEP_MAX, max(0.0, idleS) * CREEP_PER_SECOND)
        return min(CEILING, intro + download + creep).roundToInt()
    }
}

/**
 * Remembers when the download started, when the real value last moved and the
 * highest value shown. A plain class: the bar reads it on each tick, and its
 * changes must not cause extra recompositions.
 */
internal class SetupProgressTracker {
    private var startedAtMs: Long? = null
    private var lastReal = -1.0
    private var lastChangeAtMs = Long.MIN_VALUE
    private var highest = 0

    /** The percent to show at [nowMs] for the real fraction [real] (0..1). */
    fun percent(real: Double, nowMs: Long): Int {
        val started = startedAtMs ?: nowMs
        startedAtMs = started
        val realPercent = real * 100.0
        if (realPercent != lastReal) {
            lastReal = realPercent
            lastChangeAtMs = nowMs
        }
        val shown = SetupProgress.displayedPercent(
            realPercent = realPercent,
            elapsedS = (nowMs - started) / 1000.0,
            idleS = (nowMs - lastChangeAtMs) / 1000.0,
        )
        highest = max(highest, shown)
        return highest
    }
}
