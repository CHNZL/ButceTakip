package com.example.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Transaction
import com.example.data.TransactionType
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Action-Priority "Yaklaşan Ödemeler" Panel.
 * Uses a distinct tinted header band (coral for overdue, amber for upcoming, mint when all paid),
 * recessed calendar date tiles, clear urgency labels, tap-to-edit rows, and high-contrast 1-tap "Öde" buttons.
 */
@Composable
fun HomeActionBillsCard(
    upcomingBills: List<Transaction>,
    todayStartMillis: Long,
    isBalanceHidden: Boolean,
    onTogglePaid: (Transaction, Boolean) -> Unit,
    onOpenAllPayments: () -> Unit,
    onEditBill: ((Transaction) -> Unit)? = null,
    onAddExpense: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current
    val format = remember {
        com.example.util.FormatUtil.getCurrencyFormat().apply { maximumFractionDigits = 0 }
    }
    val daySdf = remember { SimpleDateFormat("dd", Locale("tr", "TR")) }
    val monSdf = remember { SimpleDateFormat("MMM", Locale("tr", "TR")) }

    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val amber = if (isDark) CyberNeonOrange else Color(0xFFD97706)

    val cardBg = if (isDark) Color(0xFF131A28) else Color.White
    val rowWellBg = if (isDark) Color(0xFF0D131F) else Color(0xFFF8FAFC)
    val dividerColor = if (isDark) Color(0xFF1F2B40) else Color(0xFFE2E8F0)

    val totalUpcoming = remember(upcomingBills) { upcomingBills.sumOf { it.amount } }
    val overdueCount = remember(upcomingBills, todayStartMillis) {
        upcomingBills.count { it.timestamp < todayStartMillis }
    }
    val hasOverdue = overdueCount > 0

    val headerAccent = when {
        upcomingBills.isEmpty() -> mint
        hasOverdue -> coral
        else -> amber
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_action_bills_card"),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(
            width = if (hasOverdue) 1.1.dp else 0.9.dp,
            color = if (hasOverdue) coral.copy(alpha = if (isDark) 0.50f else 0.42f)
            else if (upcomingBills.isNotEmpty()) amber.copy(alpha = if (isDark) 0.34f else 0.32f)
            else if (isDark) CyberBorderStroke else Color(0xFFCBD5E1)
        ),
        shadowElevation = if (isDark) 1.dp else 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Distinct Tinted Header Band
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                headerAccent.copy(alpha = if (isDark) 0.16f else 0.10f),
                                headerAccent.copy(alpha = if (isDark) 0.04f else 0.02f)
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(headerAccent.copy(alpha = if (isDark) 0.22f else 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                upcomingBills.isEmpty() -> Icons.Rounded.Verified
                                hasOverdue -> Icons.Rounded.NotificationsActive
                                else -> Icons.Rounded.EventNote
                            },
                            contentDescription = null,
                            tint = headerAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = "Yaklaşan Ödemeler",
                            style = MaterialTheme.typography.titleSmall,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (upcomingBills.isNotEmpty()) {
                        Surface(
                            color = headerAccent.copy(alpha = if (isDark) 0.22f else 0.14f),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Text(
                                text = if (isBalanceHidden) "${upcomingBills.size} adet" else format.format(totalUpcoming),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = headerAccent,
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    onClick = onOpenAllPayments,
                    shape = RoundedCornerShape(9.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.7f else 0.85f),
                    modifier = Modifier.testTag("home_bills_see_all_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Tümü",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.7.dp, color = dividerColor)

            if (upcomingBills.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = mint,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = "Tüm faturalar ödendi • Bekleyen ödeme yok",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (onAddExpense != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            onClick = onAddExpense,
                            shape = RoundedCornerShape(8.dp),
                            color = mint.copy(alpha = if (isDark) 0.16f else 0.12f),
                            modifier = Modifier.testTag("home_bills_empty_add_btn")
                        ) {
                            Text(
                                text = "+ Ekle",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = mint,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    upcomingBills.forEach { tx ->
                        val daysDiff = ((tx.timestamp - todayStartMillis) / 86_400_000L).toInt()
                        val isOverdue = tx.timestamp < todayStartMillis
                        val isDueSoon = !isOverdue && daysDiff <= 3
                        val badgeColor = when {
                            isOverdue -> coral
                            isDueSoon -> amber
                            else -> if (isDark) CyberNeonCyan else Color(0xFF0284C7)
                        }
                        val statusTag = when {
                            isOverdue -> "${(-daysDiff).coerceAtLeast(1)} gün gecikti"
                            daysDiff == 0 -> "Bugün son gün"
                            daysDiff == 1 -> "Yarın"
                            else -> "$daysDiff gün kaldı"
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .clickable(enabled = onEditBill != null) { onEditBill?.invoke(tx) },
                            shape = RoundedCornerShape(13.dp),
                            color = rowWellBg,
                            border = BorderStroke(
                                0.7.dp,
                                if (isOverdue) coral.copy(alpha = 0.30f) else dividerColor.copy(alpha = 0.85f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Mini Calendar Date Badge
                                Column(
                                    modifier = Modifier
                                        .width(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(badgeColor.copy(alpha = if (isDark) 0.18f else 0.12f))
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = daySdf.format(Date(tx.timestamp)),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = badgeColor,
                                        lineHeight = 14.sp
                                    )
                                    Text(
                                        text = monSdf.format(Date(tx.timestamp)).uppercase(Locale("tr", "TR")),
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeColor.copy(alpha = 0.85f),
                                        maxLines = 1
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = statusTag,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = badgeColor,
                                            softWrap = false,
                                            maxLines = 1
                                        )
                                        if (!tx.person.isNullOrBlank()) {
                                            Text(
                                                text = "• ${tx.person}",
                                                fontSize = 10.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (isBalanceHidden) "••••" else format.format(tx.amount),
                                        style = TabularAmountStyle,
                                        fontSize = 13.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onTogglePaid(tx, true)
                                        },
                                        color = mint,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.testTag("home_pay_bill_${tx.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "${tx.title} öde",
                                                tint = if (isDark) Color(0xFF031B12) else Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = "Öde",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isDark) Color(0xFF031B12) else Color.White,
                                                softWrap = false,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Equal-Height Bento Wealth Row:
 * Left card: Savings Discipline Ring with subtle emerald glow.
 * Right card: Live Portfolio Net Worth with warm champagne-gold / indigo wealth accent.
 */
@Composable
fun HomeFamilyHealthRow(
    savingRatioPct: Int,
    monthlySavingAmount: Double,
    portfolioValue: Double,
    portfolioCost: Double,
    besTotal: Double,
    isBalanceHidden: Boolean,
    onOpenSavings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val format = remember {
        com.example.util.FormatUtil.getCurrencyFormat().apply { maximumFractionDigits = 0 }
    }
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)
    val gold = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val trackColor = if (isDark) Color(0xFF1D283D) else Color(0xFFE2E8F0)

    val clampedPct = savingRatioPct.coerceIn(0, 100)
    val sweepAnim by animateFloatAsState(
        targetValue = (clampedPct / 100f) * 360f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "savingRingSweep"
    )

    val grandPortfolio = portfolioValue
    val netProfit = portfolioValue - portfolioCost
    val profitPct = if (portfolioCost > 0.0) (netProfit / portfolioCost) * 100.0 else 0.0
    val isProfit = netProfit >= 0.0

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // Card 1: Tasarruf Gücü (Emerald-Tinted Accent Card)
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(18.dp))
                .clickable { onOpenSavings() }
                .testTag("home_saving_power_card"),
            shape = RoundedCornerShape(18.dp),
            color = if (isDark) Color(0xFF101B23) else Color.White,
            border = BorderStroke(0.9.dp, mint.copy(alpha = if (isDark) 0.30f else 0.28f)),
            shadowElevation = if (isDark) 0.dp else 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(mint.copy(alpha = if (isDark) 0.12f else 0.08f), Color.Transparent),
                                center = Offset(size.width, 0f),
                                radius = size.width * 0.85f
                            ),
                            radius = size.width * 0.85f,
                            center = Offset(size.width, 0f)
                        )
                    }
                    .padding(13.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tasarruf Gücü",
                        style = MaterialTheme.typography.titleSmall,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Surface(
                        color = (if (clampedPct >= 20) mint else sky).copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (clampedPct >= 20) "Hedef ✓" else "%20",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (clampedPct >= 20) mint else sky,
                            softWrap = false,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 5.5.dp.toPx()
                            drawCircle(
                                color = trackColor,
                                style = Stroke(width = strokeW)
                            )
                            if (sweepAnim > 0f) {
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(sky, mint)),
                                    startAngle = -90f,
                                    sweepAngle = sweepAnim,
                                    useCenter = false,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                            }
                        }
                        Text(
                            text = "%$clampedPct",
                            style = TabularAmountStyle,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBalanceHidden) "•••• ₺" else format.format(monthlySavingAmount),
                            style = TabularAmountStyle,
                            fontSize = 14.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Bu ay ayrılan",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Card 2: Toplam Portföy (Gold-Wealth Tinted Accent Card)
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(18.dp))
                .clickable { onOpenSavings() }
                .testTag("home_portfolio_summary_card"),
            shape = RoundedCornerShape(18.dp),
            color = if (isDark) Color(0xFF151824) else Color.White,
            border = BorderStroke(0.9.dp, gold.copy(alpha = if (isDark) 0.30f else 0.30f)),
            shadowElevation = if (isDark) 0.dp else 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(gold.copy(alpha = if (isDark) 0.13f else 0.09f), Color.Transparent),
                                center = Offset(size.width, 0f),
                                radius = size.width * 0.85f
                            ),
                            radius = size.width * 0.85f,
                            center = Offset(size.width, 0f)
                        )
                    }
                    .padding(13.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = gold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Portföy",
                            style = MaterialTheme.typography.titleSmall,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Portföy Detayı",
                        tint = gold,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column {
                    Text(
                        text = if (isBalanceHidden) "•••••• ₺" else format.format(grandPortfolio),
                        style = TabularAmountStyle,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(5.dp))

                    if (portfolioCost > 0.0) {
                        Surface(
                            color = (if (isProfit) mint else coral).copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = String.format(
                                    Locale("tr"),
                                    "%s%.1f%% Net Getiri",
                                    if (isProfit) "+" else "",
                                    profitPct
                                ),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isProfit) mint else coral,
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp)
                            )
                        }
                    } else {
                        Text(
                            text = if (besTotal > 0) "BES birikimi dahil" else "Altın, Döviz & BES",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive 6-Month Cashflow Chart with a dedicated 3-column recessed KPI strip
 * so selected month Gelir / Gider / Net figures are always crisp and never truncated.
 */
@Composable
fun HomeInteractiveCashflowChart(
    labels: List<String>,
    incomes: List<Double>,
    expenses: List<Double>,
    isBalanceHidden: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val format = remember {
        com.example.util.FormatUtil.getCurrencyFormat().apply { maximumFractionDigits = 0 }
    }
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)
    val gridColor = if (isDark) Color(0xFF1F2B40) else Color(0xFFE2E8F0)
    val cardBg = if (isDark) Color(0xFF121826) else Color.White
    val stripBg = if (isDark) Color(0xFF0C111C) else Color(0xFFF1F5F9)
    val borderColor = if (isDark) Color(0xFF222E44) else Color(0xFFCBD5E1)

    val count = minOf(labels.size, minOf(incomes.size, expenses.size))
    var selectedIdx by remember(count) { mutableIntStateOf((count - 1).coerceAtLeast(0)) }
    val hasData = remember(incomes, expenses) { incomes.any { it > 0.0 } || expenses.any { it > 0.0 } }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_cashflow_chart_card"),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(0.9.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(sky.copy(alpha = if (isDark) 0.18f else 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = null,
                            tint = sky,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "6 Aylık Nakit Akışı",
                        style = MaterialTheme.typography.titleSmall,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CashflowLegendDot("Gelir", mint)
                    CashflowLegendDot("Gider", coral)
                    CashflowLegendDot("Net", sky)
                }
            }

            if (hasData && count > 0) {
                val idx = selectedIdx.coerceIn(0, count - 1)
                val selInc = incomes[idx]
                val selExp = expenses[idx]
                val selNet = selInc - selExp

                Spacer(modifier = Modifier.height(10.dp))

                // Recessed 3-Column Selected Month Readout Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(stripBg)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CashflowKpiCol(
                        label = "${labels[idx]} Gelir",
                        value = if (isBalanceHidden) "••••" else "+${format.format(selInc)}",
                        valueColor = mint,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(0.8.dp)
                            .height(24.dp)
                            .background(gridColor)
                    )
                    CashflowKpiCol(
                        label = "${labels[idx]} Gider",
                        value = if (isBalanceHidden) "••••" else "-${format.format(selExp)}",
                        valueColor = coral,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(0.8.dp)
                            .height(24.dp)
                            .background(gridColor)
                    )
                    CashflowKpiCol(
                        label = "Net Fark",
                        value = if (isBalanceHidden) "••••" else "${if (selNet >= 0) "+" else ""}${format.format(selNet)}",
                        valueColor = if (selNet >= 0) sky else coral,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!hasData || count == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Son 6 aya ait gelir veya gider hareketi henüz bulunmuyor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val maxVal = remember(incomes, expenses) {
                    maxOf(incomes.maxOrNull() ?: 1.0, expenses.maxOrNull() ?: 1.0).coerceAtLeast(1.0)
                }

                val selectedColumnTint = sky.copy(alpha = if (isDark) 0.12f else 0.09f)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val bottomPad = 4.dp.toPx()
                    val usableH = h - bottomPad - 8.dp.toPx()

                    listOf(0.25f, 0.55f, 0.85f).forEach { lvl ->
                        val y = h - bottomPad - usableH * lvl
                        drawLine(
                            color = gridColor.copy(alpha = 0.7f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 0.7.dp.toPx()
                        )
                    }

                    val colW = w / count
                    val barW = (colW * 0.25f).coerceAtMost(14.dp.toPx())
                    val gap = 3.5.dp.toPx()
                    val netPoints = mutableListOf<Offset>()

                    for (i in 0 until count) {
                        val inc = incomes[i]
                        val exp = expenses[i]
                        val centerX = i * colW + colW / 2f
                        val isSel = i == selectedIdx

                        if (isSel) {
                            drawRoundRect(
                                color = selectedColumnTint,
                                topLeft = Offset(i * colW + 3.dp.toPx(), 0f),
                                size = Size(colW - 6.dp.toPx(), h),
                                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                            )
                        }

                        val incH = ((inc / maxVal) * usableH).toFloat().coerceAtLeast(if (inc > 0) 4.dp.toPx() else 0f)
                        if (incH > 0f) {
                            drawRoundRect(
                                color = if (isSel) mint else mint.copy(alpha = 0.62f),
                                topLeft = Offset(centerX - barW - gap / 2f, h - bottomPad - incH),
                                size = Size(barW, incH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }

                        val expH = ((exp / maxVal) * usableH).toFloat().coerceAtLeast(if (exp > 0) 4.dp.toPx() else 0f)
                        if (expH > 0f) {
                            drawRoundRect(
                                color = if (isSel) coral else coral.copy(alpha = 0.62f),
                                topLeft = Offset(centerX + gap / 2f, h - bottomPad - expH),
                                size = Size(barW, expH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }

                        val netVal = (inc - exp).coerceAtLeast(0.0)
                        val netY = h - bottomPad - ((netVal / maxVal) * usableH).toFloat()
                        netPoints.add(Offset(centerX, netY))
                    }

                    if (netPoints.size >= 2) {
                        val path = Path().apply {
                            moveTo(netPoints.first().x, netPoints.first().y)
                            for (i in 1 until netPoints.size) {
                                val p0 = netPoints[i - 1]
                                val p1 = netPoints[i]
                                val midX = (p0.x + p1.x) / 2f
                                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                            }
                        }
                        drawPath(
                            path = path,
                            color = sky,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                        netPoints.forEachIndexed { idx, pt ->
                            drawCircle(
                                color = if (idx == selectedIdx) sky else sky.copy(alpha = 0.78f),
                                radius = if (idx == selectedIdx) 4.5.dp.toPx() else 2.8.dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Interactive Pill Month Selector Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (i in 0 until count) {
                        val isSel = i == selectedIdx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedIdx = i },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSel) sky.copy(alpha = if (isDark) 0.20f else 0.14f) else Color.Transparent,
                            border = if (isSel) BorderStroke(0.7.dp, sky.copy(alpha = 0.45f)) else null
                        ) {
                            Text(
                                text = labels[i],
                                fontSize = 11.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSel) sky else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CashflowKpiCol(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CashflowLegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Compact Unified Banking Ledger Card for Recent Activity on Anasayfa.
 * Features a distinct subtle header band, tight scannable rows, and tap-to-edit support.
 */
@Composable
fun HomeRecentLedgerCard(
    transactions: List<Transaction>,
    isBalanceHidden: Boolean,
    onOpenHistory: () -> Unit,
    onEditTransaction: ((Transaction) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val format = remember {
        com.example.util.FormatUtil.getCurrencyFormat().apply { maximumFractionDigits = 0 }
    }
    val dateSdf = remember { SimpleDateFormat("dd MMM", Locale("tr", "TR")) }
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)
    val cardBg = if (isDark) Color(0xFF121826) else Color.White
    val headerBg = if (isDark) Color(0xFF161F31) else Color(0xFFF8FAFC)
    val dividerColor = if (isDark) Color(0xFF1F2B40) else Color(0xFFE2E8F0)
    val borderColor = if (isDark) Color(0xFF222E44) else Color(0xFFCBD5E1)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_recent_ledger_card"),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(0.9.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Subtle Differentiated Header Band
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "Son Hareketler",
                        style = MaterialTheme.typography.titleSmall,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        color = mint.copy(alpha = if (isDark) 0.16f else 0.11f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Gerçekleşen",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = mint,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Surface(
                    onClick = onOpenHistory,
                    shape = RoundedCornerShape(9.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.7f else 0.9f),
                    modifier = Modifier.testTag("home_recent_see_all_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Tüm Geçmiş",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.7.dp, color = dividerColor)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                transactions.forEachIndexed { idx, tx ->
                    val (accent, prefix, icon) = when (tx.type) {
                        TransactionType.INCOME -> Triple(mint, "+", Icons.Rounded.NorthEast)
                        TransactionType.EXPENSE -> Triple(coral, "-", Icons.Rounded.SouthWest)
                        TransactionType.SAVING -> Triple(sky, "", Icons.Rounded.Savings)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = onEditTransaction != null) { onEditTransaction?.invoke(tx) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(accent.copy(alpha = if (isDark) 0.16f else 0.11f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tx.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val meta = buildString {
                                if (tx.category.isNotBlank() && !tx.category.equals(tx.title, ignoreCase = true)) {
                                    append(tx.category)
                                    append(" · ")
                                }
                                append(dateSdf.format(Date(tx.timestamp)))
                                if (!tx.person.isNullOrBlank()) {
                                    append(" · ")
                                    append(tx.person)
                                }
                            }
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = if (isBalanceHidden) "••••" else "$prefix${format.format(tx.amount)}",
                            style = TabularAmountStyle,
                            fontSize = 13.5.sp,
                            color = accent,
                            softWrap = false,
                            maxLines = 1
                        )
                    }

                    if (idx < transactions.lastIndex) {
                        HorizontalDivider(thickness = 0.6.dp, color = dividerColor.copy(alpha = 0.8f))
                    }
                }
            }
        }
    }
}
