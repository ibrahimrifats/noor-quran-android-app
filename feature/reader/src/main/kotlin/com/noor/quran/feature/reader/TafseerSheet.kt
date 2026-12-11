package com.noor.quran.feature.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noor.quran.core.data.ports.TafseerReader
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.Surah
import com.noor.quran.core.model.Tafseer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal sealed interface TafseerPhase {
    data object Loading : TafseerPhase

    data class Ready(val tafseer: Tafseer) : TafseerPhase

    data object Empty : TafseerPhase

    data object Failed : TafseerPhase
}

/** Loads one ayah's tafseer; lives as long as the sheet (iOS `TafseerSheet`'s `@State phase`). */
internal class TafseerLoader(
    private val reader: TafseerReader,
    private val scope: CoroutineScope,
) {
    private val _phase = MutableStateFlow<TafseerPhase>(TafseerPhase.Loading)
    val phase: StateFlow<TafseerPhase> = _phase.asStateFlow()
    private var job: Job? = null

    fun load(surah: Surah, ayah: Int, languageCode: String) {
        job?.cancel()
        job = scope.launch {
            _phase.value = TafseerPhase.Loading
            _phase.value = try {
                reader.forAyah(surah, ayah, languageCode)?.let { TafseerPhase.Ready(it) } ?: TafseerPhase.Empty
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                TafseerPhase.Failed
            }
        }
    }
}

/** Verified tafseer paragraphs as plain text, never HTML (INVARIANTS #1; iOS `TafseerSheet`). */
@Composable
internal fun TafseerSheet(
    surah: Surah,
    ayahNumber: Int,
    languageCode: String,
    reader: TafseerReader,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val loader = remember(reader) { TafseerLoader(reader, scope) }
    val phase by loader.phase.collectAsStateWithLifecycle()
    LaunchedEffect(surah.number, ayahNumber, languageCode) { loader.load(surah, ayahNumber, languageCode) }

    NoorSheet(
        title = stringResource(R.string.tafseer_title),
        closeLabel = stringResource(R.string.tafseer_close),
        onDismiss = onDismiss,
    ) {
        val colors = NoorThemeTokens.colors
        when (val current = phase) {
            TafseerPhase.Loading -> Column(
                Modifier.fillMaxWidth().heightIn(min = 240.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator(color = colors.accent)
                Text(stringResource(R.string.tafseer_loading), style = ReaderType.subheadline, color = colors.muted)
            }
            is TafseerPhase.Ready -> TafseerContent(surah, current.tafseer)
            TafseerPhase.Empty -> Box(Modifier.heightIn(min = 280.dp)) {
                ContentUnavailable(
                    title = stringResource(R.string.tafseer_comingSoonTitle),
                    description = stringResource(R.string.tafseer_comingSoonBody),
                    icon = Icons.Filled.Book,
                )
            }
            TafseerPhase.Failed -> Box(Modifier.heightIn(min = 280.dp)) {
                ContentUnavailable(
                    title = stringResource(R.string.tafseer_loadFailed),
                    description = stringResource(R.string.offline_reader),
                    actionLabel = stringResource(R.string.tafseer_retry),
                    onAction = { loader.load(surah, ayahNumber, languageCode) },
                )
            }
        }
    }
}

@Composable
private fun TafseerContent(surah: Surah, tafseer: Tafseer) {
    val colors = NoorThemeTokens.colors
    val range = if (tafseer.ayahFrom == tafseer.ayahTo) "${tafseer.ayahFrom}" else "${tafseer.ayahFrom}-${tafseer.ayahTo}"
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "header", contentType = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${surah.nameTransliterated} · ${surah.number}:$range",
                    style = ReaderType.captionSemibold.copy(fontFeatureSettings = ReaderType.TABULAR),
                    color = colors.accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.subtleTint)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
                Text(
                    tafseer.sourceName,
                    style = ReaderType.title3Bold,
                    color = colors.text,
                    modifier = Modifier.padding(top = 4.dp),
                )
                tafseer.sourceDescription?.takeIf { it.isNotEmpty() }?.let {
                    Text(it, style = ReaderType.caption, color = colors.muted)
                }
            }
        }
        item(key = "divider", contentType = "divider") { HorizontalDivider(color = colors.line) }
        itemsIndexed(tafseer.paragraphs, key = { index, _ -> index }, contentType = { _, _ -> "paragraph" }) { _, paragraph ->
            Text(
                paragraph,
                style = ReaderType.body.copy(lineHeight = 28.sp),
                color = colors.text,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
