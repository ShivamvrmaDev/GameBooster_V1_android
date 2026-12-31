package com.shivam.gamebooster

import com.shivam.gamebooster.domain.model.DeviceSnapshot
import com.shivam.gamebooster.domain.model.FingerStyle
import com.shivam.gamebooster.domain.model.PlayStyle
import com.shivam.gamebooster.domain.usecase.GamingScoreCalculator
import com.shivam.gamebooster.domain.usecase.PingStats
import com.shivam.gamebooster.domain.usecase.ReadyScoreCalculator
import com.shivam.gamebooster.domain.usecase.SensitivityGenerator
import com.shivam.gamebooster.domain.usecase.StylishName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainLogicTest {

    private fun goodDevice() = DeviceSnapshot(
        model = "Test Phone",
        manufacturer = "Test",
        soc = "Test Chip",
        totalRamMb = 8192,
        usedRamMb = 3000,
        batteryPercent = 90,
        batteryTempC = 32f,
        isCharging = false,
        storageFreeGb = 50f,
        storageTotalGb = 128f,
        refreshRateHz = 120f,
        networkType = "Wi-Fi",
        isOnline = true
    )

    // ---- ReadyScoreCalculator ----

    @Test
    fun readyScore_goodDevice_scoresHigh() {
        val result = ReadyScoreCalculator.calculate(goodDevice(), pingMs = 30)
        assertEquals(100, result.score)
        assertTrue(result.reasons.isNotEmpty())
        assertTrue(result.warnings.isEmpty())
    }

    @Test
    fun readyScore_overheatingAndLowBattery_scoresLow() {
        val bad = goodDevice().copy(
            batteryPercent = 10,
            batteryTempC = 47f,
            usedRamMb = 7800,
            storageFreeGb = 0.5f
        )
        val result = ReadyScoreCalculator.calculate(bad, pingMs = 200)
        val good = ReadyScoreCalculator.calculate(goodDevice(), pingMs = 30)
        assertTrue("score ${result.score} should be low", result.score <= 20)
        assertTrue(result.score < good.score)
        assertTrue(result.warnings.any { it.contains("overheating", ignoreCase = true) })
        assertTrue(result.warnings.any { it.contains("Battery is very low") })
    }

    @Test
    fun readyScore_offline_warnsAndDeducts() {
        val offline = goodDevice().copy(isOnline = false)
        val result = ReadyScoreCalculator.calculate(offline, pingMs = -1)
        assertTrue(result.warnings.any { it.contains("No internet") })
        assertEquals(80, result.score)
    }

    @Test
    fun readyScore_alwaysWithinRange() {
        val worst = goodDevice().copy(
            batteryPercent = 0,
            batteryTempC = 60f,
            usedRamMb = 8192,
            storageFreeGb = 0f,
            isOnline = false
        )
        val result = ReadyScoreCalculator.calculate(worst, pingMs = 999)
        assertTrue(result.score in 5..100)
    }

    // ---- SensitivityGenerator ----

    private fun sensitivity(
        finger: FingerStyle = FingerStyle.FOUR,
        gyroOn: Boolean = true,
        playStyle: PlayStyle = PlayStyle.BALANCED,
        gameName: String = "BGMI"
    ) = SensitivityGenerator.generate(
        gameName = gameName,
        finger = finger,
        gyroOn = gyroOn,
        playStyle = playStyle,
        refreshRateHz = 90f,
        totalRamMb = 8192,
        id = "test-id",
        createdAt = 1234L
    )

    @Test
    fun sensitivity_clawCameraHigherThanTwoFinger() {
        val claw = sensitivity(finger = FingerStyle.CLAW)
        val two = sensitivity(finger = FingerStyle.TWO)
        assertTrue(claw.camera > two.camera)
        assertTrue(claw.ads > two.ads)
    }

    @Test
    fun sensitivity_sniperLowerThanRush() {
        val sniper = sensitivity(playStyle = PlayStyle.SNIPER)
        val rush = sensitivity(playStyle = PlayStyle.RUSH)
        assertTrue(sniper.camera < rush.camera)
        assertTrue(sniper.ads < rush.ads)
    }

    @Test
    fun sensitivity_gyroOffIsZero() {
        val profile = sensitivity(gyroOn = false)
        assertEquals(0, profile.gyro)
        // Even with claw + sniper adjustments, gyro off must stay 0.
        val clawSniper = sensitivity(
            finger = FingerStyle.CLAW,
            gyroOn = false,
            playStyle = PlayStyle.SNIPER
        )
        assertEquals(0, clawSniper.gyro)
    }

    @Test
    fun sensitivity_encodeDecodeRoundTrip() {
        val original = sensitivity(finger = FingerStyle.CLAW, playStyle = PlayStyle.RUSH)
        val code = SensitivityGenerator.encode(original)
        assertTrue(code.startsWith("GB1-"))

        val decoded = SensitivityGenerator.decode(code, id = "imported-id", createdAt = 9999L)
        assertNotNull(decoded)
        decoded!!
        assertEquals(original.gameName, decoded.gameName)
        assertEquals(original.fingerStyle, decoded.fingerStyle)
        assertEquals(original.gyroOn, decoded.gyroOn)
        assertEquals(original.playStyle, decoded.playStyle)
        assertEquals(original.camera, decoded.camera)
        assertEquals(original.ads, decoded.ads)
        assertEquals(original.gyro, decoded.gyro)
    }

    @Test
    fun sensitivity_invalidCodeReturnsNull() {
        assertNull(SensitivityGenerator.decode("hello", "id", 0L))
        assertNull(SensitivityGenerator.decode("", "id", 0L))
        assertNull(SensitivityGenerator.decode("GB1-ZZZZ-00", "id", 0L))
        assertNull(SensitivityGenerator.decode("GB2-ABCD-00", "id", 0L))
    }

    @Test
    fun sensitivity_tamperedChecksumReturnsNull() {
        val code = SensitivityGenerator.encode(sensitivity())
        val lastChar = code.last()
        val replacement = if (lastChar == '0') '1' else '0'
        val tampered = code.dropLast(1) + replacement
        assertNull(SensitivityGenerator.decode(tampered, "id", 0L))
    }

    // ---- PingStats ----

    @Test
    fun pingStats_averageJitterAndLoss() {
        val result = PingStats.fromSamples(
            samples = listOf(20, 30, 40),
            attempts = 4,
            networkType = "Wi-Fi",
            timestamp = 1000L
        )
        assertEquals(30, result.avgMs)
        assertEquals(20, result.minMs)
        assertEquals(40, result.maxMs)
        assertEquals(10, result.jitterMs)
        assertEquals(25, result.packetLossPercent)
    }

    @Test
    fun pingStats_jitterFromSwings() {
        val result = PingStats.fromSamples(listOf(10, 50), attempts = 2, "4G", 0L)
        assertEquals(30, result.avgMs)
        assertEquals(40, result.jitterMs)
        assertEquals(0, result.packetLossPercent)
    }

    @Test
    fun pingStats_singleSampleHasNoJitter() {
        val result = PingStats.fromSamples(listOf(42), attempts = 1, "Wi-Fi", 0L)
        assertEquals(42, result.avgMs)
        assertEquals(0, result.jitterMs)
        assertEquals(0, result.packetLossPercent)
    }

    @Test
    fun pingStats_emptySamplesMeansNoConnection() {
        val result = PingStats.fromSamples(emptyList(), attempts = 8, "Wi-Fi", 0L)
        assertEquals(-1, result.avgMs)
        assertEquals(100, result.packetLossPercent)
        assertTrue(result.samples.isEmpty())
        assertEquals("No connection", result.verdict)
    }

    // ---- GamingScoreCalculator ----

    @Test
    fun gamingScore_highEndBeatsLowEnd() {
        val highEnd = goodDevice().copy(
            totalRamMb = 16384,
            refreshRateHz = 144f,
            storageFreeGb = 100f,
            batteryTempC = 30f
        )
        val lowEnd = goodDevice().copy(
            totalRamMb = 2048,
            usedRamMb = 1800,
            refreshRateHz = 60f,
            storageFreeGb = 1f,
            batteryTempC = 47f
        )
        val high = GamingScoreCalculator.calculate(highEnd, pingMs = 20)
        val low = GamingScoreCalculator.calculate(lowEnd, pingMs = 250)
        assertTrue(high.scoreOutOf10 > low.scoreOutOf10)
        assertTrue(high.scoreOutOf10 >= 9f)
        assertTrue(low.scoreOutOf10 <= 4f)
    }

    @Test
    fun gamingScore_alwaysWithinZeroToTen() {
        val devices = listOf(
            goodDevice(),
            goodDevice().copy(totalRamMb = 0, refreshRateHz = 60f, storageFreeGb = 0f, batteryTempC = -1f),
            goodDevice().copy(totalRamMb = 24576, refreshRateHz = 165f, storageFreeGb = 500f, batteryTempC = 25f)
        )
        devices.forEach { device ->
            listOf(-1, 10, 80, 500).forEach { ping ->
                val result = GamingScoreCalculator.calculate(device, ping)
                assertTrue(result.scoreOutOf10 in 0f..10f)
                assertTrue(result.breakdown.isNotEmpty())
                assertTrue(result.breakdown.values.all { it in 0f..10f })
                assertTrue(result.verdict.isNotBlank())
            }
        }
    }

    // ---- StylishName ----

    @Test
    fun stylishName_stylesAreNonEmpty() {
        val styles = StylishName.styles("Shadow", clanTag = "")
        assertTrue(styles.size >= 10)
        styles.forEach { (styleName, value) ->
            assertTrue("style $styleName name blank", styleName.isNotBlank())
            assertTrue("style $styleName value blank", value.isNotBlank())
        }
    }

    @Test
    fun stylishName_clanTagPrefixApplied() {
        val styles = StylishName.styles("Shadow", clanTag = "ABC")
        styles.forEach { (_, value) ->
            assertTrue("'$value' should contain clan prefix", value.contains("ABC・"))
        }
    }

    @Test
    fun stylishName_decoratedContainsName() {
        val styles = StylishName.styles("Shadow", clanTag = "")
        val decorated = styles.first { it.first == "Decorated" }.second
        assertTrue(decorated.contains("Shadow"))
        assertTrue(!decorated.contains("・"))
    }

    @Test
    fun stylishName_blankNameFallsBackToPlayer() {
        val styles = StylishName.styles("   ", clanTag = "")
        val decorated = styles.first { it.first == "Decorated" }.second
        assertTrue(decorated.contains("Player"))
    }
}
