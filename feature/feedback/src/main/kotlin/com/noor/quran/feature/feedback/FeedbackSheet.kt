package com.noor.quran.feature.feedback

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.Spacing
import com.noor.quran.core.i18n.R
import kotlinx.coroutines.launch

/**
 * The feedback form as a full-height sheet (iOS `FeedbackSheet`): rating,
 * type, message, device-info switch and Send; after a successful send, a
 * thank-you page with Done. The app chooses [FeedbackViewModel]'s pagePath
 * ("dashboard" or "profile") from where the sheet was opened.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun FeedbackSheet(
    viewModel: FeedbackViewModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier,
        containerColor = NoorThemeTokens.colors.groupedBackground,
    ) {
        FeedbackContent(
            state = state,
            actions = FeedbackActions(
                onClose = close,
                onRating = viewModel::setRating,
                onType = viewModel::setType,
                onMessage = viewModel::setMessage,
                onDeviceInfo = viewModel::setIncludeDeviceInfo,
                onSend = viewModel::submit,
            ),
        )
    }
}

/** The sheet's inline bar plus the form, or the thank-you page once sent. */
@Composable
internal fun FeedbackContent(state: FeedbackUiState, actions: FeedbackActions, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        SheetTopBar(
            title = stringResource(R.string.feedback_title),
            closeLabel = stringResource(R.string.feedback_close),
            onClose = actions.onClose,
        )
        if (state.isSent) {
            ThankYouView(onDone = actions.onClose)
        } else {
            FeedbackForm(state = state, actions = actions)
        }
    }
}

/** iOS inline title with the cancellation button at the leading edge; labels wrap, never clip. */
@Composable
private fun SheetTopBar(title: String, closeLabel: String, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            TextButton(onClick = onClose) {
                Text(closeLabel, style = GroupedText.body, color = colors.accent)
            }
        }
        Text(
            text = title,
            style = GroupedText.headline,
            color = colors.text,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(2f).semantics { heading() },
        )
        Box(modifier = Modifier.weight(1f))
    }
}

/** iOS `thankYouView`: centred check, title, body, and a prominent Done button. */
@Composable
private fun ThankYouView(onDone: () -> Unit, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    Column(
        modifier = modifier.fillMaxWidth().heightIn(min = 420.dp).padding(bottom = Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.lg, Alignment.CenterVertically),
    ) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.accent, modifier = Modifier.size(64.dp))
        Text(
            text = stringResource(R.string.feedback_thanksTitle),
            style = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
            color = colors.text,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.feedback_thanksBody),
            style = GroupedText.subheadline,
            color = colors.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = Spacing.xxl),
        )
        Button(
            onClick = onDone,
            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
            modifier = Modifier.padding(top = Spacing.xl),
        ) {
            Text(stringResource(R.string.feedback_done))
        }
    }
}

private val previewActions = FeedbackActions({}, {}, {}, {}, {}, {})

@Preview
@Composable
private fun FeedbackFormPreview() {
    NoorTheme {
        FeedbackContent(
            state = FeedbackUiState(message = "The audio paused.", problem = FeedbackProblem.TOO_FAST),
            actions = previewActions,
            modifier = Modifier.background(NoorThemeTokens.colors.groupedBackground).fillMaxSize(),
        )
    }
}

@Preview
@Composable
private fun FeedbackThanksPreview() {
    NoorTheme(darkTheme = true) {
        FeedbackContent(
            state = FeedbackUiState(isSent = true),
            actions = previewActions,
            modifier = Modifier.background(NoorThemeTokens.colors.groupedBackground).fillMaxSize(),
        )
    }
}
