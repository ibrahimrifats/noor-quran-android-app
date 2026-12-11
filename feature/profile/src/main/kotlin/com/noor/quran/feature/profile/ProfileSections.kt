package com.noor.quran.feature.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.Spacing
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.AppAppearance
import com.noor.quran.core.model.AppUser

/** Signed in: avatar, name and email, then "Log out" (iOS `accountSection`). */
@Composable
internal fun SignedInRows(user: AppUser, onSignOut: () -> Unit, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    Column(modifier = modifier) {
        GroupedRow(verticalPadding = 15.dp) {
            Icon(
                imageVector = Icons.Filled.AccountCircle,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(44.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(user.displayName ?: stringResource(R.string.brand_name), style = GroupedText.headline, color = colors.text)
                user.email?.let { Text(it, style = GroupedText.caption, color = colors.muted) }
            }
        }
        GroupedDivider()
        GroupedRow(onClick = onSignOut) {
            Text(stringResource(R.string.auth_signOut), style = GroupedText.body, color = colors.bad)
        }
    }
}

/**
 * Signed out: title, hint, any error and the Google button. Apple sign-in
 * does not exist on Android, so iOS's Apple button has no counterpart.
 */
@Composable
internal fun SignedOutBlock(
    isSigningIn: Boolean,
    @StringRes authError: Int?,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoorThemeTokens.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = 15.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.auth_title), style = GroupedText.headline, color = colors.text)
        Text(stringResource(R.string.settingsPage_signInHint), style = GroupedText.caption, color = colors.muted)
        if (authError != null) {
            Text(stringResource(authError), style = GroupedText.caption, color = colors.bad)
        }
        Button(
            onClick = onSignIn,
            enabled = !isSigningIn,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
        ) {
            Row(
                modifier = Modifier.padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isSigningIn) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = colors.onAccent, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = stringResource(if (isSigningIn) R.string.auth_redirecting else R.string.auth_google),
                    style = GroupedText.subheadlineSemibold,
                )
            }
        }
    }
}

/** iOS menu-style Picker row: label, the chosen language and a pop-up menu. */
@Composable
internal fun LanguageRow(
    languages: List<LanguageOption>,
    selectedCode: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoorThemeTokens.colors
    var expanded by remember { mutableStateOf(false) }
    val selectedName = languages.firstOrNull { it.code == selectedCode }?.name ?: selectedCode
    GroupedRow(modifier = modifier, onClick = { expanded = true }) {
        Text(stringResource(R.string.settingsPage_language), style = GroupedText.body, color = colors.text, modifier = Modifier.weight(1f))
        Box {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(selectedName, style = GroupedText.body, color = colors.muted)
                Icon(Icons.Filled.UnfoldMore, contentDescription = null, tint = colors.muted, modifier = Modifier.size(16.dp))
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = colors.cardBackground,
            ) {
                languages.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.name, style = GroupedText.body, color = colors.text) },
                        onClick = {
                            expanded = false
                            onSelect(option.code)
                        },
                        leadingIcon = {
                            if (option.code == selectedCode) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = colors.accent)
                            } else {
                                Spacer(Modifier.size(24.dp))
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun CountryRow(countryName: String?, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    GroupedRow(modifier = modifier) {
        Text(stringResource(R.string.profile_country), style = GroupedText.body, color = colors.text, modifier = Modifier.weight(1f))
        Text(
            text = countryName ?: stringResource(R.string.profile_countryUnset),
            style = GroupedText.body,
            color = colors.muted,
            textAlign = TextAlign.End,
        )
    }
}

/** Light | Dark; with no saved choice it shows what the system is showing (iOS `appearanceBinding`). */
@Composable
internal fun AppearanceRow(
    selected: AppAppearance,
    onSelect: (AppAppearance) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoorThemeTokens.colors
    GroupedRow(modifier = modifier, verticalPadding = 6.dp) {
        RowIcon(Icons.Filled.DarkMode)
        Text(stringResource(R.string.settingsPage_appearance), style = GroupedText.body, color = colors.text, modifier = Modifier.weight(1f))
        val options = listOf(AppAppearance.LIGHT to R.string.settingsPage_light, AppAppearance.DARK to R.string.settingsPage_dark)
        SingleChoiceSegmentedButtonRow {
            options.forEachIndexed { index, (appearance, label) ->
                SegmentedButton(
                    selected = selected == appearance,
                    onClick = { onSelect(appearance) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    icon = {},
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = colors.subtleTint,
                        activeContentColor = colors.accent,
                        activeBorderColor = colors.line,
                        inactiveContainerColor = colors.cardBackground,
                        inactiveContentColor = colors.text,
                        inactiveBorderColor = colors.line,
                    ),
                ) { Text(stringResource(label), style = GroupedText.footnote) }
            }
        }
    }
}

/** A navigation row: accent icon, title, caption and a chevron. */
@Composable
internal fun NavigationRow(
    icon: ImageVector,
    @StringRes title: Int,
    @StringRes caption: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoorThemeTokens.colors
    GroupedRow(modifier = modifier, onClick = onClick) {
        RowIcon(icon)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(title), style = GroupedText.body, color = colors.text)
            Text(stringResource(caption), style = GroupedText.caption, color = colors.muted)
        }
        RowChevron()
    }
}

@Composable
internal fun ReadingTextRow(onClick: () -> Unit, modifier: Modifier = Modifier) {
    NavigationRow(Icons.Filled.FormatSize, R.string.settingsPage_readingText, R.string.settingsPage_readingTextBody, onClick, modifier)
}

@Composable
internal fun FeedbackRow(onClick: () -> Unit, modifier: Modifier = Modifier) {
    NavigationRow(Icons.Filled.RateReview, R.string.feedback_open, R.string.feedback_settingsHint, onClick, modifier)
}

/** "Show tajweed checks (beta)" switch with its explanation below (iOS Toggle + caption). */
@Composable
internal fun TajweedChecksToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = Spacing.lg, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Text(
                text = stringResource(R.string.tajweedChecks_settingTitle),
                style = GroupedText.body,
                color = colors.text,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = colors.accent,
                    checkedThumbColor = colors.onAccent,
                    checkedBorderColor = colors.accent,
                ),
            )
        }
        Text(stringResource(R.string.tajweedChecks_settingBody), style = GroupedText.caption, color = colors.muted)
    }
}

/** A plain caption row (the App section's notes). */
@Composable
internal fun NoteRow(@StringRes text: Int, modifier: Modifier = Modifier) {
    GroupedRow(modifier = modifier) {
        Text(stringResource(text), style = GroupedText.caption, color = NoorThemeTokens.colors.muted, modifier = Modifier.weight(1f))
    }
}
