package com.example.data

import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

enum class BudgetLimitStatus {
    SAFE,
    WARNING,
    EXCEEDED
}

data class CategoryBudgetProgress(
    val categoryName: String,
    val spentAmount: Double,
    val limitAmount: Double,
    val ratio: Float,
    val pct: Int,
    val remainingAmount: Double,
    val status: BudgetLimitStatus
)

object CategoryBudgetEvaluator {
    private val trLocale = Locale("tr", "TR")

    fun normalizeKey(category: String): String =
        category.trim().lowercase(trLocale)

    fun limitsToJsonString(limits: Map<String, Double>): String {
        val obj = JSONObject()
        limits.forEach { (key, value) ->
            val cleanKey = key.trim()
            if (cleanKey.isNotEmpty() && value.isFinite() && value > 0.0) {
                obj.put(cleanKey, value)
            }
        }
        return obj.toString()
    }

    fun limitsFromJsonString(raw: String?): Map<String, Double> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val result = linkedMapOf<String, Double>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next().trim()
                val v = obj.optDouble(k, 0.0)
                if (k.isNotEmpty() && v.isFinite() && v > 0.0) {
                    result[k] = v
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun evaluateCurrentMonth(
        limits: Map<String, Double>,
        transactions: List<Transaction>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<CategoryBudgetProgress> {
        if (limits.isEmpty()) return emptyList()

        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val monthStart = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        val nextMonthStart = cal.timeInMillis

        val spentByNormalizedCat = mutableMapOf<String, Double>()
        transactions.forEach { tx ->
            if (tx.type == TransactionType.EXPENSE && tx.timestamp in monthStart until nextMonthStart) {
                val norm = normalizeKey(tx.category.ifBlank { "Diğer" })
                spentByNormalizedCat[norm] = (spentByNormalizedCat[norm] ?: 0.0) + tx.amount
            }
        }

        return limits.entries
            .filter { it.key.isNotBlank() && it.value > 0.0 }
            .map { (catName, limit) ->
                val spent = spentByNormalizedCat[normalizeKey(catName)] ?: 0.0
                val rawRatio = (spent / limit).toFloat().coerceAtLeast(0f)
                val pct = ((spent / limit) * 100.0).toInt().coerceAtLeast(0)
                val status = when {
                    spent >= limit -> BudgetLimitStatus.EXCEEDED
                    spent >= limit * 0.75 -> BudgetLimitStatus.WARNING
                    else -> BudgetLimitStatus.SAFE
                }
                CategoryBudgetProgress(
                    categoryName = catName.trim(),
                    spentAmount = spent,
                    limitAmount = limit,
                    ratio = rawRatio,
                    pct = pct,
                    remainingAmount = limit - spent,
                    status = status
                )
            }
            .sortedWith(
                compareByDescending<CategoryBudgetProgress> { it.ratio }
                    .thenByDescending { it.spentAmount }
            )
    }
}
