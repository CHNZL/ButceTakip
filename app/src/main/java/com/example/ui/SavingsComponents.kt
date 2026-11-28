package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BankRate
import com.example.data.BesPortfolio
import com.example.data.GoldPrice
import com.example.data.PreferenceManager
import com.example.data.Transaction
import com.example.ui.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Executive Private Wealth Portfolio Hero Card.
 * Deep metallic obsidian-gold vault surface with live proportional allocation bar,
 * ROI indicator, privacy toggle, and 3 recessed glass KPI tiles.
 */
@Composable
fun PortfolioExecutiveHeroCard(
    totalCurrentValue: Double,
    totalPaidAll: Double,
    totalProfitLoss: Double,
    totalProfitLossPercent: Double,
    thisMonthSaved: Double,
    totalItemCount: Int,
    allocationSegments: List<Triple<String, Double, Color>>,
    isHidden: Boolean,
    onToggleVisibility: () -> Unit,
    currencyFormat: NumberFormat,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isProfit = totalProfitLoss >= 0.0

    val gold = Color(0xFFFBBF24)
    val mint = Color(0xFF34D399)
    val coral = Color(0xFFFB7185)
    val sky = Color(0xFF38BDF8)
    val pnlColor = if (isProfit) mint else coral
    val subtleText = Color(0xFFA3B4CA)
    val primaryText = Color(0xFFF8FAFC)
    val trackBg = Color.White.copy(alpha = 0.11f)

    val cardGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF1F1A10),
            Color(0xFF111B2D),
            Color(0xFF0A1421)
        ),
        start = Offset(0f, 0f),
        end = Offset(900f, 600f)
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            gold.copy(alpha = if (isDark) 0.52f else 0.62f),
            Color.White.copy(alpha = 0.14f),
            mint.copy(alpha = 0.34f)
        )
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("portfolio_hero_card"),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderBrush),
        shadowElevation = if (isDark) 4.dp else 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 212.dp)
                .background(cardGradient)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(gold.copy(alpha = 0.18f), Color.Transparent),
                            center = Offset(size.width * 0.88f, size.height * 0.12f),
                            radius = size.width * 0.56f
                        ),
                        radius = size.width * 0.56f,
                        center = Offset(size.width * 0.88f, size.height * 0.12f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(mint.copy(alpha = 0.11f), Color.Transparent),
                            center = Offset(size.width * 0.12f, size.height * 0.92f),
                            radius = size.width * 0.45f
                        ),
                        radius = size.width * 0.45f,
                        center = Offset(size.width * 0.12f, size.height * 0.92f)
                    )
                }
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 184.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // 1. Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "TOPLAM PORTFÖY",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp,
                            color = subtleText,
                            softWrap = false,
                            maxLines = 1
                        )
                        if (totalItemCount > 0) {
                            Surface(
                                color = Color.White.copy(alpha = 0.09f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "$totalItemCount varlık",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFCBD5E1),
                                    softWrap = false,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (totalPaidAll > 0.0) {
                            Surface(
                                color = pnlColor.copy(alpha = 0.18f),
                                border = BorderStroke(0.6.dp, pnlColor.copy(alpha = 0.42f)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isProfit) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                                        contentDescription = null,
                                        tint = pnlColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (isHidden) "••%" else "${if (isProfit) "+" else ""}${String.format(Locale.US, "%.1f", totalProfitLossPercent)}%",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = pnlColor,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable { onToggleVisibility() }
                                .testTag("portfolio_visibility_toggle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Portföy Tutarını Gizle veya Göster",
                                tint = Color(0xFFCBD5E1),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 2. Giant Tabular Net Worth
                Text(
                    text = if (isHidden) "•••••••• ₺" else currencyFormat.format(totalCurrentValue),
                    style = TabularHeroStyle,
                    fontSize = 33.sp,
                    lineHeight = 38.sp,
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // 3. Proportional Portfolio Allocation Bar & Top Legend
                if (allocationSegments.isNotEmpty() && totalCurrentValue > 0.0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(trackBg),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val segSum = allocationSegments.sumOf { it.second }.coerceAtLeast(1.0)
                        allocationSegments.forEach { (_, value, color) ->
                            val weight = (value / segSum).toFloat().coerceAtLeast(0.03f)
                            Box(
                                modifier = Modifier
                                    .weight(weight)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(color)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        allocationSegments.take(3).forEach { (name, value, color) ->
                            val share = ((value / totalCurrentValue) * 100).toInt()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Text(
                                    text = "$name %$share",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFCBD5E1),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Altın, döviz, yatırım ve BES birikimlerin canlı kurlarla hesaplanır",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.5.sp,
                        color = subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 4. Three Recessed Glass KPI Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PortfolioHeroGlassTile(
                        label = "Maliyet",
                        value = if (isHidden) "••••" else currencyFormat.format(totalPaidAll),
                        accent = sky,
                        modifier = Modifier.weight(1f)
                    )
                    PortfolioHeroGlassTile(
                        label = "Net Kâr/Zarar",
                        value = if (isHidden) "••••" else "${if (isProfit) "+" else ""}${currencyFormat.format(totalProfitLoss)}",
                        accent = pnlColor,
                        valueColor = pnlColor,
                        modifier = Modifier.weight(1f)
                    )
                    PortfolioHeroGlassTile(
                        label = "Bu Ay Alım",
                        value = if (isHidden) "••••" else currencyFormat.format(thisMonthSaved),
                        accent = gold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PortfolioHeroGlassTile(
    label: String,
    value: String,
    accent: Color,
    valueColor: Color = Color(0xFFF8FAFC),
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.065f),
        border = BorderStroke(0.7.dp, accent.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(modifier = Modifier.size(5.5.dp).clip(CircleShape).background(accent))
                Text(
                    text = label,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFB6C4D8),
                    softWrap = false,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = TabularAmountStyle,
                fontSize = 13.sp,
                color = valueColor,
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Collapsible Portfolio Analytics Deck.
 * Tab 0 ("Dağılım"): Asset-class diversification bars (Altın & Emtia, Döviz, BES, Yatırım) + Best Performer card.
 * Tab 1 ("6A Birikim"): Interactive 6-month savings contribution bar chart with dashed average line.
 */
@Composable
fun PortfolioAnalyticsDeckCard(
    bucketBreakdown: List<Triple<String, Double, Color>>,
    totalPortfolioValue: Double,
    bestPerformer: SavingAssetSummary?,
    sixMonthSavingsSeries: List<Pair<String, Double>>,
    isHidden: Boolean,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    currencyFormat: NumberFormat,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val gold = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)

    val cardBg = if (isDark) Color(0xFF121826) else Color.White
    val headerBg = if (isDark) Color(0xFF161F31) else Color(0xFFF8FAFC)
    val stripBg = if (isDark) Color(0xFF0C111C) else Color(0xFFF1F5F9)
    val borderColor = if (isDark) Color(0xFF222E44) else Color(0xFFCBD5E1)
    val dividerColor = if (isDark) Color(0xFF1F2B40) else Color(0xFFE2E8F0)
    val trackColor = if (isDark) Color(0xFF1C2538) else Color(0xFFE2E8F0)

    val hasBuckets = bucketBreakdown.isNotEmpty() && totalPortfolioValue > 0.0
    val hasTrend = sixMonthSavingsSeries.any { it.second > 0.0 }
    if (!hasBuckets && !hasTrend) return

    var activeTab by remember(hasBuckets, hasTrend) { mutableIntStateOf(if (hasBuckets) 0 else 1) }
    var selectedMonthIdx by remember(sixMonthSavingsSeries.size) {
        mutableIntStateOf((sixMonthSavingsSeries.size - 1).coerceAtLeast(0))
    }

    val nonZeroAvg = remember(sixMonthSavingsSeries) {
        val active = sixMonthSavingsSeries.map { it.second }.filter { it > 0.0 }
        if (active.isNotEmpty()) active.average() else 0.0
    }
    val sixMonthSum = remember(sixMonthSavingsSeries) { sixMonthSavingsSeries.sumOf { it.second } }
    val maxVal = remember(sixMonthSavingsSeries, nonZeroAvg) {
        maxOf(sixMonthSavingsSeries.maxOfOrNull { it.second } ?: 1.0, nonZeroAvg).coerceAtLeast(1.0)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("portfolio_analytics_deck"),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(0.9.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .clickable { onToggleExpanded() }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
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
                            .size(26.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(gold.copy(alpha = if (isDark) 0.18f else 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Insights,
                            contentDescription = null,
                            tint = gold,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Portföy Analizi",
                            style = MaterialTheme.typography.titleSmall,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        if (!isExpanded && bestPerformer != null && bestPerformer.totalPaid > 0.0) {
                            val sign = if (bestPerformer.profitLossPercent >= 0) "+" else ""
                            Text(
                                text = "Lider getiri: ${bestPerformer.category} ($sign${String.format(Locale.US, "%.1f", bestPerformer.profitLossPercent)}%)",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 10.5.sp,
                                color = if (bestPerformer.profitLossPercent >= 0) mint else coral,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isExpanded && hasBuckets && hasTrend) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(stripBg)
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            PortfolioMiniTab("Dağılım", activeTab == 0, gold, isDark) { activeTab = 0 }
                            PortfolioMiniTab("6A Birikim", activeTab == 1, sky, isDark) { activeTab = 1 }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(stripBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (isExpanded) "Daralt" else "Genişlet",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(thickness = 0.7.dp, color = dividerColor)

                    if (activeTab == 0 && hasBuckets) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "VARLIK SINIFI DAĞILIMI",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            bucketBreakdown.forEach { (label, value, color) ->
                                val ratio = (value / totalPortfolioValue).toFloat().coerceIn(0f, 1f)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
                                            Text(
                                                text = label,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = "%${(ratio * 100).toInt()} · ${if (isHidden) "••••" else currencyFormat.format(value)}",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = color
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(CircleShape)
                                            .background(trackColor)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(ratio.coerceAtLeast(0.03f))
                                                .clip(CircleShape)
                                                .background(color)
                                        )
                                    }
                                }
                            }

                            if (bestPerformer != null && bestPerformer.totalPaid > 0.0) {
                                HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                                val isPos = bestPerformer.profitLoss >= 0.0
                                val perfAccent = if (isPos) mint else coral
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(perfAccent.copy(alpha = if (isDark) 0.12f else 0.08f))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EmojiEvents,
                                            contentDescription = null,
                                            tint = gold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "En Yüksek Getirili Varlık",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = bestPerformer.category,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = if (isHidden) "••%" else "${if (isPos) "+" else ""}${String.format(Locale.US, "%.1f", bestPerformer.profitLossPercent)}%",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = perfAccent
                                        )
                                        Text(
                                            text = if (isHidden) "••••" else "${if (isPos) "+" else ""}${currencyFormat.format(bestPerformer.profitLoss)}",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = perfAccent.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }
                    } else if (hasTrend) {
                        val safeIdx = selectedMonthIdx.coerceIn(0, sixMonthSavingsSeries.lastIndex)
                        val (selLabel, selVal) = sixMonthSavingsSeries[safeIdx]

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(stripBg)
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PortfolioTrendKpi(
                                    label = "$selLabel Alımı",
                                    value = if (isHidden) "••••" else currencyFormat.format(selVal),
                                    color = sky,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(modifier = Modifier.width(0.8.dp).height(22.dp).background(dividerColor))
                                PortfolioTrendKpi(
                                    label = "6 Ay Ort.",
                                    value = if (isHidden) "••••" else currencyFormat.format(nonZeroAvg),
                                    color = gold,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(modifier = Modifier.width(0.8.dp).height(22.dp).background(dividerColor))
                                PortfolioTrendKpi(
                                    label = "6A Toplam",
                                    value = if (isHidden) "••••" else currencyFormat.format(sixMonthSum),
                                    color = mint,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            val avgLineColor = gold.copy(alpha = 0.65f)
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(84.dp)
                            ) {
                                val w = size.width
                                val h = size.height
                                val bottomPad = 4.dp.toPx()
                                val usableH = h - bottomPad - 8.dp.toPx()
                                val count = sixMonthSavingsSeries.size.coerceAtLeast(1)
                                val colW = w / count
                                val barW = (colW * 0.44f).coerceAtMost(24.dp.toPx())

                                sixMonthSavingsSeries.forEachIndexed { i, (_, value) ->
                                    val x = i * colW + (colW - barW) / 2f
                                    val isSel = i == safeIdx
                                    if (isSel) {
                                        drawRoundRect(
                                            color = sky.copy(alpha = if (isDark) 0.14f else 0.09f),
                                            topLeft = Offset(i * colW + 3.dp.toPx(), 0f),
                                            size = Size(colW - 6.dp.toPx(), h),
                                            cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx())
                                        )
                                    }
                                    val barH = ((value / maxVal) * usableH).toFloat()
                                        .coerceAtLeast(if (value > 0) 4.dp.toPx() else 2.dp.toPx())
                                    drawRoundRect(
                                        color = when {
                                            value <= 0.0 -> dividerColor
                                            isSel -> sky
                                            else -> sky.copy(alpha = 0.48f)
                                        },
                                        topLeft = Offset(x, h - bottomPad - barH),
                                        size = Size(barW, barH),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                    )
                                }

                                if (nonZeroAvg > 0.0) {
                                    val avgY = h - bottomPad - ((nonZeroAvg / maxVal) * usableH).toFloat()
                                    drawLine(
                                        color = avgLineColor,
                                        start = Offset(0f, avgY),
                                        end = Offset(w, avgY),
                                        strokeWidth = 1.2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                sixMonthSavingsSeries.forEachIndexed { idx, (lbl, _) ->
                                    val isSel = idx == safeIdx
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { selectedMonthIdx = idx },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSel) sky.copy(alpha = if (isDark) 0.20f else 0.14f) else Color.Transparent,
                                        border = if (isSel) BorderStroke(0.7.dp, sky.copy(alpha = 0.45f)) else null
                                    ) {
                                        Text(
                                            text = lbl,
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
        }
    }
}

@Composable
private fun PortfolioMiniTab(
    label: String,
    selected: Boolean,
    accent: Color,
    isDark: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(7.dp),
        color = if (selected) accent.copy(alpha = if (isDark) 0.22f else 0.16f) else Color.Transparent
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun PortfolioTrendKpi(
    label: String,
    value: String,
    color: Color,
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
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Differentiated Asset Portfolio Ledger Card with tinted header band and recessed asset cards.
 * Displays Quantity, Average Buy Cost, Current Live/Manual Rate, Portfolio Weight %,
 * ROI %, Net Profit, and 1-tap "+ Alım" & "Fiyat" actions.
 */
@Composable
fun AssetPortfolioLedgerCard(
    assetSummaries: List<SavingAssetSummary>,
    totalPortfolioValue: Double,
    goldPrices: List<GoldPrice>,
    bankRates: List<BankRate>,
    ziraatRates: List<BankRate>,
    preferenceManager: PreferenceManager?,
    currencyFormat: NumberFormat,
    isHidden: Boolean,
    onQuickAdd: (String) -> Unit,
    onEditPrice: (SavingAssetSummary) -> Unit,
    onOpenDetails: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current
    val gold = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)

    val cardBg = if (isDark) Color(0xFF131A28) else Color.White
    val rowWellBg = if (isDark) Color(0xFF0D131F) else Color(0xFFF8FAFC)
    val stripBg = if (isDark) Color(0xFF141C2B) else Color(0xFFF1F5F9)
    val dividerColor = if (isDark) Color(0xFF1F2B40) else Color(0xFFE2E8F0)

    val assetsSubtotal = remember(assetSummaries) { assetSummaries.sumOf { it.currentValue } }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(0.9.dp, gold.copy(alpha = if (isDark) 0.30f else 0.32f)),
        shadowElevation = if (isDark) 0.dp else 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Tinted Header Band
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                gold.copy(alpha = if (isDark) 0.16f else 0.10f),
                                gold.copy(alpha = if (isDark) 0.04f else 0.02f)
                            )
                        )
                    )
                    .padding(horizontal = 13.dp, vertical = 10.dp),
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
                            .clip(RoundedCornerShape(8.dp))
                            .background(gold.copy(alpha = if (isDark) 0.22f else 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = gold,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "Varlık Portföyü",
                        style = MaterialTheme.typography.titleSmall,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        color = gold.copy(alpha = if (isDark) 0.20f else 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "${assetSummaries.size}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = gold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                        )
                    }
                }

                Surface(
                    color = gold.copy(alpha = if (isDark) 0.18f else 0.12f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (isHidden) "••••" else currencyFormat.format(assetsSubtotal),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = gold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            HorizontalDivider(thickness = 0.7.dp, color = dividerColor)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                assetSummaries.forEach { summary ->
                    val accent = getAssetAccentColor(summary.category, isDark)
                    val isProfit = summary.profitLoss >= 0.0
                    val pnlColor = if (isProfit) mint else coral
                    val weightPct = if (totalPortfolioValue > 0.0) ((summary.currentValue / totalPortfolioValue) * 100).toInt() else 0
                    val isGram = summary.category.lowercase(Locale("tr")).let {
                        it.contains("bilezik") || it.contains("altın") || it.contains("altin") || it.contains("gümüş") || it.contains("gumus")
                    }
                    val unitLabel = if (isGram) "gr" else "ad"
                    val avgBuyPrice = if (summary.totalQuantity > 0.0) summary.totalPaid / summary.totalQuantity else 0.0
                    val editable = isEditableCategory(summary.category, preferenceManager)
                    val hasLiveRate = remember(summary.category, goldPrices, bankRates, ziraatRates) {
                        !editable && resolveCurrentUnitPrice(summary.category, goldPrices, bankRates, preferenceManager, ziraatRates) != null
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenDetails(summary.category) }
                            .testTag("asset_summary_card_${summary.category}"),
                        shape = RoundedCornerShape(14.dp),
                        color = rowWellBg,
                        border = BorderStroke(0.75.dp, dividerColor.copy(alpha = 0.95f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 11.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Top Row: Icon + Title/Weight/Source + Value/ROI
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(accent.copy(alpha = if (isDark) 0.18f else 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = getAssetIcon(summary.category),
                                        contentDescription = summary.category,
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = summary.category,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (weightPct > 0) {
                                            Surface(
                                                shape = RoundedCornerShape(5.dp),
                                                color = accent.copy(alpha = if (isDark) 0.18f else 0.12f)
                                            ) {
                                                Text(
                                                    text = "%$weightPct",
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accent,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (hasLiveRate) mint else gold)
                                        )
                                        Text(
                                            text = if (hasLiveRate) "Canlı kur" else "Manuel fiyat",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "· ${if (isHidden) "••••" else "${if (isProfit) "+" else ""}${currencyFormat.format(summary.profitLoss)}"}",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = pnlColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (isHidden) "••••" else currencyFormat.format(summary.currentValue),
                                        style = TabularAmountStyle,
                                        fontSize = 14.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = pnlColor.copy(alpha = if (isDark) 0.18f else 0.12f)
                                    ) {
                                        Text(
                                            text = if (isHidden) "••%" else "${if (isProfit) "+" else ""}${String.format(Locale.US, "%.1f", summary.profitLossPercent)}%",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = pnlColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                                        )
                                    }
                                }
                            }

                            // Middle Micro KPI Strip: Miktar | Ort. Alış | Güncel Kur
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(stripBg)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AssetMicroStat(
                                    label = "Miktar",
                                    value = "${com.example.util.FormatUtil.getNumberFormat(2).format(summary.totalQuantity)} $unitLabel",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(modifier = Modifier.width(0.8.dp).height(20.dp).background(dividerColor))
                                AssetMicroStat(
                                    label = "Ort. Alış",
                                    value = if (isHidden) "••••" else "${com.example.util.FormatUtil.getNumberFormat(1).format(avgBuyPrice)} ₺",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(modifier = Modifier.width(0.8.dp).height(20.dp).background(dividerColor))
                                AssetMicroStat(
                                    label = "Güncel Kur",
                                    value = "${com.example.util.FormatUtil.getNumberFormat(1).format(summary.currentUnitPrice)} ₺",
                                    color = accent,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Bottom Compact Action Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "Geçmişi Gör",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (editable) {
                                        Surface(
                                            onClick = { onEditPrice(summary) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = stripBg,
                                            border = BorderStroke(0.7.dp, dividerColor),
                                            modifier = Modifier.testTag("custom_price_edit_btn_${summary.category}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Fiyat Güncelle", modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text("Fiyat", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onQuickAdd(summary.category)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = accent.copy(alpha = if (isDark) 0.20f else 0.14f),
                                        border = BorderStroke(0.7.dp, accent.copy(alpha = 0.42f)),
                                        modifier = Modifier.testTag("quick_add_btn_${summary.category}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "${summary.category} Ekle", modifier = Modifier.size(13.dp), tint = accent)
                                            Text("Alım", fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = accent)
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

@Composable
private fun AssetMicroStat(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Differentiated BES Portfolio Ledger Card with explicit State Contribution Vesting % visibility
 * and 3-column breakdown (Yatırılan | Fon Getirisi | Hak Edilen D.K.).
 */
@Composable
fun BesPortfolioLedgerCard(
    besCalculatedValues: List<Triple<BesPortfolio, Double, Double>>,
    besTotalValue: Double,
    currencyFormat: NumberFormat,
    isHidden: Boolean,
    onAddBes: () -> Unit,
    onEditBes: (BesPortfolio) -> Unit,
    onDeleteBes: (BesPortfolio) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val teal = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488)
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)

    val cardBg = if (isDark) Color(0xFF131A28) else Color.White
    val rowWellBg = if (isDark) Color(0xFF0D131F) else Color(0xFFF8FAFC)
    val stripBg = if (isDark) Color(0xFF141C2B) else Color(0xFFF1F5F9)
    val dividerColor = if (isDark) Color(0xFF1F2B40) else Color(0xFFE2E8F0)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(0.9.dp, teal.copy(alpha = if (isDark) 0.30f else 0.32f)),
        shadowElevation = if (isDark) 0.dp else 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Teal-Tinted Header Band
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                teal.copy(alpha = if (isDark) 0.16f else 0.10f),
                                teal.copy(alpha = if (isDark) 0.04f else 0.02f)
                            )
                        )
                    )
                    .padding(horizontal = 13.dp, vertical = 10.dp),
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
                            .clip(RoundedCornerShape(8.dp))
                            .background(teal.copy(alpha = if (isDark) 0.22f else 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = teal,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "Bireysel Emeklilik (BES)",
                        style = MaterialTheme.typography.titleSmall,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (besCalculatedValues.isNotEmpty()) {
                    Surface(
                        color = teal.copy(alpha = if (isDark) 0.18f else 0.12f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (isHidden) "••••" else currencyFormat.format(besTotalValue),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = teal,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.7.dp, color = dividerColor)

            if (besCalculatedValues.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onAddBes() }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(teal.copy(alpha = if (isDark) 0.16f else 0.11f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = teal, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BES Portföyü Ekle",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Devlet katkısı hak ediş oranıyla net emeklilik değerini izle",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = teal,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 9.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    val nowMs = System.currentTimeMillis()
                    besCalculatedValues.forEach { (bes, totalVal, paid) ->
                        val profit = totalVal - paid
                        val profitPct = if (paid > 0.0) (profit / paid) * 100.0 else 0.0
                        val isProfit = profit >= 0.0
                        val pnlColor = if (isProfit) mint else coral

                        val years = ((nowMs - bes.startDate) / (1000L * 60 * 60 * 24 * 365)).coerceAtLeast(0L)
                        val vestingRatio = if (bes.isRetired) 1.0 else when {
                            years < 3 -> 0.0
                            years < 6 -> 0.15
                            years < 10 -> 0.35
                            else -> 0.60
                        }
                        val vestingPct = (vestingRatio * 100).toInt()
                        val vestedStateTotal = (bes.stateContribution + bes.stateContributionReturn) * vestingRatio

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onEditBes(bes) },
                            shape = RoundedCornerShape(14.dp),
                            color = rowWellBg,
                            border = BorderStroke(0.75.dp, dividerColor.copy(alpha = 0.95f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 11.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(teal.copy(alpha = if (isDark) 0.18f else 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Shield, contentDescription = "BES", tint = teal, modifier = Modifier.size(19.dp))
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = bes.holderName.ifBlank { "Bireysel Emeklilik (BES)" },
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Surface(
                                            shape = RoundedCornerShape(5.dp),
                                            color = teal.copy(alpha = if (isDark) 0.18f else 0.12f)
                                        ) {
                                            Text(
                                                text = if (bes.isRetired) "Emeklilik · %100 Hak Ediş" else "$years yıl · %$vestingPct D.K. Hak Ediş",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = teal,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = if (isHidden) "••••" else currencyFormat.format(totalVal),
                                            style = TabularAmountStyle,
                                            fontSize = 14.5.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = pnlColor.copy(alpha = if (isDark) 0.18f else 0.12f)
                                        ) {
                                            Text(
                                                text = if (isHidden) "••%" else "${if (isProfit) "+" else ""}${String.format(Locale.US, "%.1f", profitPct)}%",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = pnlColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                                            )
                                        }
                                    }
                                }

                                // 3-Column BES Breakdown Strip
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(stripBg)
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AssetMicroStat(
                                        label = "Yatırılan",
                                        value = if (isHidden) "••••" else currencyFormat.format(paid),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(modifier = Modifier.width(0.8.dp).height(20.dp).background(dividerColor))
                                    AssetMicroStat(
                                        label = "Fon Getirisi",
                                        value = if (isHidden) "••••" else currencyFormat.format(bes.investmentReturn),
                                        color = mint,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(modifier = Modifier.width(0.8.dp).height(20.dp).background(dividerColor))
                                    AssetMicroStat(
                                        label = "Hak Edilen D.K.",
                                        value = if (isHidden) "••••" else currencyFormat.format(vestedStateTotal),
                                        color = teal,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Net Kazanç: ${if (isHidden) "••••" else "${if (isProfit) "+" else ""}${currencyFormat.format(profit)}"}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = pnlColor
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Surface(
                                            onClick = { onEditBes(bes) },
                                            shape = RoundedCornerShape(7.dp),
                                            color = stripBg,
                                            border = BorderStroke(0.7.dp, dividerColor)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "BES Düzenle", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                                                Text("Düzenle", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                        Surface(
                                            onClick = { onDeleteBes(bes) },
                                            shape = RoundedCornerShape(7.dp),
                                            color = coral.copy(alpha = if (isDark) 0.14f else 0.09f)
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "BES Sil", tint = coral, modifier = Modifier.size(14.dp))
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetTransactionsSheet(
    category: String,
    summary: SavingAssetSummary?,
    transactions: List<Transaction>,
    goldPrices: List<GoldPrice>,
    bankRates: List<BankRate>,
    ziraatRates: List<BankRate>,
    preferenceManager: PreferenceManager?,
    dateFormat: SimpleDateFormat,
    currencyFormat: NumberFormat,
    onDismiss: () -> Unit,
    onAddTransaction: (String) -> Unit,
    onDeleteTransaction: (Int) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accent = getAssetAccentColor(category, isDark)
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val borderColor = if (isDark) Color(0xFF222E44) else Color(0xFFCBD5E1)
    val rowWellBg = if (isDark) Color(0xFF0D131F) else Color(0xFFF8FAFC)
    val daySdf = remember { SimpleDateFormat("dd", Locale("tr", "TR")) }
    val monSdf = remember { SimpleDateFormat("MMM", Locale("tr", "TR")) }

    var pendingDeleteId by remember { mutableStateOf<Int?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(accent.copy(alpha = if (isDark) 0.18f else 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(getAssetIcon(category), contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${transactions.size} alım kaydı",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(
                    onClick = { onAddTransaction(category) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = if (isDark) Color(0xFF041310) else Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Alım Ekle", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            if (summary != null) {
                val isProfit = summary.profitLoss >= 0.0
                val pnlColor = if (isProfit) mint else coral
                val unit = if (category.lowercase(Locale("tr")).let { it.contains("bilezik") || it.contains("altın") || it.contains("altin") || it.contains("gümüş") }) "gr" else "ad"
                val avgBuy = if (summary.totalQuantity > 0.0) summary.totalPaid / summary.totalQuantity else 0.0

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = rowWellBg,
                    border = BorderStroke(0.8.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AssetMicroStat("Güncel Değer", currencyFormat.format(summary.currentValue), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                            Box(modifier = Modifier.width(0.8.dp).height(24.dp).background(borderColor))
                            AssetMicroStat("Miktar", "${com.example.util.FormatUtil.getNumberFormat(2).format(summary.totalQuantity)} $unit", accent, Modifier.weight(1f))
                            Box(modifier = Modifier.width(0.8.dp).height(24.dp).background(borderColor))
                            AssetMicroStat("Kâr / Zarar", "${if (isProfit) "+" else ""}${currencyFormat.format(summary.profitLoss)}", pnlColor, Modifier.weight(1f))
                        }
                        HorizontalDivider(thickness = 0.6.dp, color = borderColor.copy(alpha = 0.7f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Text(
                                text = "Ort. Alış: ${com.example.util.FormatUtil.getNumberFormat(1).format(avgBuy)} ₺",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Güncel Kur: ${com.example.util.FormatUtil.getNumberFormat(1).format(summary.currentUnitPrice)} ₺",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                }
            }

            if (transactions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Bu varlığa ait kayıt bulunmuyor.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(transactions, key = { it.id }) { tx ->
                        val livePrice = resolveCurrentUnitPrice(tx.category, goldPrices, bankRates, preferenceManager, ziraatRates)
                        val rate = livePrice ?: tx.unitPrice ?: 0.0
                        val qty = tx.quantity ?: 0.0
                        val currentVal = qty * rate
                        val pnl = currentVal - tx.amount
                        val isProfit = pnl >= 0.0
                        val pnlColor = if (isProfit) mint else coral
                        val unit = if (tx.category.lowercase(Locale("tr")).let { it.contains("bilezik") || it.contains("altın") || it.contains("altin") || it.contains("gümüş") }) "gr" else "ad"

                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = rowWellBg,
                            border = BorderStroke(0.7.dp, borderColor.copy(alpha = 0.8f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .width(38.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(accent.copy(alpha = if (isDark) 0.16f else 0.11f))
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = daySdf.format(Date(tx.timestamp)),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = accent,
                                        lineHeight = 13.sp
                                    )
                                    Text(
                                        text = monSdf.format(Date(tx.timestamp)).uppercase(Locale("tr", "TR")),
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent.copy(alpha = 0.85f)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${com.example.util.FormatUtil.getNumberFormat(2).format(qty)} $unit @ ${com.example.util.FormatUtil.getNumberFormat(1).format(tx.unitPrice ?: 0.0)} ₺",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${dateFormat.format(Date(tx.timestamp))} · Maliyet ${currencyFormat.format(tx.amount)}",
                                        fontSize = 10.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = currencyFormat.format(currentVal),
                                        style = TabularAmountStyle,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${if (isProfit) "+" else ""}${currencyFormat.format(pnl)}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = pnlColor
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                IconButton(
                                    onClick = { pendingDeleteId = tx.id },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("delete_saving_tx_btn_${tx.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Kayıt Sil",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (pendingDeleteId != null) {
        val idToDelete = pendingDeleteId!!
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("Birikim Kaydı Silinsin Mi?", fontWeight = FontWeight.Bold) },
            text = { Text("Bu birikim alım kaydı portföyden kalıcı olarak kaldırılacak.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTransaction(idToDelete)
                        pendingDeleteId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) { Text("İptal") }
            }
        )
    }
}
