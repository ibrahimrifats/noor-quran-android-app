package com.noor.quran.data

import com.noor.quran.data.adapters.BundledSurahCatalog
import com.noor.quran.data.ports.SurahCatalog

/**
 * Composition root: the only place that decides which adapter backs each port.
 * A new data feature is a new port, a new adapter and one line here.
 */
object Services {
    val surahs: SurahCatalog by lazy { BundledSurahCatalog() }
}
