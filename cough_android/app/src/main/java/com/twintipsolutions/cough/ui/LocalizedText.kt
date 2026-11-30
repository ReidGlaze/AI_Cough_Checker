package com.twintipsolutions.cough.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.TextUnit
import com.twintipsolutions.cough.R

/**
 * Line height for large headings that can wrap onto two lines in translation.
 *
 * English headings fit on one line and keep the line height they have always
 * had (unspecified), so the English layout does not move. In the other
 * languages a heading may wrap, and without a line height that matches the
 * font size the two lines would overlap.
 */
@Composable
fun wrappingHeadingLineHeight(translated: TextUnit): TextUnit =
    if (stringResource(R.string.ai_language_code).isEmpty()) TextUnit.Unspecified else translated
