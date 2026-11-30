package com.twintipsolutions.cough.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.twintipsolutions.cough.R

/**
 * Display text for the fixed values the backend returns.
 *
 * The backend always sends these values in English ("dry", "mild", "low",
 * "routine"...) and the app keeps storing and comparing them in English.
 * Only the text shown on screen is localized here. A value that is not in
 * the list is shown exactly as received.
 */
object AnalysisLabels {
    @StringRes
    fun coughTypeRes(raw: String): Int? = when (raw) {
        "dry" -> R.string.cough_type_dry
        "wet" -> R.string.cough_type_wet
        "productive" -> R.string.cough_type_productive
        "barking" -> R.string.cough_type_barking
        "whooping" -> R.string.cough_type_whooping
        "unknown" -> R.string.cough_type_unknown
        "none" -> R.string.cough_type_none
        else -> null
    }

    @StringRes
    fun severityRes(raw: String): Int? = when (raw) {
        "mild" -> R.string.severity_mild
        "moderate" -> R.string.severity_moderate
        "severe" -> R.string.severity_severe
        "unknown" -> R.string.severity_unknown
        "none" -> R.string.severity_none
        else -> null
    }

    @StringRes
    fun likelihoodRes(raw: String): Int? = when (raw) {
        "low" -> R.string.likelihood_low
        "medium" -> R.string.likelihood_medium
        "high" -> R.string.likelihood_high
        else -> null
    }

    @StringRes
    fun urgencyRes(raw: String): Int? = when (raw) {
        "routine" -> R.string.urgency_routine
        "soon" -> R.string.urgency_soon
        "urgent" -> R.string.urgency_urgent
        "none" -> R.string.urgency_none
        else -> null
    }
}

@Composable
fun coughTypeLabel(raw: String): String =
    AnalysisLabels.coughTypeRes(raw)?.let { stringResource(it) } ?: raw

@Composable
fun severityLabel(raw: String): String =
    AnalysisLabels.severityRes(raw)?.let { stringResource(it) } ?: raw

@Composable
fun likelihoodLabel(raw: String): String =
    AnalysisLabels.likelihoodRes(raw)?.let { stringResource(it) } ?: raw

@Composable
fun urgencyLabel(raw: String): String =
    AnalysisLabels.urgencyRes(raw)?.let { stringResource(it) } ?: raw
