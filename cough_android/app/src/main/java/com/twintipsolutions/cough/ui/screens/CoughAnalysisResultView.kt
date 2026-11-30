package com.twintipsolutions.cough.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.compose.ui.res.stringResource
import com.twintipsolutions.cough.R
import com.twintipsolutions.cough.ui.coughTypeLabel
import com.twintipsolutions.cough.ui.likelihoodLabel
import com.twintipsolutions.cough.ui.severityLabel
import com.twintipsolutions.cough.ui.urgencyLabel
import com.twintipsolutions.cough.ui.wrappingHeadingLineHeight
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.twintipsolutions.cough.domain.model.CoughAnalysisResult
import com.twintipsolutions.cough.domain.model.CoughTimestamp
import com.twintipsolutions.cough.domain.model.PotentialCause
import com.twintipsolutions.cough.ui.components.AnimatedGradientBackground
import com.twintipsolutions.cough.ui.components.GlassmorphicCard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun CoughAnalysisResultView(
    result: CoughAnalysisResult,
    onClose: () -> Unit
) {
    var showReportDialog by remember { mutableStateOf(false) }
    var reportText by remember { mutableStateOf("") }
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A1928))
    ) {
        AnimatedGradientBackground(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(60.dp))
            Spacer(modifier = Modifier.height(48.dp))

            // Header icon
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(
                        if (result.coughType == "none") Color(0xFFFF9800) else Color(0xFF4CAF50)
                    )
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (result.coughType == "none") Icons.Default.Warning
                    else Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    tint = Color.White
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = if (result.coughType == "none") stringResource(R.string.no_cough_detected) else stringResource(R.string.analysis_complete),
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                lineHeight = wrappingHeadingLineHeight(38.sp)
            )

            Text(
                text = formatTimestamp(result.timestamp, stringResource(R.string.date_pattern_day)),
                modifier = Modifier.padding(top = 8.dp),
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 16.sp
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Main results card
            GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                if (result.coughType != "none") {
                    // Type and Severity
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ResultCard(
                            title = stringResource(R.string.label_type),
                            value = coughTypeLabel(result.coughType).replaceFirstChar { it.titlecase() },
                            icon = Icons.Default.GraphicEq,
                            color = Color(0xFF2196F3),
                            modifier = Modifier.weight(1f)
                        )
                        ResultCard(
                            title = stringResource(R.string.label_severity),
                            value = severityLabel(result.severity).replaceFirstChar { it.titlecase() },
                            icon = Icons.Default.Info,
                            color = result.severityColor,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Urgency + Confidence
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = result.urgencyColor,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        // Takes the space left of the confidence text, so a long
                        // translated value wraps instead of running into it.
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.label_medical_attention),
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 12.sp
                            )
                            Text(
                                text = urgencyLabel(result.urgency).replaceFirstChar { it.titlecase() },
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.confidence_percent, (result.confidence * 100).toInt()),
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 12.sp
                        )
                    }
                } else {
                    // No cough detected message
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.no_cough_message),
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.no_cough_hint),
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Characteristics
            if (result.characteristics.isNotEmpty() && result.coughType != "none") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.section_characteristics),
                        modifier = Modifier.padding(bottom = 12.dp),
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (row in result.characteristics.chunked(2)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                for (chip in row) {
                                    CharacteristicChip(
                                        text = chip,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (row.size == 1) {
                                    Box(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Potential Causes
            if (result.potentialCauses.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.section_potential_causes),
                        modifier = Modifier.padding(bottom = 12.dp),
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    for (cause in result.potentialCauses) {
                        PotentialCauseCard(cause = cause)
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Management Approaches
            if (result.managementApproaches.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.section_management),
                        modifier = Modifier.padding(bottom = 12.dp),
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    for (approach in result.managementApproaches) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier
                                    .size(16.dp)
                                    .padding(top = 2.dp)
                            )
                            Text(
                                text = approach,
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 15.sp
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.management_disclaimer),
                        modifier = Modifier.padding(top = 8.dp),
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        fontStyle = FontStyle.Italic
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Sound Analysis
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.section_sound_analysis),
                    modifier = Modifier.padding(bottom = 12.dp),
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                SoundAnalysisRow(label = stringResource(R.string.label_pattern), value = result.soundPattern)
                SoundAnalysisRow(label = stringResource(R.string.label_frequency), value = result.frequency)
                SoundAnalysisRow(label = stringResource(R.string.label_duration), value = result.duration)
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Additional Notes
            if (result.additionalNotes.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.section_additional_notes),
                        modifier = Modifier.padding(bottom = 12.dp),
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    for (note in result.additionalNotes) {
                        Text(
                            text = "• $note",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 15.sp,
                            modifier = Modifier.padding(vertical = 2.dp),
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Disclaimer
            Text(
                text = stringResource(R.string.result_disclaimer),
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Medical References
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.section_medical_references),
                    modifier = Modifier.padding(bottom = 12.dp),
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                    MedicalReferenceItem(stringResource(R.string.ref_medlineplus)) {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://medlineplus.gov/")))
                    }
                    MedicalReferenceItem(stringResource(R.string.ref_cdc)) {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.cdc.gov/")))
                    }
                    MedicalReferenceItem(stringResource(R.string.ref_ncbi)) {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.ncbi.nlm.nih.gov/")))
                    }
                    MedicalReferenceItem(stringResource(R.string.ref_nhs)) {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.nhs.uk/")))
                    }
                    MedicalReferenceItem(stringResource(R.string.ref_who)) {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.who.int/")))
                    }
                }
                Text(
                    text = stringResource(R.string.references_note),
                    modifier = Modifier.padding(top = 8.dp),
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 11.sp,
                    fontStyle = FontStyle.Italic,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Report Button
            TextButton(
                onClick = { showReportDialog = true },
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = Color.Red.copy(alpha = 0.8f),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.report_button),
                    color = Color.Red.copy(alpha = 0.8f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.navigationBarsPadding())
        }

        // Close button overlay
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .statusBarsPadding()
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.close),
                tint = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.size(30.dp)
            )
        }
    }

    // Report dialog
    if (showReportDialog) {
        ReportDialog(
            reportText = reportText,
            onReportTextChange = { reportText = it },
            onDismiss = { showReportDialog = false },
            onSubmit = {
                submitReport(result.analysisId, reportText, result)
                reportText = ""
                showReportDialog = false
            }
        )
    }
}

