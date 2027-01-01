package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.LoanFormulaConfig
import com.example.domain.LoanProgram
import com.example.domain.PensionType
import com.example.domain.ProductTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun loanFormulaConfig_jsonRoundTripPreservesCustomValues() {
    val custom = LoanFormulaConfig.DEFAULT
      .copy(
        maxDsrPercent = 90.0,
        ageRoundingMonths = 6,
        defaultBlockMonths = 2,
        defaultStampAmount = 60_000L,
        promoEnabled = true,
        promoRatePercent = 0.75,
        promoLabel = "Promo Akhir Tahun",
        taspenMinEntryAgeYears = 56,
        jandaRules = LoanFormulaConfig.DEFAULT_JANDA_RULES.copy(
          regular = LoanFormulaConfig.DEFAULT_JANDA_RULES.regular.copy(minEntryAgeMonths = 10)
        )
      )
      .withRate(
        isSendiri = true,
        program = LoanProgram.NEW,
        tier = ProductTier.REGULAR,
        ratePercent = 0.92
      )
    val restored = LoanFormulaConfig.fromJsonString(custom.toJsonString())
    assertEquals(90.0, restored.maxDsrPercent, 0.0001)
    assertEquals(6, restored.ageRoundingMonths)
    assertEquals(2, restored.defaultBlockMonths)
    assertEquals(60_000L, restored.defaultStampAmount)
    assertTrue(restored.promoEnabled)
    assertEquals(0.75, restored.promoRatePercent, 0.0001)
    assertEquals("Promo Akhir Tahun", restored.promoLabel)
    assertEquals(56, restored.taspenMinEntryAgeYears)
    assertEquals(10, restored.jandaRules.regular.minEntryAgeMonths)
    assertEquals(0.92, restored.resolveRatePercent(PensionType.SENDIRI, LoanProgram.NEW, ProductTier.REGULAR)!!, 0.0001)
    assertNull(restored.resolveRatePercent(PensionType.SENDIRI, LoanProgram.MIKRO, ProductTier.PLATINUM_PLUS))
  }

  @Test
  fun loanFormulaConfig_migratesLegacySchemaV1ToOfficialV2Defaults() {
    val legacyJson = """{"maxDsrPercent":95,"promoEnabled":true,"promoRatePercent":0.79,"promoLabel":"Promo Lama","jandaRules":{"regular":{"minEntry":39,"minEntryMonths":9,"maxEntry":73,"targetAge":80,"bufferMonths":3,"maxTenor":180}}}"""
    val migrated = LoanFormulaConfig.fromJsonString(legacyJson)
    assertEquals(45, migrated.jandaRules.regular.minEntryAgeYears)
    assertEquals(0, migrated.jandaRules.regular.minEntryAgeMonths)
    assertEquals(90.0, migrated.platinumPlusMaxDsrPercent, 0.001)
    assertEquals(69, migrated.sendiriRules.platinum.maxTenorMonths)
    assertEquals(60, migrated.sendiriRules.platinumPlus.maxTenorMonths)
    assertEquals(180, migrated.dudaRules.regular.maxTenorMonths)
    assertEquals(1.15, migrated.resolveRatePercent(PensionType.SENDIRI, LoanProgram.NEW, ProductTier.PLATINUM)!!, 0.0001)
    assertEquals(1.00, migrated.resolveRatePercent(PensionType.JANDA, LoanProgram.NEW, ProductTier.REGULAR)!!, 0.0001)
    assertTrue(migrated.promoEnabled)
    assertEquals(0.79, migrated.promoRatePercent, 0.0001)
  }
}

