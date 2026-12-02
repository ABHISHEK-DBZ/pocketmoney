package com.pocketpilot.domain.update

import com.pocketpilot.domain.csv.CsvImportEngine
import com.pocketpilot.domain.legal.LegalDocumentRegistry
import com.pocketpilot.domain.legal.OperatorConfig
import com.pocketpilot.domain.legal.ReleaseReadinessChecker
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UpdateAndLegalTest {

    @Test
    fun updateManagerComparesVersionsRejectsMalformedAndEnforcesMinVersion() {
        assertTrue(UpdateManager.compareVersions("0.1.0", "0.2.0")!! < 0)
        assertTrue(UpdateManager.compareVersions("0.10.0", "0.2.0")!! > 0)
        assertEquals(0, UpdateManager.compareVersions("v0.1.0", "0.1.0"))

        val offline = UpdateManager.evaluateUpdate("0.1.0", null)
        assertTrue(offline is UpdateCheckResult.NotAvailable)

        val badUrl = UpdateMetadata("0.2.0", "0.1.0", 2, "Notes", "2026-12-02", "OPTIONAL", "javascript:alert(1)")
        assertTrue(UpdateManager.evaluateUpdate("0.1.0", badUrl) is UpdateCheckResult.Error)

        val forced = UpdateMetadata("0.3.0", "0.2.0", 3, "Security fix", "2026-12-02", "OPTIONAL", "https://example.com/release")
        val res = UpdateManager.evaluateUpdate("0.1.0", forced)
        assertTrue(res is UpdateCheckResult.UpdateAvailable && res.severity == UpdateSeverity.REQUIRED)
    }

    @Test
    fun legalRegistryHasAll13DocsAndReadinessCheckerFlagsPlaceholders() {
        val docs = LegalDocumentRegistry.allDocuments()
        assertEquals(13, docs.size)
        assertTrue(LegalDocumentRegistry.dataInventory.size >= 8)

        val defaultCheck = ReleaseReadinessChecker.evaluate(OperatorConfig())
        assertFalse(defaultCheck.isReadyForPublicRelease)
        assertTrue(defaultCheck.missingFields.isNotEmpty())
    }

    @Test
    fun csvSanitizesFormulaInjectionAndRejectsOversizedPayloads() {
        assertEquals("\"'=SUM(A1:A2)\"", CsvImportEngine.sanitizeCsvCell("=SUM(A1:A2)"))
        assertEquals("\"'+1+1\"", CsvImportEngine.sanitizeCsvCell("+1+1"))
        assertEquals("\"'-100\"", CsvImportEngine.sanitizeCsvCell("-100"))
        assertEquals("\"'@CMD\"", CsvImportEngine.sanitizeCsvCell("@CMD"))
        assertEquals("\"<script>alert(1)</script>\"", CsvImportEngine.sanitizeCsvCell("<script>alert(1)</script>"))

        val oversized = "a".repeat(CsvImportEngine.MAX_CSV_CHARS + 1)
        assertFailsWith<IllegalArgumentException> {
            CsvImportEngine.parseRawCsv(oversized)
        }
    }
}
