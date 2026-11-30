package com.twintipsolutions.cough.ui

import com.twintipsolutions.cough.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AnalysisLabelsTest {
    @Test
    fun everyBackendValueHasDisplayText() {
        for (v in listOf("dry", "wet", "productive", "barking", "whooping", "unknown", "none")) {
            assertNotNull(v, AnalysisLabels.coughTypeRes(v))
        }
        for (v in listOf("mild", "moderate", "severe", "unknown", "none")) {
            assertNotNull(v, AnalysisLabels.severityRes(v))
        }
        for (v in listOf("low", "medium", "high")) {
            assertNotNull(v, AnalysisLabels.likelihoodRes(v))
        }
        for (v in listOf("routine", "soon", "urgent", "none")) {
            assertNotNull(v, AnalysisLabels.urgencyRes(v))
        }
    }

    @Test
    fun valuesMapToTheMatchingText() {
        assertEquals(R.string.cough_type_whooping, AnalysisLabels.coughTypeRes("whooping"))
        assertEquals(R.string.severity_severe, AnalysisLabels.severityRes("severe"))
        assertEquals(R.string.likelihood_medium, AnalysisLabels.likelihoodRes("medium"))
        assertEquals(R.string.urgency_urgent, AnalysisLabels.urgencyRes("urgent"))
    }

    @Test
    fun unknownValuesAreShownAsReceived() {
        assertNull(AnalysisLabels.coughTypeRes("croupy"))
        assertNull(AnalysisLabels.coughTypeRes("Dry"))
        assertNull(AnalysisLabels.severityRes(""))
        assertNull(AnalysisLabels.likelihoodRes("very high"))
        assertNull(AnalysisLabels.urgencyRes("emergency"))
    }
}
