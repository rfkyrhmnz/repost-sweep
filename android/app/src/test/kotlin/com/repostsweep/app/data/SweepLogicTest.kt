package com.repostsweep.app.data

import com.repostsweep.app.model.RepostRecord
import com.repostsweep.app.model.RepostStatus
import com.repostsweep.app.model.SweepSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SweepLogicTest {

  @Test
  fun computeRandomDelayMs_respectsBoundsAndMidpointDistribution() {
    assertEquals(0L, SweepLogic.computeRandomDelayMs(0.0f, 0.0f) { 0.5 })
    assertEquals(0L, SweepLogic.computeRandomDelayMs(-1.0f, 0.0f) { 0.5 })
    assertEquals(2500L, SweepLogic.computeRandomDelayMs(2.5f, 4.5f) { 0.0 })
    assertEquals(4500L, SweepLogic.computeRandomDelayMs(2.5f, 4.5f) { 1.0 })
    assertEquals(3500L, SweepLogic.computeRandomDelayMs(2.5f, 4.5f) { 0.5 })
    assertEquals(5000L, SweepLogic.computeRandomDelayMs(5.0f, 2.0f) { 1.0 })
  }

  @Test
  fun shouldTakeCooldown_triggersAtConfiguredInterval() {
    val settings = SweepSettings(cooldownEnabled = true, cooldownEvery = 25, cooldownSec = 12)
    assertFalse(SweepLogic.shouldTakeCooldown(0, settings))
    assertFalse(SweepLogic.shouldTakeCooldown(24, settings))
    assertTrue(SweepLogic.shouldTakeCooldown(25, settings))
    assertTrue(SweepLogic.shouldTakeCooldown(50, settings))
    assertFalse(SweepLogic.shouldTakeCooldown(25, settings.copy(cooldownEnabled = false)))
  }

  @Test
  fun estimateRemainingSeconds_andFormatDuration_produceReadableIndonesianOutput() {
    val eta = SweepLogic.estimateRemainingSeconds(
      remainingCount = 10,
      settings = SweepSettings(minDelaySec = 2.0f, maxDelaySec = 4.0f, cooldownEnabled = true, cooldownEvery = 25, cooldownSec = 12)
    )
    // avg 3.0 + 1.8 tap overhead = 4.8 * 10 = 48s
    assertEquals(48, eta)
    assertEquals("48d", SweepLogic.formatDuration(48))
    assertEquals("2m 5d", SweepLogic.formatDuration(125))
    assertEquals("1j 1m", SweepLogic.formatDuration(3660))
  }

  @Test
  fun sanitizeCsvCell_escapesQuotesCommasAndFormulaInjection() {
    assertEquals("\"hello, \"\"world\"\"\"", SweepLogic.sanitizeCsvCell("hello, \"world\""))
    assertEquals("\"'=CMD(\"\"calc\"\")\"", SweepLogic.sanitizeCsvCell("=CMD(\"calc\")"))
    assertEquals("'@creator", SweepLogic.sanitizeCsvCell("@creator"))
    assertEquals("'+123", SweepLogic.sanitizeCsvCell("+123"))
    assertEquals("line1 line2", SweepLogic.sanitizeCsvCell("line1\nline2"))
  }

  @Test
  fun buildExportCsv_andBuildExportJson_includeBomAndStructuredSummary() {
    val records = listOf(
      RepostRecord(
        id = "rp_1",
        author = "creator1",
        description = "Halo, \"TikTok\"!",
        views = "50K",
        status = RepostStatus.DELETED,
        scannedAtIso = "2027-01-01T01:00:00Z",
        deletedAtIso = "2027-01-01T01:01:00Z"
      ),
      RepostRecord(
        id = "rp_2",
        author = "@creator2",
        description = "=SUM(A1:A2)",
        views = "1.2K",
        status = RepostStatus.FAILED,
        scannedAtIso = "2027-01-01T01:00:00Z",
        errorNote = "Menu tidak muncul"
      )
    )

    val csv = SweepLogic.buildExportCsv(records)
    assertTrue(csv.startsWith("\uFEFFno,item_id,author,description"))
    assertTrue(csv.contains("\"Halo, \"\"TikTok\"\"!\""))
    assertTrue(csv.contains("'=SUM(A1:A2)"))

    val json = SweepLogic.buildExportJson("@my_tiktok", "all", records, "2027-01-01T02:00:00Z")
    assertTrue(json.contains("\"account\": \"@my_tiktok\""))
    assertTrue(json.contains("\"total\": 2"))
    assertTrue(json.contains("\"deleted\": 1"))
    assertTrue(json.contains("\"failed\": 1"))
    assertTrue(json.contains("\"author\": \"@creator1\""))
  }
}
