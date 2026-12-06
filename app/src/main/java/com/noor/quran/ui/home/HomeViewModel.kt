package com.noor.quran.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noor.quran.data.Services
import com.noor.quran.data.ports.SurahCatalog
import com.noor.quran.model.Surah
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class HomeViewModel(
    private val catalog: SurahCatalog = Services.surahs,
) : ViewModel() {
    private val _surahs = MutableStateFlow<List<Surah>>(emptyList())
    val surahs: StateFlow<List<Surah>> = _surahs

    init {
        viewModelScope.launch { _surahs.value = catalog.list() }
    }
}
