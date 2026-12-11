package com.noor.quran.core.recitation

/** The groups the checks sheet shows (iOS `CheckCategory`). */
public enum class CheckCategory { LETTERS, HARAKAT, VOWEL_LENGTH, TAJWEED }

/**
 * What one check found. Built only by the SDK adapter, from the Quran Lab
 * engine (ref/engine.md): never from comparing heard text with the ayah.
 */
public sealed interface CheckKind {
    /** A unit window heard as another (letter, haraka or length change). Ids are engine unit ids. */
    public data class HeardAs(val expected: List<Int>, val heard: List<Int>) : CheckKind

    /** Lengthening held [count] where the ayah allows [allowed]. */
    public data class Madd(val count: Int, val allowed: List<Int>) : CheckKind

    public data class QalqalahNotHeard(val letter: Int) : CheckKind

    public data class ShaddaNotHeard(val letter: Int) : CheckKind
}

/** The documented source of a tajweed rule, shown with the check. */
public data class RuleCitation(
    val nameAr: String,
    val nameEn: String,
    val work: String? = null,
    val workAr: String? = null,
    val author: String? = null,
    val edition: String? = null,
    val volume: String? = null,
    val page: String? = null,
    val bayt: String? = null,
    val excerpt: String? = null,
    val url: String? = null,
    /** Calibration status from the engine ("validated", "unverified", "experimental"). */
    val status: String,
)

/** One finding of a take, anchored to a word of the ayah (iOS `RecitationCheck`). */
public data class RecitationCheck(
    val id: String,
    val checkId: String,
    val category: CheckCategory,
    val kind: CheckKind,
    val wordIndex: Int,
    val isValidated: Boolean,
    val ruleNameAr: String? = null,
    val ruleNameEn: String? = null,
    val citation: RuleCitation? = null,
)

/**
 * The on-device AI model as a download the reader manages from Profile
 * (iOS `RecitationModelStorage`). Separate from [PronunciationEngine] so a
 * settings screen can manage the download without starting a take.
 */
public interface RecitationModelStorage {
    /** Bytes of the model on this device; 0 when not downloaded. Reads the disk: call off the main thread. */
    public suspend fun installedBytes(): Long

    /** Downloads and verifies the model (resumable). [onProgress] gets 0..1. */
    public suspend fun download(onProgress: (Double) -> Unit)

    /** Removes the model. It downloads again only by [download] or the next practice that needs it. */
    public suspend fun remove()
}
