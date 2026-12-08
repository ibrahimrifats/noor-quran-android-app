package com.noor.quran.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noor.quran.core.data.ports.SurahCatalog
import com.noor.quran.core.model.Surah
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Gets its port through the constructor, so tests and previews pass a fake catalog. */
class HomeViewModel(private val catalog: SurahCatalog) : ViewModel() {
    private val _surahs = MutableStateFlow<List<Surah>>(emptyList())
    val surahs: StateFlow<List<Surah>> = _surahs.asStateFlow()

    init {
        viewModelScope.launch { _surahs.value = catalog.list() }
    }
}
