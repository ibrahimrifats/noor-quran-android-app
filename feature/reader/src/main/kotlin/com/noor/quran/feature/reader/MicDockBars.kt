package com.noor.quran.feature.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.i18n.R

/*
 * The dock's bars after idle (iOS `MicDockView` listening/checking/ended/
 * denied/failed). iOS `.borderedProminent` maps to a filled [Button] and
 * `.bordered` to a [FilledTonalButton].
 */

@Composable
internal fun ListeningBar(onStop: () -> Unit) {
    val colors = NoorThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.size(10.dp).background(colors.bad, CircleShape))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.mic_listening), style = ReaderType.subheadlineSemibold, color = colors.text)
                Text(stringResource(R.string.mic_listeningSub), style = ReaderType.caption2, color = colors.muted)
            }
        }
        Button(
            onClick = onStop,
            colors = ButtonDefaults.buttonColors(containerColor = colors.bad, contentColor = colors.onAccent),
        ) {
            Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.mic_stop), style = ReaderType.subheadlineSemibold)
        }
    }
}

@Composable
internal fun CheckingBar(onClose: () -> Unit) {
    val colors = NoorThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(color = colors.muted, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        Text(
            stringResource(R.string.tajweedChecks_checking),
            style = ReaderType.subheadlineSemibold,
            color = colors.text,
            modifier = Modifier.weight(1f),
        )
        TonalButton(stringResource(R.string.mic_deniedClose), onClose)
    }
}

@Composable
internal fun EndedBar(
    checksEnabled: Boolean,
    practice: PracticeState,
    hasNextAyah: Boolean,
    actions: MicDockActions,
) {
    val colors = NoorThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            when {
                checksEnabled && practice.checks.isNotEmpty() -> TonalButton(
                    text = stringResource(R.string.tajweedChecks_seeDetails, practice.checks.size),
                    onClick = actions.onSeeDetails,
                    tint = colors.accent,
                )
                checksEnabled && practice.didReceiveChecks -> StatusLabel(
                    Icons.Filled.CheckCircle,
                    stringResource(R.string.tajweedChecks_nothingFlagged),
                    colors.accent,
                    ReaderType.captionSemibold,
                    maxLines = 2,
                )
                else -> StatusLabel(
                    Icons.Filled.CheckCircle,
                    stringResource(R.string.mic_finished),
                    colors.accent,
                    ReaderType.subheadlineSemibold,
                )
            }
        }
        if (checksEnabled && hasNextAyah) {
            ProminentButton(stringResource(R.string.tajweedChecks_nextAyah), actions.onNextAyah)
        } else {
            ProminentButton(stringResource(R.string.mic_startOver), actions.onReset)
        }
    }
}

@Composable
internal fun DeniedBar(onOpenSettings: () -> Unit, onClose: () -> Unit) {
    val colors = NoorThemeTokens.colors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        StatusLabel(Icons.Filled.MicOff, stringResource(R.string.mic_deniedTitle), colors.bad, ReaderType.subheadlineSemibold)
        Text(stringResource(R.string.mic_deniedBody), style = ReaderType.caption, color = colors.muted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProminentButton(stringResource(R.string.mic_deniedRetry), onOpenSettings)
            TonalButton(stringResource(R.string.mic_deniedClose), onClose)
        }
    }
}

@Composable
internal fun FailedBar(onRetry: () -> Unit) {
    val colors = NoorThemeTokens.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f)) {
            StatusLabel(Icons.Filled.Warning, stringResource(R.string.mic_failed), colors.warn, ReaderType.subheadline)
        }
        TonalButton(stringResource(R.string.mic_retry), onRetry)
    }
}

@Composable
private fun StatusLabel(icon: ImageVector, text: String, tint: Color, style: TextStyle, maxLines: Int = Int.MAX_VALUE) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(text, style = style, color = tint, maxLines = maxLines)
    }
}

@Composable
internal fun ProminentButton(text: String, onClick: () -> Unit) {
    val colors = NoorThemeTokens.colors
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
    ) { Text(text, style = ReaderType.subheadlineSemibold) }
}

@Composable
internal fun TonalButton(text: String, onClick: () -> Unit, tint: Color = NoorThemeTokens.colors.text) {
    val colors = NoorThemeTokens.colors
    FilledTonalButton(
        onClick = onClick,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = colors.surfaceSecondary,
            contentColor = tint,
        ),
    ) { Text(text, style = ReaderType.subheadline) }
}
