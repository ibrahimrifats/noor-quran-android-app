package com.noor.quran.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.Surah

@Composable
fun HomeScreen(viewModel: HomeViewModel, modifier: Modifier = Modifier) {
    val surahs by viewModel.surahs.collectAsStateWithLifecycle()
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { Header() }
        items(surahs, key = { it.number }) { SurahRow(it) }
    }
}

@Composable
private fun Header() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.brand_name), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.brand_tagline), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SurahRow(surah: Surah) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${surah.number}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(end = 16.dp))
            Column(Modifier.weight(1f)) {
                Text(surah.nameTransliterated, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${surah.ayahCount} ${stringResource(R.string.surahs_ayatUnit)}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(surah.nameArabic, style = MaterialTheme.typography.titleLarge)
        }
    }
}