@Composable
private fun ResultCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CharacteristicChip(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun PotentialCauseCard(cause: PotentialCause) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(cause.likelihoodColor)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = cause.condition,
                modifier = Modifier.weight(1f, fill = false),
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.likelihood_in_parentheses, likelihoodLabel(cause.likelihood)),
                color = cause.likelihoodColor,
                fontSize = 14.sp
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = cause.description,
            modifier = Modifier.padding(start = 20.dp),
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
    }
}

@Composable
private fun SoundAnalysisRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 16.sp
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            color = Color.White,
            fontSize = 16.sp,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun MedicalReferenceItem(text: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Link,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = Color.White.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = text,
                    color = Color.White,
                    fontSize = 16.sp
                )
            }
            Icon(
                imageVector = Icons.Default.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = Color.White.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
private fun ReportDialog(
    reportText: String,
    onReportTextChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.report_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.report_prompt),
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = reportText,
                    onValueChange = { if (it.length <= 500) onReportTextChange(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp),
                    placeholder = { Text(stringResource(R.string.report_placeholder)) },
                    maxLines = 6
                )
                Text(
                    text = "${reportText.length}/500",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    color = Color.Gray,
                    fontSize = 12.sp,
                    textAlign = TextAlign.End
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onSubmit,
                enabled = reportText.trim().isNotEmpty()
            ) {
                Text(stringResource(R.string.report_submit))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

private fun submitReport(
    analysisId: String,
    reportText: String,
    result: CoughAnalysisResult
) {
    CoroutineScope(Dispatchers.IO).launch {
        try {
            val user = Firebase.auth.currentUser ?: return@launch
            val reportData = hashMapOf<String, Any>(
                "reportedBy" to user.uid,
                "reportedAt" to FieldValue.serverTimestamp(),
                "reason" to reportText.trim(),
                "analysisId" to analysisId,
                "analysisData" to hashMapOf(
                    "coughType" to result.coughType,
                    "severity" to result.severity,
                    "timestamp" to result.timestamp,
                    "confidence" to result.confidence
                ),
                "status" to "pending"
            )
            user.email?.let { reportData["reporterEmail"] = it }

            Firebase.firestore.collection("reports").add(reportData)
                .addOnSuccessListener {
                    Log.d("CoughAnalysisResult", "Report submitted successfully")
                    Firebase.analytics.logEvent("harmful_content_reported", Bundle().apply {
                        putString("analysis_id", analysisId)
                    })
                }
                .addOnFailureListener { e ->
                    Log.e("CoughAnalysisResult", "Error submitting report", e)
                }
        } catch (e: Exception) {
            Log.e("CoughAnalysisResult", "Error submitting report", e)
        }
    }
}

private fun formatTimestamp(timestamp: Double, pattern: String): String {
    val date = Date(CoughTimestamp.toEpochMillis(timestamp))
    return SimpleDateFormat(pattern, Locale.getDefault()).format(date)
}
