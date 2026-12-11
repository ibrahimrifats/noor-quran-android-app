package com.noor.quran.feature.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.QuranTypography
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.recitation.CheckCategory
import com.noor.quran.core.recitation.RecitationCheck
import com.noor.quran.core.recitation.RuleCitation

/** Checks grouped in the fixed category order, empty groups left out. */
internal fun groupChecks(checks: List<RecitationCheck>): List<Pair<CheckCategory, List<RecitationCheck>>> {
    val grouped = checks.groupBy { it.category }
    return CheckCategory.entries.mapNotNull { category ->
        grouped[category]?.takeIf { it.isNotEmpty() }?.let { category to it }
    }
}

/**
 * The post-take checks, grouped by category, with the book citation of each
 * tajweed rule and the disclaimer footer (iOS `TajweedChecksSheet`). The list
 * comes only from the engine's `RecitationEvent.Checks`.
 */
@Composable
internal fun TajweedChecksSheet(
    checks: List<RecitationCheck>,
    tokens: List<String>,
    arabicWords: List<String>,
    script: ArabicScript,
    onDismiss: () -> Unit,
) {
    val colors = NoorThemeTokens.colors
    val resources = LocalResources.current
    val formatter = remember(tokens, resources) { RecitationCheckText(tokens, ResourceCheckStrings(resources)) }
    val sections = remember(checks) { groupChecks(checks) }
    val canShowWords = arabicWords.isNotEmpty() && checks.all { it.wordIndex in arabicWords.indices }
    val isArabic = LocalConfiguration.current.locales[0].language == "ar"

    NoorSheet(
        title = stringResource(R.string.tajweedChecks_sheetTitle),
        closeLabel = stringResource(R.string.mic_deniedClose),
        onDismiss = onDismiss,
    ) {
        LazyColumn(Modifier.fillMaxWidth()) {
            sections.forEach { (category, items) ->
                item(key = "header-$category", contentType = "header") { SectionHeader(categoryTitle(category)) }
                items(items, key = { it.id }, contentType = { "check" }) { check ->
                    SectionCard(isFirst = check == items.first(), isLast = check == items.last()) {
                        CheckRow(check, formatter, if (canShowWords) arabicWords[check.wordIndex] else null, script, isArabic)
                    }
                }
            }
            item(key = "disclaimer", contentType = "footer") {
                Spacer(Modifier.size(16.dp))
                SectionCard(isFirst = true, isLast = true) {
                    Text(
                        stringResource(R.string.mic_disclaimer),
                        style = ReaderType.caption,
                        color = colors.muted,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
                Spacer(Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun CheckRow(
    check: RecitationCheck,
    formatter: RecitationCheckText,
    word: String?,
    script: ArabicScript,
    isArabic: Boolean,
) {
    val colors = NoorThemeTokens.colors
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (word != null) {
                Text(word, style = QuranTypography.arabic(script, 22), color = colors.text)
            } else {
                Text(
                    stringResource(R.string.tajweedChecks_word, (check.wordIndex + 1).toString()),
                    style = ReaderType.subheadlineSemibold,
                    color = colors.text,
                )
            }
            Spacer(Modifier.weight(1f).size(8.dp))
            if (!check.isValidated) {
                Text(
                    stringResource(R.string.tajweedChecks_notValidated),
                    style = ReaderType.caption2Medium,
                    color = colors.warn,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.warn.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        Text(formatter.line(check), style = ReaderType.body, color = colors.text)
        if (check.category == CheckCategory.TAJWEED) {
            val ruleName = localizedRuleName(check, isArabic)
            if (ruleName != null) Text(ruleName, style = ReaderType.subheadlineMedium, color = colors.accent)
            check.citation?.let { CitationDisclosure(it, isArabic) }
        }
    }
}

@Composable
private fun CitationDisclosure(citation: RuleCitation, isArabic: Boolean) {
    val colors = NoorThemeTokens.colors
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.padding(top = 2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.tajweedChecks_citationTitle),
                style = ReaderType.captionMedium,
                color = colors.muted,
                modifier = Modifier.weight(1f),
            )
            Icon(
                if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(18.dp),
            )
        }
        AnimatedVisibility(expanded) { CitationDetails(citation, isArabic) }
    }
}

@Composable
private fun CitationDetails(citation: RuleCitation, isArabic: Boolean) {
    val colors = NoorThemeTokens.colors
    val uriHandler = LocalUriHandler.current
    val workTitle = if (isArabic && !citation.workAr.isNullOrEmpty()) citation.workAr else citation.work ?: citation.workAr
    Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (!workTitle.isNullOrEmpty()) Text(workTitle, style = ReaderType.captionSemibold, color = colors.text)
        citation.author?.takeIf { it.isNotEmpty() }?.let { Text(it, style = ReaderType.caption, color = colors.muted) }
        citation.edition?.takeIf { it.isNotEmpty() }?.let { Text(it, style = ReaderType.caption, color = colors.muted) }
        // Same bibliographic abbreviations as iOS (vol. / p.), not UI sentences.
        val location = listOfNotNull(
            citation.volume?.takeIf { it.isNotEmpty() }?.let { "vol. $it" },
            citation.page?.takeIf { it.isNotEmpty() }?.let { "p. $it" },
        ).joinToString(", ")
        if (location.isNotEmpty()) Text(location, style = ReaderType.caption, color = colors.muted)
        citation.bayt?.takeIf { it.isNotEmpty() }?.let {
            Text(it, style = ReaderType.caption, color = colors.text, modifier = Modifier.padding(top = 2.dp))
        }
        citation.excerpt?.takeIf { it.isNotEmpty() }?.let {
            Text(it, style = ReaderType.caption, color = colors.text, modifier = Modifier.padding(top = 2.dp))
        }
        citation.url?.let { url ->
            Text(
                url,
                style = ReaderType.caption,
                color = colors.accent,
                modifier = Modifier.clickable { runCatching { uriHandler.openUri(url) } },
            )
        }
        citationStatus(citation.status)?.let {
            Text(stringResource(it), style = ReaderType.caption2, color = colors.muted, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

private fun citationStatus(status: String): Int? = when (status) {
    "quoted" -> R.string.tajweedChecks_citationStatus_quoted
    "bayt" -> R.string.tajweedChecks_citationStatus_bayt
    "on_cited_page" -> R.string.tajweedChecks_citationStatus_onCitedPage
    "located" -> R.string.tajweedChecks_citationStatus_located
    else -> null
}

private fun localizedRuleName(check: RecitationCheck, isArabic: Boolean): String? =
    if (isArabic) {
        check.ruleNameAr?.takeIf { it.isNotEmpty() } ?: check.ruleNameEn
    } else {
        check.ruleNameEn?.takeIf { it.isNotEmpty() } ?: check.ruleNameAr
    }

@Composable
private fun categoryTitle(category: CheckCategory): String = stringResource(
    when (category) {
        CheckCategory.LETTERS -> R.string.tajweedChecks_categories_letters
        CheckCategory.HARAKAT -> R.string.tajweedChecks_categories_harakat
        CheckCategory.VOWEL_LENGTH -> R.string.tajweedChecks_categories_vowelLength
        CheckCategory.TAJWEED -> R.string.tajweedChecks_categories_tajweed
    },
)
