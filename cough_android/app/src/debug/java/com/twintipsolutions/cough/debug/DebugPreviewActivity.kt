package com.twintipsolutions.cough.debug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.twintipsolutions.cough.R
import com.twintipsolutions.cough.domain.model.CoughAnalysisResult
import com.twintipsolutions.cough.domain.model.PotentialCause
import com.twintipsolutions.cough.ui.screens.CoughAnalysisResultView
import com.twintipsolutions.cough.ui.screens.HistoryItem
import com.twintipsolutions.cough.ui.theme.CoughTheme

/**
 * Debug builds only. Shows sample screens without a recording or the backend,
 * for checking translations and layout:
 *
 *   adb shell am start -n com.twintipsolutions.cough/.debug.DebugPreviewActivity \
 *       --es screen result --es type whooping --es severity moderate --es urgency soon
 *
 * screen = result | history | strings
 */
class DebugPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val screen = intent.getStringExtra("screen") ?: "result"
        val type = intent.getStringExtra("type") ?: "dry"
        val severity = intent.getStringExtra("severity") ?: "moderate"
        val urgency = intent.getStringExtra("urgency") ?: "soon"

        setContent {
            CoughTheme {
                when (screen) {
                    "history" -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF1C2951))
                            .systemBarsPadding()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HistoryItem(sample("dry", "mild", "routine"), onClick = {})
                        HistoryItem(sample("wet", "moderate", "soon"), onClick = {})
                        HistoryItem(sample("productive", "severe", "urgent"), onClick = {})
                        HistoryItem(sample("barking", "unknown", "soon"), onClick = {})
                        HistoryItem(sample("whooping", "moderate", "soon"), onClick = {})
                        HistoryItem(sample("unknown", "mild", "routine"), onClick = {})
                        HistoryItem(sample("none", "mild", "routine"), onClick = {})
                        // A value the app does not know is shown as received.
                        HistoryItem(sample("croupy", "extreme", "routine"), onClick = {})
                    }
                    "strings" -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF1C2951))
                            .systemBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (n in listOf(1, 2, 5, 11, 21, 22, 25, 101)) {
                            Line(pluralStringResource(R.plurals.analyses_recorded, n, n))
                        }
                        Line(stringResource(R.string.error_mic_permission))
                        Line(stringResource(R.string.error_start_recording, "x"))
                        Line(stringResource(R.string.error_stop_recording, "x"))
                        Line(stringResource(R.string.error_parse_analysis, "x"))
                        Line(stringResource(R.string.error_analysis_failed, "x"))
                        Line(stringResource(R.string.error_analyze, "x"))
                        Line(stringResource(R.string.error_missing_results))
                        Line(stringResource(R.string.error_missing_insights))
                        Line(stringResource(R.string.recording_time, String.format("%.1f", 3.5f)))
                        Line(stringResource(R.string.analyzing))
                        Line(stringResource(R.string.loading))
                        Line("language=[" + stringResource(R.string.ai_language_code) + "]")
                    }
                    else -> CoughAnalysisResultView(
                        result = sample(type, severity, urgency),
                        onClose = { finish() }
                    )
                }
            }
        }
    }

    private fun sample(type: String, severity: String, urgency: String) = CoughAnalysisResult(
        analysisId = "debug-sample",
        timestamp = 1764500000000.0,
        coughType = type,
        severity = severity,
        characteristics = listOf("Short bursts", "Harsh tone", "Repetitive"),
        potentialCauses = listOf(
            PotentialCause(
                condition = "Upper airway irritation",
                likelihood = "medium",
                description = "Sound features of this kind are sometimes discussed alongside irritation of the upper airway."
            ),
            PotentialCause(
                condition = "Common cold",
                likelihood = "low",
                description = "May be associated with a recent cold."
            ),
            PotentialCause(
                condition = "Other",
                likelihood = "high",
                description = "Sample text."
            )
        ),
        managementApproaches = listOf("Staying hydrated", "Resting the voice"),
        urgency = urgency,
        confidence = 0.92,
        soundPattern = "Short repeated bursts",
        frequency = "3 coughs in 6 seconds",
        duration = "6.2 seconds",
        additionalNotes = listOf("Recording quality was good.", "Background noise was low.")
    )
}

@androidx.compose.runtime.Composable
private fun Line(text: String) {
    Text(text = text, color = Color.White, fontSize = 15.sp)
}
