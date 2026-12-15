package com.example.data

import org.json.JSONObject
import org.jsoup.Jsoup
import java.util.Locale

data class LiveMarketSnapshot(
    val goldPrices: List<GoldPrice> = emptyList(),
    val yapiKrediRates: List<BankRate> = emptyList(),
    val ziraatRates: List<BankRate> = emptyList()
)

/**
 * Shared live market fetcher used by both BudgetViewModel (UI) and MarketAlertWorker (background).
 */
object MarketDataFetcher {

    fun fetchSivasGold(): List<GoldPrice> {
        val prices = mutableListOf<GoldPrice>()
        try {
            val doc = Jsoup.connect("https://www.sivaskuyumder.org.tr/")
                .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/114.0.0.0 Safari/537.36")
                .timeout(6000)
                .get()
            val text = doc.body().text()

            Regex("22 Ayar Bile\\s+([\\d,.]+)\\s+([\\d,.]+)").find(text)?.let {
                prices.add(GoldPrice("22 AYAR BİLEZİK", it.groupValues[1], it.groupValues[2]))
            }
            Regex("14 Ayar 1 Gr\\s+([\\d,.]+)").find(text)?.let {
                prices.add(GoldPrice("14 AYAR GRAM ALTIN", "-", it.groupValues[1]))
            }
            Regex("22 Ayar 1 Gr\\s+([\\d,.]+)\\s+([\\d,.]+)").find(text)?.let {
                prices.add(GoldPrice("22 AYAR GRAM ALTIN", it.groupValues[1], it.groupValues[2]))
            }
            Regex("24 Ayar 1 Gr\\s+([\\d,.]+)\\s+([\\d,.]+)").find(text)?.let {
                prices.add(GoldPrice("24 AYAR GRAM ALTIN", it.groupValues[1], it.groupValues[2]))
            }
            Regex("Çeyrek\\s+([\\d,.]+)\\s+([\\d,.]+)\\s+([\\d,.]+)\\s+([\\d,.]+)").find(text)?.let {
                prices.add(GoldPrice("ÇEYREK (YENİ)", it.groupValues[1], it.groupValues[2]))
                prices.add(GoldPrice("ÇEYREK (ESKİ)", it.groupValues[3], it.groupValues[4]))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return prices
    }

    private const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    private const val YK_PAGE_URL = "https://www.yapikredi.com.tr/yatirimci-kosesi/doviz-kurlari"
    private const val YK_API_URL = "https://www.yapikredi.com.tr/api/exchange-rates/all"

    private fun requestYapiKrediJson(cookies: Map<String, String> = emptyMap()): String? {
        val connection = Jsoup.connect(YK_API_URL)
            .userAgent(BROWSER_USER_AGENT)
            .referrer(YK_PAGE_URL)
            .header("Accept", "application/json, text/plain, */*")
            .header("Accept-Language", "tr-TR,tr;q=0.9,en-US;q=0.8,en;q=0.7")
            .header("X-Requested-With", "XMLHttpRequest")
            .ignoreContentType(true)
            .timeout(8000)
        if (cookies.isNotEmpty()) {
            connection.cookies(cookies)
        }
        val response = connection.execute()
        return if (response.statusCode() == 200) response.body() else null
    }

    internal fun parseYapiKrediJson(rawJson: String): List<BankRate> {
        val root = JSONObject(rawJson)
        val ratesArray = root.optJSONArray("rates") ?: return emptyList()

        val byCode = linkedMapOf<String, Pair<String, String>>()
        for (i in 0 until ratesArray.length()) {
            val item = ratesArray.optJSONObject(i) ?: continue
            val code = item.optString("currency", "").trim().uppercase(Locale.ROOT)
            val buy = item.optString("buy", "").trim()
            val sell = item.optString("sell", "").trim()
            if (code.isNotEmpty() && buy.isNotEmpty() && sell.isNotEmpty()) {
                byCode[code] = formatToTwoDecimals(buy) to formatToTwoDecimals(sell)
            }
        }

        val desired = listOf(
            "USD" to "Amerikan Doları",
            "EUR" to "Euro",
            "XAU" to "Altın (gram)",
            "XAG" to "Gümüş (gram)"
        )

        val result = mutableListOf<BankRate>()
        for ((code, displayName) in desired) {
            val pair = byCode[code] ?: continue
            val buyVal = MarketPriceParser.parseDoubleOrNull(pair.first)
            val sellVal = MarketPriceParser.parseDoubleOrNull(pair.second)
            if (buyVal != null || sellVal != null) {
                result.add(BankRate(code, displayName, pair.first, pair.second))
            }
        }
        return result
    }

    fun fetchYapiKrediRates(): List<BankRate> {
        // 1) Primary: Yapı Kredi official JSON endpoint used by doviz-kurlari page
        try {
            val directBody = try {
                requestYapiKrediJson()
            } catch (_: Exception) {
                null
            }
            val parsedDirect = if (!directBody.isNullOrBlank()) parseYapiKrediJson(directBody) else emptyList()
            if (parsedDirect.isNotEmpty()) {
                return parsedDirect
            }

            // 2) Cookie-warmup retry: some CDN/WAF edges require session cookies from doviz-kurlari first
            val pageRes = Jsoup.connect(YK_PAGE_URL)
                .userAgent(BROWSER_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "tr-TR,tr;q=0.9,en-US;q=0.8,en;q=0.7")
                .timeout(8000)
                .execute()
            val cookieBody = requestYapiKrediJson(pageRes.cookies())
            val parsedWithCookies = if (!cookieBody.isNullOrBlank()) parseYapiKrediJson(cookieBody) else emptyList()
            if (parsedWithCookies.isNotEmpty()) {
                return parsedWithCookies
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 3) Fallback: TCMB XML for USD/EUR if Yapı Kredi is temporarily unreachable
        val fallbackRates = mutableListOf<BankRate>()
        try {
            val doc = Jsoup.connect("https://www.tcmb.gov.tr/kurlar/today.xml")
                .userAgent(BROWSER_USER_AGENT)
                .timeout(6000)
                .get()
            val currencies = doc.select("Currency")
            var usdBuy = ""
            var usdSell = ""
            var eurBuy = ""
            var eurSell = ""
            for (c in currencies) {
                when (c.attr("CurrencyCode")) {
                    "USD" -> {
                        usdBuy = formatToTwoDecimals(c.select("ForexBuying").text().replace(".", ","))
                        usdSell = formatToTwoDecimals(c.select("ForexSelling").text().replace(".", ","))
                    }
                    "EUR" -> {
                        eurBuy = formatToTwoDecimals(c.select("ForexBuying").text().replace(".", ","))
                        eurSell = formatToTwoDecimals(c.select("ForexSelling").text().replace(".", ","))
                    }
                }
            }
            if (usdBuy.isNotEmpty() && usdSell.isNotEmpty()) {
                fallbackRates.add(BankRate("USD", "Amerikan Doları", usdBuy, usdSell))
            }
            if (eurBuy.isNotEmpty() && eurSell.isNotEmpty()) {
                fallbackRates.add(BankRate("EUR", "Euro", eurBuy, eurSell))
            }
        } catch (_: Exception) {
            // Return empty so caller keeps any previous valid rates instead of overwriting with 0,00
        }
        return fallbackRates
    }

    fun fetchZiraatRates(): List<BankRate> {
        val rates = mutableListOf<BankRate>()
        try {
            val responseJson = Jsoup.connect("https://www.ziraatbank.com.tr/tr/_layouts/15/Ziraat/HomePage/Ajax.aspx/GetZiraatVerileri")
                .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/114.0.0.0 Safari/537.36")
                .header("X-Requested-With", "JQuery PageEvents")
                .header("Content-Type", "core/json")
                .ignoreContentType(true)
                .timeout(6000)
                .execute()
                .body()

            val obj = JSONObject(responseJson)
            val html = obj.getJSONObject("d").getJSONObject("Data").getString("Html")
            if (html.isNotEmpty()) {
                val listItems = Jsoup.parse(html).select("ul li")
                for (li in listItems) {
                    val title = li.select("h2").text().trim()
                    val spans = li.select("span")
                    if (spans.size >= 2) {
                        val buyVal = formatToTwoDecimals(spans[0].text().trim())
                        val sellVal = formatToTwoDecimals(spans[1].text().trim())
                        val (code, name) = when {
                            title.contains("DOLAR", ignoreCase = true) || title.contains("USD", ignoreCase = true) -> "USD" to "Amerikan Doları"
                            title.contains("EURO", ignoreCase = true) || title.contains("EUR", ignoreCase = true) -> "EUR" to "Euro"
                            title.contains("ALTIN", ignoreCase = true) || title.contains("XAU", ignoreCase = true) -> "XAU" to "Altın (1000)"
                            title.contains("GÜMÜŞ", ignoreCase = true) || title.contains("GUMUS", ignoreCase = true) || title.contains("XAG", ignoreCase = true) -> "XAG" to "Gümüş"
                            else -> title to title
                        }
                        rates.add(BankRate(code, name, buyVal, sellVal))
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return rates
    }

    /**
     * Fetches only the market sources referenced by the given asset keys to minimize network & battery usage.
     */
    fun fetchRequiredSources(assetKeys: Set<String>): LiveMarketSnapshot {
        val needGold = assetKeys.any { it.startsWith("gp_") }
        val needYk = assetKeys.any { it.startsWith("yk_") }
        val needZr = assetKeys.any { it.startsWith("zr_") }

        val gold = if (needGold) fetchSivasGold() else emptyList()
        val yk = if (needYk) fetchYapiKrediRates() else emptyList()
        val zr = if (needZr) fetchZiraatRates() else emptyList()

        return LiveMarketSnapshot(
            goldPrices = gold,
            yapiKrediRates = yk,
            ziraatRates = zr
        )
    }

    private fun formatToTwoDecimals(value: String): String {
        val parsed = MarketPriceParser.parseDoubleOrNull(value) ?: return value
        return String.format(Locale("tr"), "%,.2f", parsed)
    }
}
