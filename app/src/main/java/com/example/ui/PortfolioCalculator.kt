package com.example.ui

import com.example.data.BankRate
import com.example.data.BesPortfolio
import com.example.data.GoldPrice
import com.example.data.PreferenceManager
import com.example.data.Transaction
import com.example.data.TransactionType

/**
 * Unified portfolio valuation snapshot shared by both Anasayfa and Birikim screens
 * so total portfolio value, BES vested value, total cost, and net return %
 * are mathematically guaranteed to match 100% across the entire app.
 */
data class PortfolioSnapshot(
    val assetSummaries: List<SavingAssetSummary>,
    val besCalculatedValues: List<Triple<BesPortfolio, Double, Double>>,
    val besTotalValue: Double,
    val besPaid: Double,
    val totalCurrentValue: Double,
    val totalPaidAll: Double,
    val totalProfitLoss: Double,
    val totalProfitLossPercent: Double
)

fun calculatePortfolioSnapshot(
    transactions: List<Transaction>,
    besPortfolios: List<BesPortfolio>,
    goldPrices: List<GoldPrice>,
    bankRates: List<BankRate>,
    ziraatRates: List<BankRate>,
    preferenceManager: PreferenceManager?
): PortfolioSnapshot {
    val savingTransactions = transactions
        .filter { it.type == TransactionType.SAVING }
        .sortedByDescending { it.timestamp }

    val assetSummaries = savingTransactions.groupBy { it.category }.map { (category, txList) ->
        val totalQuantity = txList.sumOf { it.quantity ?: 0.0 }
        val totalPaid = txList.sumOf { it.amount }
        val livePrice = resolveCurrentUnitPrice(
            category = category,
            goldPrices = goldPrices,
            bankRates = bankRates,
            preferenceManager = preferenceManager,
            ziraatRates = ziraatRates
        )
        val latestPurchasePrice = txList.maxByOrNull { it.timestamp }?.unitPrice ?: 0.0
        val currentUnitPrice = livePrice ?: latestPurchasePrice
        val currentValue = if (totalQuantity > 0.0) {
            totalQuantity * currentUnitPrice
        } else {
            totalPaid
        }
        val profitLoss = currentValue - totalPaid
        val profitLossPercent = if (totalPaid > 0.0) (profitLoss / totalPaid) * 100.0 else 0.0

        SavingAssetSummary(
            category = category,
            totalQuantity = totalQuantity,
            totalPaid = totalPaid,
            currentUnitPrice = currentUnitPrice,
            currentValue = currentValue,
            profitLoss = profitLoss,
            profitLossPercent = profitLossPercent
        )
    }.sortedByDescending { it.currentValue }

    val nowMs = System.currentTimeMillis()
    val besCalculatedValues = besPortfolios.map { bes ->
        val years = (nowMs - bes.startDate) / (1000L * 60 * 60 * 24 * 365)
        val stateVesting = if (bes.isRetired) {
            1.0
        } else {
            when {
                years < 3 -> 0.0
                years < 6 -> 0.15
                years < 10 -> 0.35
                else -> 0.60
            }
        }
        val totalVal = bes.investment +
            bes.investmentReturn +
            (bes.stateContribution + bes.stateContributionReturn) * stateVesting
        Triple(bes, totalVal, bes.investment)
    }

    val besTotalValue = besCalculatedValues.sumOf { it.second }
    val besPaid = besCalculatedValues.sumOf { it.third }
    val totalCurrentValue = assetSummaries.sumOf { it.currentValue } + besTotalValue
    val totalPaidAll = assetSummaries.sumOf { it.totalPaid } + besPaid
    val totalProfitLoss = totalCurrentValue - totalPaidAll
    val totalProfitLossPercent = if (totalPaidAll > 0.0) {
        (totalProfitLoss / totalPaidAll) * 100.0
    } else {
        0.0
    }

    return PortfolioSnapshot(
        assetSummaries = assetSummaries,
        besCalculatedValues = besCalculatedValues,
        besTotalValue = besTotalValue,
        besPaid = besPaid,
        totalCurrentValue = totalCurrentValue,
        totalPaidAll = totalPaidAll,
        totalProfitLoss = totalProfitLoss,
        totalProfitLossPercent = totalProfitLossPercent
    )
}
