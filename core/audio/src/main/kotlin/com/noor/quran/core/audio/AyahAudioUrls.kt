package com.noor.quran.core.audio

import com.noor.quran.core.model.AyahRef

/**
 * Where one ayah's MP3 is, in failover order: {source}/{SSS}{AAA}.mp3, the
 * EveryAyah layout (e.g. 2:255 → .../002255.mp3). Sources come from
 * app-config "audio.sources" (docs/api/mobile-contract.md §4).
 */
public object AyahAudioUrls {
    public fun fileName(ayah: AyahRef): String = "%03d%03d.mp3".format(ayah.surah, ayah.ayah)

    public fun forAyah(ayah: AyahRef, sources: List<String>): List<String> =
        sources.map { "${it.trimEnd('/')}/${fileName(ayah)}" }
}
