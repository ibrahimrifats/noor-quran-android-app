package com.noor.quran.feature.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.QuranTypography
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.model.ReaderMode

/** The dock's own padding; the download water reaches past it. */
internal val DockPaddingH = 12.dp
internal val DockPaddingV = 10.dp

/** What the dock can do; every judgement still comes from the engine's events. */
internal class MicDockActions(
    val onStart: () -> Unit,
    val onStop: () -> Unit,
    val onReset: () -> Unit,
    val onToggleRevealAll: () -> Unit,
    val onSeeDetails: () -> Unit,
    val onNextAyah: () -> Unit,
    val onOpenSettings: () -> Unit,
)

/**
 * The floating dock at the bottom of the reader in Read with AI and Memorize
 * (iOS `MicDockView`): one bar per [PracticePhase], the heard text above it.
 */
@Composable
internal fun MicDock(
    mode: ReaderMode,
    practice: PracticeState,
    allRevealed: Boolean,
    showUnvalidatedChecks: Boolean,
    hasNextAyah: Boolean,
    actions: MicDockActions,
    modifier: Modifier = Modifier,
) {
    val colors = NoorThemeTokens.colors
    val shape = RoundedCornerShape(50)
    val checksEnabled = mode == ReaderMode.AI && showUnvalidatedChecks
    Column(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .padding(bottom = 8.dp)
            .shadow(16.dp, shape, ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.10f))
            .background(colors.cardBackground, shape)
            .border(0.8.dp, colors.line.copy(alpha = 0.8f), shape)
            .padding(horizontal = DockPaddingH, vertical = DockPaddingV),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (practice.heardText.isNotEmpty()) {
            Text(
                text = practice.heardText,
                style = QuranTypography.arabic(ArabicScript.UTHMANI, 20),
                color = colors.text,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
        when (val phase = practice.phase) {
            PracticePhase.Idle -> IdleBar(mode, checksEnabled, allRevealed, actions)
            is PracticePhase.Preparing -> MicPreparingBar(mode, phase.progress)
            PracticePhase.Listening -> ListeningBar(actions.onStop)
            PracticePhase.Checking -> CheckingBar(actions.onReset)
            PracticePhase.Ended -> EndedBar(checksEnabled, practice, hasNextAyah, actions)
            PracticePhase.PermissionDenied -> DeniedBar(actions.onOpenSettings, actions.onReset)
            is PracticePhase.Failed -> FailedBar(actions.onReset)
        }
    }
}

@Composable
private fun IdleBar(mode: ReaderMode, checksEnabled: Boolean, allRevealed: Boolean, actions: MicDockActions) {
    val colors = NoorThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(42.dp).background(colors.surfaceSecondary, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = colors.text, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(modeTitle(mode), style = ReaderType.subheadlineSemibold, color = colors.text)
            val hint = when {
                mode == ReaderMode.MEMORIZE -> R.string.reader_hints_memorize
                checksEnabled -> R.string.tajweedChecks_focusHint
                else -> R.string.reader_hints_ai
            }
            Text(
                stringResource(hint),
                style = ReaderType.caption,
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (mode == ReaderMode.MEMORIZE) {
            CircleIconButton(
                icon = if (allRevealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                contentDescription = stringResource(if (allRevealed) R.string.mic_hideAll else R.string.mic_peekAll),
                size = 36.dp,
                background = colors.surfaceSecondary,
                tint = colors.text,
                onClick = actions.onToggleRevealAll,
            )
        } else {
            CircleIconButton(
                icon = Icons.Filled.Replay,
                contentDescription = stringResource(R.string.mic_startOver),
                size = 36.dp,
                background = colors.surfaceSecondary,
                tint = colors.text,
                onClick = actions.onReset,
            )
        }
        CircleIconButton(
            icon = Icons.Outlined.Mic,
            contentDescription = stringResource(R.string.mic_start),
            size = 46.dp,
            background = colors.text,
            tint = colors.cardBackground,
            onClick = actions.onStart,
        )
    }
}

@Composable
internal fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String?,
    size: Dp,
    background: Color,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.45f))
    }
}

@Preview
@Composable
private fun IdlePreview() {
    NoorTheme {
        MicDock(
            mode = ReaderMode.AI,
            practice = PracticeState(),
            allRevealed = false,
            showUnvalidatedChecks = true,
            hasNextAyah = true,
            actions = MicDockActions({}, {}, {}, {}, {}, {}, {}),
        )
    }
}

@Preview
@Composable
private fun MemorizeEndedPreview() {
    NoorTheme {
        Column {
            MicDock(
                mode = ReaderMode.MEMORIZE,
                practice = PracticeState(phase = PracticePhase.Ended),
                allRevealed = false,
                showUnvalidatedChecks = false,
                hasNextAyah = false,
                actions = MicDockActions({}, {}, {}, {}, {}, {}, {}),
            )
            Spacer(Modifier.width(1.dp))
        }
    }
}
