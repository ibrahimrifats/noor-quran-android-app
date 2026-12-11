package com.noor.quran.feature.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.quran.core.design.OnboardingTheme
import com.noor.quran.core.i18n.R

internal val CardShape = RoundedCornerShape(18.dp)
internal val TileShape = RoundedCornerShape(12.dp)

/** A tappable card row: icon tile, title, optional body, and a radio or checkbox. */
@Composable
internal fun OnboardingChoiceRow(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    isMultiple: Boolean = false,
    icon: @Composable () -> Unit,
) {
    val colors = OnboardingTheme.colors
    val fill by animateColorAsState(if (isSelected) colors.selectedFill else colors.background, tween(150), label = "fill")
    val border by animateColorAsState(if (isSelected) colors.selectedBorder else colors.hairline, tween(150), label = "border")
    val width by animateDpAsState(if (isSelected) 2.dp else 1.dp, tween(150), label = "width")
    val selection = if (isMultiple) {
        Modifier.toggleable(value = isSelected, role = Role.Checkbox, onValueChange = { onClick() })
    } else {
        Modifier.selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(fill, CardShape)
            .border(width, border, CardShape)
            .then(selection)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(42.dp)
                .background(if (isSelected) colors.background else colors.surface, TileShape),
            contentAlignment = Alignment.Center,
        ) { icon() }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = colors.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            if (detail != null) {
                Text(detail, color = colors.secondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }
        OnboardingSelectionMark(isSelected = isSelected, isSquare = isMultiple)
    }
}

/** A plain list row with a hairline under it (language and country lists). */
@Composable
internal fun OnboardingListRow(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    showsDivider: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
) {
    val colors = OnboardingTheme.colors
    Column(modifier.fillMaxWidth().selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading?.invoke()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = colors.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                if (detail != null) {
                    Text(detail, color = colors.secondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
            OnboardingSelectionMark(isSelected = isSelected, isSquare = false)
        }
        if (showsDivider) HorizontalDivider(thickness = 1.dp, color = colors.hairline)
    }
}

@Composable
internal fun OnboardingSelectionMark(isSelected: Boolean, isSquare: Boolean, modifier: Modifier = Modifier) {
    val colors = OnboardingTheme.colors
    val shape = RoundedCornerShape(if (isSquare) 7.dp else 12.dp)
    Box(
        modifier = modifier
            .size(24.dp)
            .then(
                if (isSelected) Modifier.background(colors.primary, shape) else Modifier.border(1.5.dp, colors.ring, shape),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(16.dp))
        }
    }
}

/** The grey note with an icon under several steps. */
@Composable
internal fun OnboardingNote(text: String, modifier: Modifier = Modifier, icon: ImageVector = Icons.Outlined.Info) {
    val colors = OnboardingTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(14.dp))
            .padding(vertical = 12.dp, horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
        Text(text, color = colors.noteText, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
    }
}

/** Small uppercase label above a list section ("ALL COUNTRIES"). */
@Composable
internal fun OnboardingSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        color = OnboardingTheme.colors.secondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.7.sp,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 18.dp, start = 4.dp, end = 4.dp, bottom = 4.dp)
            .semantics { heading() },
    )
}

/** A rounded card holding switch rows separated by hairlines. */
@Composable
internal fun OnboardingCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .border(1.dp, OnboardingTheme.colors.hairline, CardShape)
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) { content() }
}

@Composable
internal fun OnboardingToggleRow(
    title: String,
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    showsDivider: Boolean = false,
) {
    val colors = OnboardingTheme.colors
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(value = isOn, role = Role.Switch, onValueChange = onChange)
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = colors.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                if (detail != null) {
                    Text(detail, color = colors.secondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
            Switch(
                checked = isOn,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = colors.selectedBorder,
                    checkedThumbColor = colors.background,
                    checkedBorderColor = colors.selectedBorder,
                    uncheckedTrackColor = colors.track,
                    uncheckedThumbColor = colors.ring,
                    uncheckedBorderColor = colors.ring,
                ),
            )
        }
        if (showsDivider) HorizontalDivider(thickness = 1.dp, color = colors.hairline)
    }
}

/** A square tile with a tinted icon (welcome, mic and model screens). */
@Composable
internal fun OnboardingIconTile(icon: ImageVector, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val colors = OnboardingTheme.colors
    Box(
        modifier = modifier
            .size(size)
            .background(colors.selectedFill, RoundedCornerShape(size * 0.31f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(size * 0.5f))
    }
}

/** A 1-dp hairline. */
@Composable
internal fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(OnboardingTheme.colors.hairline))
}

@Preview
@Composable
private fun OnboardingComponentsPreview() {
    Column(
        Modifier.background(OnboardingTheme.colors.background).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OnboardingChoiceRow(
            title = stringResource(R.string.onboarding_goals_daily_title),
            detail = stringResource(R.string.onboarding_goals_daily_body),
            isSelected = true,
            isMultiple = true,
            onClick = {},
        ) { OnboardingSelectionMark(isSelected = false, isSquare = true) }
        OnboardingListRow(title = stringResource(R.string.onboarding_country_title), isSelected = false, onClick = {})
        OnboardingSectionLabel(stringResource(R.string.onboarding_country_all))
        OnboardingCard {
            OnboardingToggleRow(stringResource(R.string.onboarding_daily_reminder), isOn = true, onChange = {}, showsDivider = true)
            OnboardingToggleRow(stringResource(R.string.onboarding_daily_verse), isOn = false, onChange = {})
        }
        OnboardingNote(stringResource(R.string.onboarding_about_note))
    }
}
