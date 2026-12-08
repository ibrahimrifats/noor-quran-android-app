package com.noor.quran.core.data.contract

import com.noor.quran.core.model.AppConfig
import com.noor.quran.core.model.AudioConfig
import com.noor.quran.core.model.RevelationPlace
import com.noor.quran.core.model.Surah

/** "{supabaseStorage}" in app-config.json: the full copy of every static file. */
internal const val SUPABASE_STORAGE_TOKEN = "{supabaseStorage}"

/**
 * [supabaseUrl] comes from the build config. When it is blank (a contributor
 * build without keys), the token is dropped and the site's copy is used alone.
 */
internal fun AppConfigDto.toModel(supabaseUrl: String): AppConfig = AppConfig(
    contractVersion = contractVersion,
    dataBaseUrls = data.baseUrls.mapNotNull { base ->
        when {
            base != SUPABASE_STORAGE_TOKEN -> base.trimEnd('/')
            supabaseUrl.isBlank() -> null
            else -> supabaseUrl.trimEnd('/') + "/storage/v1/object/public/quran"
        }
    },
    apiBaseUrl = api.baseUrl.trimEnd('/'),
    audio = AudioConfig(audio.reciter, audio.sources.map { it.trimEnd('/') }, audio.startTimeoutMs),
    minAppVersion = minAppVersion.android,
    features = features,
)

internal fun SurahDto.toModel(): Surah = Surah(
    number = number,
    slug = slug,
    nameTransliterated = nameTransliterated,
    nameTranslated = nameTranslated,
    nameArabic = nameArabic,
    ayahCount = ayahCount,
    juz = juz,
    revelationPlace = if (revelationPlace == "medinan") RevelationPlace.MEDINAN else RevelationPlace.MECCAN,
)
