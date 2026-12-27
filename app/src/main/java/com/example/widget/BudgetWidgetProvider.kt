package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.data.BankRate
import com.example.data.GoldPrice
import com.example.data.MarketDataFetcher
import com.example.data.PreferenceManager
import com.example.data.TransactionType
import com.example.util.FormatUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class BudgetWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val prefManager = PreferenceManager(context.applicationContext)
                    val gold = MarketDataFetcher.fetchSivasGold()
                    val yk = MarketDataFetcher.fetchYapiKrediRates()
                    val summary = buildMarketSummaryLine(gold, yk)
                    if (summary.isNotBlank()) {
                        prefManager.widgetMarketSummary = summary
                        prefManager.widgetMarketUpdatedAt =
                            SimpleDateFormat("HH:mm", Locale("tr", "TR")).format(Date())
                    }
                    val manager = AppWidgetManager.getInstance(context)
                    val ids = manager.getAppWidgetIds(
                        ComponentName(context, BudgetWidgetProvider::class.java)
                    )
                    if (ids.isNotEmpty()) {
                        updateWidgetsSync(context, manager, ids)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                updateWidgetsSync(context, appWidgetManager, appWidgetIds)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun updateWidgetsSync(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val appContext = context.applicationContext
        val prefManager = PreferenceManager(appContext)
        val transactions = AppDatabase.getDatabase(appContext)
            .transactionDao()
            .getAllTransactionsSync()

        val trLocale = Locale("tr", "TR")
        val monthName = SimpleDateFormat("MMMM", trLocale).format(Date()).uppercase(trLocale)
        val shortDateFormat = SimpleDateFormat("d MMM", trLocale)
        val currencyFormat = FormatUtil.getCurrencyFormat().apply {
            maximumFractionDigits = 0
        }

        val now = Calendar.getInstance()
        val todayStart = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val monthStart = (now.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val monthEnd = (now.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

        val thisMonthTxs = transactions.filter { it.timestamp in monthStart..monthEnd }
        val pastUnpaidTxs = transactions.filter {
            it.timestamp < monthStart && it.type == TransactionType.EXPENSE && !it.isPaid
        }

        val cmIncome = thisMonthTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val cmExpense = thisMonthTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount } +
            pastUnpaidTxs.sumOf { it.amount }
        val cmSaving = thisMonthTxs.filter { it.type == TransactionType.SAVING }.sumOf { it.amount }
        val cmBalance = cmIncome - cmExpense - cmSaving

        val unpaidExpenses = transactions
            .filter { it.type == TransactionType.EXPENSE && !it.isPaid }
            .sortedBy { it.timestamp }
        val nextBill = unpaidExpenses.firstOrNull { it.timestamp >= todayStart }
            ?: unpaidExpenses.firstOrNull()

        val cachedMarket = prefManager.widgetMarketSummary
        val marketUpdatedAt = prefManager.widgetMarketUpdatedAt

        val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            appContext,
            1001,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val addTxIntent = Intent(appContext, MainActivity::class.java).apply {
            action = ACTION_OPEN_ADD_TRANSACTION
            putExtra(EXTRA_OPEN_ADD_TRANSACTION, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val addTxPendingIntent = PendingIntent.getActivity(
            appContext,
            1002,
            addTxIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val refreshIntent = Intent(appContext, BudgetWidgetProvider::class.java).apply {
            action = ACTION_REFRESH_WIDGET
        }
        val refreshPendingIntent = PendingIntent.getBroadcast(
            appContext,
            1003,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val mintColor = ContextCompat.getColor(appContext, R.color.widget_mint)
        val coralColor = ContextCompat.getColor(appContext, R.color.widget_coral)
        val mutedColor = ContextCompat.getColor(appContext, R.color.widget_muted)

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(appContext.packageName, R.layout.budget_widget).apply {
                setTextViewText(R.id.widget_header_title, "BÜTÇE TAKİP · $monthName")

                val prefix = if (cmBalance > 0.0) "+" else ""
                setTextViewText(R.id.widget_balance_value, "$prefix${currencyFormat.format(cmBalance)}")
                setTextColor(R.id.widget_balance_value, if (cmBalance >= 0.0) mintColor else coralColor)
                setTextViewText(
                    R.id.widget_cashflow_sub,
                    "Gelir ${currencyFormat.format(cmIncome)} · Gider ${currencyFormat.format(cmExpense)}"
                )

                if (nextBill != null) {
                    setTextViewText(R.id.widget_next_bill_title, nextBill.title)
                    val dateLabel = shortDateFormat.format(Date(nextBill.timestamp))
                    val overdueTag = if (nextBill.timestamp < todayStart) " (Gecikti)" else ""
                    setTextViewText(
                        R.id.widget_next_bill_meta,
                        "${currencyFormat.format(nextBill.amount)} · $dateLabel$overdueTag"
                    )
                    setTextColor(R.id.widget_next_bill_meta, coralColor)
                } else {
                    setTextViewText(R.id.widget_next_bill_title, "Bekleyen fatura yok")
                    setTextViewText(R.id.widget_next_bill_meta, "Ödemeler güncel")
                    setTextColor(R.id.widget_next_bill_meta, mintColor)
                }

                setTextViewText(
                    R.id.widget_market_summary,
                    cachedMarket.ifBlank { "Piyasa özeti için yenile butonuna dokunun" }
                )
                setTextViewText(
                    R.id.widget_market_time,
                    marketUpdatedAt
                )
                setTextColor(R.id.widget_market_time, mutedColor)

                setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent)
                setOnClickPendingIntent(R.id.widget_add_btn, addTxPendingIntent)
                setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPendingIntent)
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_WIDGET"
        const val ACTION_OPEN_ADD_TRANSACTION = "com.example.widget.ACTION_OPEN_ADD_TRANSACTION"
        const val EXTRA_OPEN_ADD_TRANSACTION = "extra_open_add_transaction"

        fun requestUpdate(context: Context) {
            try {
                val appContext = context.applicationContext
                val manager = AppWidgetManager.getInstance(appContext)
                val ids = manager.getAppWidgetIds(
                    ComponentName(appContext, BudgetWidgetProvider::class.java)
                )
                if (ids.isNotEmpty()) {
                    val intent = Intent(appContext, BudgetWidgetProvider::class.java).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    }
                    appContext.sendBroadcast(intent)
                }
            } catch (_: Exception) {
                // Widget manager unavailable on unsupported contexts
            }
        }

        fun buildMarketSummaryLine(
            goldPrices: List<GoldPrice>,
            yapiKrediRates: List<BankRate>,
            ziraatRates: List<BankRate> = emptyList()
        ): String {
            val parts = mutableListOf<String>()
            val gram = goldPrices.firstOrNull {
                it.name.contains("24 AYAR", ignoreCase = true)
            } ?: goldPrices.firstOrNull {
                it.name.contains("GRAM", ignoreCase = true)
            }
            if (gram != null && gram.sell.isNotBlank() && gram.sell != "-") {
                parts.add("Gram ${gram.sell} ₺")
            }

            val usd = yapiKrediRates.firstOrNull { it.code.equals("USD", ignoreCase = true) }
                ?: ziraatRates.firstOrNull { it.code.equals("USD", ignoreCase = true) }
            if (usd != null && usd.sell.isNotBlank() && usd.sell != "0,00") {
                parts.add("USD ${usd.sell} ₺")
            }

            val eur = yapiKrediRates.firstOrNull { it.code.equals("EUR", ignoreCase = true) }
                ?: ziraatRates.firstOrNull { it.code.equals("EUR", ignoreCase = true) }
            if (eur != null && eur.sell.isNotBlank() && eur.sell != "0,00") {
                parts.add("EUR ${eur.sell} ₺")
            }

            return parts.joinToString(" · ")
        }
    }
}
