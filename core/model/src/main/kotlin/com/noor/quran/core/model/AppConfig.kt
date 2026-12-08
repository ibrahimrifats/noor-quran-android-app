package com.noor.quran.core.model

/**
 * The server's settings for this app (quran/app-config.json in the web repo,
 * docs/api/mobile-contract.md §1). Lets the server move audio sources, ask
 * for an update or switch a feature off without an app release.
 */
public data class AppConfig(
    val contractVersion: Int,
    /** Static data hosts, tried in order. Already resolved: no "{supabaseStorage}" token left. */
    val dataBaseUrls: List<String>,
    val apiBaseUrl: String,
    val audio: AudioConfig,
    /** Below this version the app asks for an update (reading keeps working). */
    val minAppVersion: String,
    private val features: Map<String, Boolean>,
) {
    /** A feature the server doesn't mention is on, so an older config never hides a newer feature. */
    public fun isEnabled(feature: Feature): Boolean = features[feature.key] ?: true
}

public data class AudioConfig(
    val reciter: String,
    /** Per-ayah MP3 folders in failover order: EveryAyah first, then our backup copy. */
    val sources: List<String>,
    val startTimeoutMs: Long,
)

/** Remote switches; [key] is the name in app-config.json "features". */
public enum class Feature(public val key: String) {
    TAFSEER("tafseer"),
    WORD_BY_WORD("wordByWord"),
    OFFLINE_DOWNLOADS("offlineDownloads"),
    RECITATION_PRACTICE("recitationPractice"),
    SIGN_IN("signIn"),
    RAMADAN_PLANNER("ramadanPlanner"),
    FEEDBACK("feedback"),
    VERSE_CARDS("verseCards"),
}
