package com.example.data

import android.content.Context
import android.content.SharedPreferences

class PreferenceManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("cloud_sync_prefs", Context.MODE_PRIVATE)

    var userId: String
        get() = prefs.getString("user_id", "") ?: ""
        set(value) = prefs.edit().putString("user_id", value).apply()

    var userName: String
        get() = prefs.getString("user_name", "") ?: ""
        set(value) = prefs.edit().putString("user_name", value).apply()

    var profilePicUrl: String
        get() = prefs.getString("profile_pic_url", "") ?: ""
        set(value) = prefs.edit().putString("profile_pic_url", value).apply()

    var remindDueDay: Boolean
        get() = prefs.getBoolean("remind_due_day", true)
        set(value) = prefs.edit().putBoolean("remind_due_day", value).apply()

    var remindOverdue: Boolean
        get() = prefs.getBoolean("remind_overdue", true)
        set(value) = prefs.edit().putBoolean("remind_overdue", value).apply()

    var remindUpcomingDays: Int
        get() = prefs.getInt("remind_upcoming_days", 3)
        set(value) = prefs.edit().putInt("remind_upcoming_days", value).apply()

    var updateIntervalHours: Int
        get() = prefs.getInt("update_interval_hours", 3)
        set(value) = prefs.edit().putInt("update_interval_hours", value).apply()

    var darkThemeEnabled: Boolean
        get() = prefs.getBoolean("dark_theme", true)
        set(value) = prefs.edit().putBoolean("dark_theme", value).apply()

    var appThemePreset: String
        get() = prefs.getString("app_theme_preset", "CYBER_NEO") ?: "CYBER_NEO"
        set(value) = prefs.edit().putString("app_theme_preset", value).apply()

    var layoutStyle: String
        get() = prefs.getString("layout_style", "MODERN") ?: "MODERN"
        set(value) = prefs.edit().putString("layout_style", value).apply()

    var silentHoursEnabled: Boolean
        get() = prefs.getBoolean("silent_hours_enabled", true)
        set(value) = prefs.edit().putBoolean("silent_hours_enabled", value).apply()

    var silentHoursStart: String
        get() = prefs.getString("silent_hours_start", "00:00") ?: "00:00"
        set(value) = prefs.edit().putString("silent_hours_start", value).apply()

    var silentHoursEnd: String
        get() = prefs.getString("silent_hours_end", "08:00") ?: "08:00"
        set(value) = prefs.edit().putString("silent_hours_end", value).apply()

    fun isInSilentHours(): Boolean {
        if (!silentHoursEnabled) return false
        val currentCal = java.util.Calendar.getInstance()
        val curHour = currentCal.get(java.util.Calendar.HOUR_OF_DAY)
        val curMin = currentCal.get(java.util.Calendar.MINUTE)
        val curTotal = curHour * 60 + curMin

        val startParts = silentHoursStart.split(":")
        val endParts = silentHoursEnd.split(":")
        if (startParts.size < 2 || endParts.size < 2) return false

        val startHour = startParts[0].toIntOrNull() ?: 0
        val startMin = startParts[1].toIntOrNull() ?: 0
        val startTotal = startHour * 60 + startMin

        val endHour = endParts[0].toIntOrNull() ?: 8
        val endMin = endParts[1].toIntOrNull() ?: 0
        val endTotal = endHour * 60 + endMin

        return if (startTotal <= endTotal) {
            curTotal in startTotal..endTotal
        } else {
            curTotal >= startTotal || curTotal <= endTotal
        }
    }

    fun getCustomPrice(category: String): Double? {
        val key = "custom_price_${category.trim().lowercase()}"
        if (!prefs.contains(key)) return null
        return prefs.getFloat(key, 0.0f).toDouble()
    }

    fun setCustomPrice(category: String, price: Double) {
        val key = "custom_price_${category.trim().lowercase()}"
        val timeKey = "custom_price_time_${category.trim().lowercase()}"
        prefs.edit()
            .putFloat(key, price.toFloat())
            .putLong(timeKey, System.currentTimeMillis())
            .apply()
    }

    fun getCustomPriceTime(category: String): Long {
        val timeKey = "custom_price_time_${category.trim().lowercase()}"
        return prefs.getLong(timeKey, 0L)
    }

    fun getMarketMatch(category: String): String? {
        val key = "market_match_${category.trim().lowercase(java.util.Locale("tr", "TR"))}"
        return prefs.getString(key, null)
    }

    fun setMarketMatch(category: String, marketSourceCode: String?) {
        val key = "market_match_${category.trim().lowercase(java.util.Locale("tr", "TR"))}"
        if (marketSourceCode == null) {
            prefs.edit().remove(key).apply()
        } else {
            prefs.edit().putString(key, marketSourceCode).apply()
        }
    }

    var marketScheduleConfig: MarketScheduleConfig
        get() = MarketScheduleConfig.fromJsonString(prefs.getString("market_schedule_config", null))
        set(value) = prefs.edit().putString("market_schedule_config", value.toJsonString()).apply()

    var marketPriceAlarms: List<MarketPriceAlarm>
        get() = MarketPriceAlarm.listFromJsonString(prefs.getString("market_price_alarms", null))
        set(value) = prefs.edit().putString("market_price_alarms", MarketPriceAlarm.listToJsonString(value)).apply()

    var lastMarketSummarySentAt: Long
        get() = prefs.getLong("last_market_summary_sent_at", 0L)
        set(value) = prefs.edit().putLong("last_market_summary_sent_at", value).apply()

    var monthlyPaymentRules: List<MonthlyExpectedPaymentRule>
        get() = MonthlyExpectedPaymentRule.listFromJsonString(prefs.getString("monthly_expected_payment_rules", null))
        set(value) = prefs.edit().putString("monthly_expected_payment_rules", MonthlyExpectedPaymentRule.listToJsonString(value)).apply()

    var remindMissingMonthlyPayments: Boolean
        get() = prefs.getBoolean("remind_missing_monthly_payments", true)
        set(value) = prefs.edit().putBoolean("remind_missing_monthly_payments", value).apply()

    var lastMissingReminderDate: String
        get() = prefs.getString("last_missing_reminder_date", "") ?: ""
        set(value) = prefs.edit().putString("last_missing_reminder_date", value).apply()

    var lastCloudSyncAt: Long
        get() = prefs.getLong("last_cloud_sync_at", 0L)
        set(value) = prefs.edit().putLong("last_cloud_sync_at", value).apply()

    val hasCustomHomeTicker: Boolean
        get() = prefs.contains("home_ticker_asset_keys")

    var homeTickerAssetKeys: List<String>
        get() {
            val raw = prefs.getString("home_ticker_asset_keys", null) ?: return DEFAULT_HOME_TICKER_KEYS
            return try {
                val arr = org.json.JSONArray(raw)
                val result = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i, "").trim()
                    if (item.isNotEmpty() && !result.contains(item)) {
                        result.add(item)
                    }
                }
                if (result.isEmpty()) DEFAULT_HOME_TICKER_KEYS else result
            } catch (_: Exception) {
                DEFAULT_HOME_TICKER_KEYS
            }
        }
        set(value) {
            val arr = org.json.JSONArray()
            value.distinct().forEach { arr.put(it) }
            prefs.edit().putString("home_ticker_asset_keys", arr.toString()).apply()
        }

    var useTestUpdateChannel: Boolean
        get() = prefs.getBoolean("use_test_update_channel", false)
        set(value) = prefs.edit().putBoolean("use_test_update_channel", value).apply()

    var categoryBudgetLimits: Map<String, Double>
        get() = CategoryBudgetEvaluator.limitsFromJsonString(prefs.getString("category_budget_limits", null))
        set(value) = prefs.edit().putString("category_budget_limits", CategoryBudgetEvaluator.limitsToJsonString(value)).apply()

    var widgetMarketSummary: String
        get() = prefs.getString("widget_market_summary", "") ?: ""
        set(value) = prefs.edit().putString("widget_market_summary", value).apply()

    var widgetMarketUpdatedAt: String
        get() = prefs.getString("widget_market_updated_at", "") ?: ""
        set(value) = prefs.edit().putString("widget_market_updated_at", value).apply()

    fun resetHomeTickerAssetKeys() {
        prefs.edit().remove("home_ticker_asset_keys").apply()
    }

    companion object {
        val DEFAULT_HOME_TICKER_KEYS: List<String> = listOf(
            "gp_24 AYAR GRAM ALTIN",
            "yk_USD",
            "yk_EUR",
            "gp_ÇEYREK (YENİ)"
        )
    }
}
