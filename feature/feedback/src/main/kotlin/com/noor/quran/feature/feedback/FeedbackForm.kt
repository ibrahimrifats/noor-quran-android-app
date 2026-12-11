package com.noor.quran.feature.feedback

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.Spacing
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.FeedbackType

/** Every event the form sends up to [FeedbackViewModel]. */
internal class FeedbackActions(
    val onClose: () -> Unit,
    val onRating: (Int) -> Unit,
    val onType: (FeedbackType) -> Unit,
    val onMessage: (String) -> Unit,
    val onDeviceInfo: (Boolean) -> Unit,
    val onSend: () -> Unit,
)

@StringRes
internal fun FeedbackProblem.textRes(): Int = when (this) {
    FeedbackProblem.MESSAGE_TOO_LONG -> R.string.feedback_errors_messageTooLong
    FeedbackProblem.CONTENT_REQUIRED -> R.string.feedback_errors_contentRequired
    FeedbackProblem.TOO_FAST -> R.string.feedback_errors_tooFast
    FeedbackProblem.FAILED -> R.string.feedback_errors_failed
}

/** iOS `formView`: one Form section per field, then the error (if any) and Send. */
@Composable
internal fun FeedbackForm(state: FeedbackUiState, actions: FeedbackActions, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(top = Spacing.lg, bottom = Spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(SectionGap),
    ) {
        GroupedSection(header = stringResource(R.string.feedback_ratingLabel)) {
            StarRating(rating = state.rating, onRate = actions.onRating)
        }
        GroupedSection(header = stringResource(R.string.feedback_typeLabel)) {
            TypePicker(selected = state.type, onSelect = actions.onType)
        }
        GroupedSection(header = stringResource(R.string.feedback_messageLabel)) {
            MessageField(message = state.message, onMessage = actions.onMessage)
            GroupedDivider()
            GroupedRow(verticalPadding = Spacing.sm) {
                Text(
                    text = stringResource(R.string.feedback_privacyNote),
                    style = GroupedText.caption2,
                    color = colors.muted,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = state.remainingCharacters.toString(),
                    style = GroupedText.caption2Number,
                    color = if (state.remainingCharacters < 50) colors.warn else colors.muted,
                )
            }
        }
        GroupedSection(header = null) {
            GroupedRow(
                modifier = Modifier.toggleable(
                    value = state.includeDeviceInfo,
                    role = Role.Switch,
                    onValueChange = actions.onDeviceInfo,
                ),
                verticalPadding = 6.dp,
            ) {
                Text(stringResource(R.string.feedback_deviceInfoTitle), style = GroupedText.body, color = colors.text, modifier = Modifier.weight(1f))
                Switch(
                    checked = state.includeDeviceInfo,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(checkedTrackColor = colors.accent, checkedThumbColor = colors.onAccent),
                )
            }
        }
        state.problem?.let { problem ->
            GroupedSection(header = null) {
                GroupedRow {
                    Text(stringResource(problem.textRes()), style = GroupedText.footnote, color = colors.bad, modifier = Modifier.weight(1f))
                }
            }
        }
        GroupedSection(header = null) {
            SendRow(isSending = state.isSending, enabled = state.canSubmit, onSend = actions.onSend)
        }
    }
}

/** Five tappable stars; filled up to the rating (iOS orange, here the warm `warn` token). */
@Composable
private fun StarRating(rating: Int, onRate: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.sm, vertical = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        for (star in 1..5) {
            val filled = star <= rating
            IconButton(onClick = { onRate(star) }) {
                Icon(
                    imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = stringResource(R.string.feedback_starLabel, star),
                    tint = if (filled) colors.warn else colors.muted.copy(alpha = 0.4f),
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

@Composable
private fun TypePicker(selected: FeedbackType, onSelect: (FeedbackType) -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.feedback_typeLabel)
    val options = listOf(
        FeedbackType.IDEA to R.string.feedback_types_idea,
        FeedbackType.BUG to R.string.feedback_types_bug,
        FeedbackType.CONTENT to R.string.feedback_types_content,
        FeedbackType.PRAISE to R.string.feedback_types_praise,
    )
    SingleChoiceSegmentedButtonRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm)
            .semantics { contentDescription = label },
    ) {
        options.forEachIndexed { index, (type, textRes) ->
            SegmentedButton(
                selected = selected == type,
                onClick = { onSelect(type) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                icon = {},
            ) {
                // Four segments on a phone: the long "Quran or translation error" wraps rather than clips.
                Text(stringResource(textRes), style = GroupedText.caption, textAlign = TextAlign.Center)
            }
        }
    }
}

/** iOS `TextField(axis: .vertical).lineLimit(4...8)` inside a Form row. */
@Composable
private fun MessageField(message: String, onMessage: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    TextField(
        value = message,
        onValueChange = onMessage,
        modifier = modifier.fillMaxWidth(),
        textStyle = GroupedText.body,
        placeholder = { Text(stringResource(R.string.feedback_messagePlaceholder), style = GroupedText.body) },
        minLines = 4,
        maxLines = 8,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedTextColor = colors.text,
            unfocusedTextColor = colors.text,
            focusedPlaceholderColor = colors.muted,
            unfocusedPlaceholderColor = colors.muted,
            cursorColor = colors.accent,
        ),
    )
}

@Composable
private fun SendRow(isSending: Boolean, enabled: Boolean, onSend: () -> Unit, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    GroupedRow(modifier = modifier, onClick = onSend.takeIf { enabled }) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            if (isSending) {
                CircularProgressIndicator(color = colors.muted, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                Text(
                    text = stringResource(R.string.feedback_send),
                    style = GroupedText.headline,
                    color = if (enabled) colors.accent else colors.muted.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Preview
@Composable
private fun FeedbackFormEmptyPreview() {
    NoorTheme {
        Box(Modifier.background(NoorThemeTokens.colors.groupedBackground)) {
            FeedbackForm(state = FeedbackUiState(), actions = FeedbackActions({}, {}, {}, {}, {}, {}))
        }
    }
}
