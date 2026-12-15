package com.example.ui

import com.example.data.MarketDataFetcher
import com.example.data.MarketPriceParser
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class YKBankTest {
    @Test
    fun parseBankRates() {
        val rates = MarketDataFetcher.fetchYapiKrediRates()
        println("LIVE YAPI KREDI RATES (${rates.size}):")
        rates.forEach { println("  ${it.code} (${it.name}) -> Alış: ${it.buy} | Satış: ${it.sell}") }

        val byCode = rates.associateBy { it.code }
        listOf("USD", "EUR", "XAU", "XAG").forEach { code ->
            val rate = byCode[code]
            assertTrue("Expected non-null rate for $code", rate != null)
            val buy = MarketPriceParser.parseDoubleOrNull(rate!!.buy) ?: 0.0
            val sell = MarketPriceParser.parseDoubleOrNull(rate.sell) ?: 0.0
            assertTrue("Expected positive buy rate for $code, got ${rate.buy}", buy > 0.0)
            assertTrue("Expected positive sell rate for $code, got ${rate.sell}", sell > 0.0)
        }
    }
}
