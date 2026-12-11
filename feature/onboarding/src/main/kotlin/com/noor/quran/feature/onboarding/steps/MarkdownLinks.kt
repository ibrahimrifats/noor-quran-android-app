package com.noor.quran.feature.onboarding.steps

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink

private val LINK = Regex("""\[([^\]]+)]\((https://[^)\s]+)\)""")

/**
 * Turns the `[label](https://…)` links of a translated string into tappable
 * links, as SwiftUI does for a Markdown `LocalizedStringKey`. Only https URLs
 * become links (a translation can never point the reader at another scheme).
 * O(n) in the text length.
 */
internal fun markdownLinks(text: String, linkColor: Color): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    for (match in LINK.findAll(text)) {
        append(text.substring(cursor, match.range.first))
        val (label, url) = match.destructured
        withLink(LinkAnnotation.Url(url, TextLinkStyles(SpanStyle(color = linkColor)))) { append(label) }
        cursor = match.range.last + 1
    }
    append(text.substring(cursor))
}
