package com.noor.quran.feature.profile

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.i18n.R

/** The "AI recitation model" row, driven by its own [RecitationModelRowModel]. */
@Composable
internal fun RecitationModelRow(
    model: RecitationModelRowModel,
    modifier: Modifier = Modifier,
) {
    val phase by model.phase.collectAsStateWithLifecycle()
    LaunchedEffect(model) { model.refresh() }
    RecitationModelRowContent(
        phase = phase,
        onDownload = model::download,
        onDelete = model::remove,
        modifier = modifier,
    )
}

/** Stateless row: icon, title, status line and the phase's action (iOS `RecitationModelRow`). */
@Composable
internal fun RecitationModelRowContent(
    phase: RecitationModelPhase,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoorThemeTokens.colors
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    GroupedRow(modifier = modifier, verticalPadding = 13.dp) {
        RowIcon(Icons.Filled.Memory)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.downloads_model), style = GroupedText.body, color = colors.text)
            Text(
                text = phaseDetail(phase),
                style = GroupedText.caption.copy(fontFeatureSettings = "tnum"),
                color = colors.muted,
            )
        }
        PhaseAction(phase = phase, onDownload = onDownload, onAskDelete = { confirmDelete = true })
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.downloads_deleteModelTitle)) },
            text = { Text(stringResource(R.string.downloads_deleteModelBody)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.bad),
                ) { Text(stringResource(R.string.downloads_delete)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmDelete = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.accent),
                ) { Text(stringResource(R.string.downloads_cancel)) }
            },
            containerColor = colors.cardBackground,
            titleContentColor = colors.text,
            textContentColor = colors.muted,
        )
    }
}

@Composable
private fun phaseDetail(phase: RecitationModelPhase): String = when (phase) {
    RecitationModelPhase.Checking -> stringResource(R.string.downloads_modelBody)
    RecitationModelPhase.NotDownloaded -> stringResource(R.string.downloads_modelNotDownloaded)
    is RecitationModelPhase.Downloading -> stringResource(R.string.downloads_downloading, phase.percent.toString())
    is RecitationModelPhase.Downloaded -> {
        // ByteCountFormatter(.file) on iOS; Android's short file size is the same decimal style.
        val size = Formatter.formatShortFileSize(LocalContext.current, phase.bytes)
        stringResource(R.string.downloads_modelBody) + " " + stringResource(R.string.downloads_about, size)
    }
    RecitationModelPhase.Failed -> stringResource(R.string.downloads_failed)
}

@Composable
private fun PhaseAction(
    phase: RecitationModelPhase,
    onDownload: () -> Unit,
    onAskDelete: () -> Unit,
) {
    val colors = NoorThemeTokens.colors
    when (phase) {
        RecitationModelPhase.Checking, is RecitationModelPhase.Downloading ->
            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = colors.muted, strokeWidth = 2.dp)
        is RecitationModelPhase.Downloaded -> FilledTonalButton(
            onClick = onAskDelete,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = colors.bad.copy(alpha = 0.15f),
                contentColor = colors.bad,
            ),
        ) { Text(stringResource(R.string.downloads_delete), style = GroupedText.subheadlineSemibold) }
        RecitationModelPhase.NotDownloaded, RecitationModelPhase.Failed -> Button(
            onClick = onDownload,
            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
        ) { Text(stringResource(R.string.downloads_download), style = GroupedText.subheadlineSemibold) }
    }
}

@Preview
@Composable
private fun RecitationModelRowPreview() {
    NoorTheme {
        GroupedSection(header = stringResource(R.string.downloads_title)) {
            RecitationModelRowContent(RecitationModelPhase.Downloaded(55_000_000), onDownload = {}, onDelete = {})
            GroupedDivider()
            RecitationModelRowContent(RecitationModelPhase.NotDownloaded, onDownload = {}, onDelete = {})
            GroupedDivider()
            RecitationModelRowContent(RecitationModelPhase.Downloading(0.42), onDownload = {}, onDelete = {})
        }
    }
}
