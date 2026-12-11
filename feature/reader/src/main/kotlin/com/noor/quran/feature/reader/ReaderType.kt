package com.noor.quran.feature.reader

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * The iOS Dynamic Type styles the reader screens use ("Large" sizes), so the
 * Android reader reads at the same sizes as the iOS one. Sizes are in sp so
 * they still follow the system font scale.
 */
internal object ReaderType {
    val title3Bold = TextStyle(fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold)
    val body = TextStyle(fontSize = 17.sp, lineHeight = 22.sp)
    val subheadline = TextStyle(fontSize = 15.sp, lineHeight = 20.sp)
    val subheadlineMedium = subheadline.copy(fontWeight = FontWeight.Medium)
    val subheadlineSemibold = subheadline.copy(fontWeight = FontWeight.SemiBold)
    val subheadlineItalic = subheadline.copy(fontStyle = FontStyle.Italic)
    val footnoteMedium = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
    val caption = TextStyle(fontSize = 12.sp, lineHeight = 16.sp)
    val captionMedium = caption.copy(fontWeight = FontWeight.Medium)
    val captionSemibold = caption.copy(fontWeight = FontWeight.SemiBold)
    val captionBold = caption.copy(fontWeight = FontWeight.Bold)
    val caption2 = TextStyle(fontSize = 11.sp, lineHeight = 13.sp)
    val caption2Medium = caption2.copy(fontWeight = FontWeight.Medium)

    /** iOS `.monospacedDigit()`: tabular figures so numbers don't jiggle. */
    const val TABULAR = "tnum"
}
