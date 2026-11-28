package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Transaction
import com.example.ui.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun isRegularIncomeTx(tx: Transaction): Boolean {
    val haystack = "${tx.category} ${tx.title}".lowercase(Locale("tr", "TR"))
    return haystack.contains("maaş") ||
        haystack.contains("maas") ||
        haystack.contains("kira") ||
        haystack.contains("emekli") ||
        haystack.contains("sabit") ||
        haystack.contains("düzenli") ||
        haystack.contains("duzenli") ||
        haystack.contains("burs") ||
        haystack.contains("nafaka") ||
        (tx.installments != null && tx.installments > 1)
}

/**
 * Executive Emerald-Metallic Income Vault Hero Card.
 * Mirrors the Private Banking visual hierarchy of Anasayfa while spotlighting
 * income stability (Regular vs Extra), MoM growth, and 3 recessed glass KPI tiles.
 */
@Composable
fun IncomeExecutiveHeroCard(
    periodTag: String,
    displayedTotal: Double,
    displayedCount: Int,
    regularTotal: Double,
    extraTotal: Double,
    totalThisMonth: Double,
    totalPrevMonth: Double,
    sixMonthAvg: Double,
    momPct: Double?,
    showMomBadge: Boolean,
    isBalanceHidden: Boolean,
    onToggleVisibility: () -> Unit,
    format: NumberFormat,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val mint = Color(0xFF34D399)
    val sky = Color(0xFF38BDF8)
    val coral = Color(0xFFFB7185)
    val amber = Color(0xFFFBBF24)
    val subtleText = Color(0xFFA3B4CA)
    val primaryText = Color(0xFFF8FAFC)
    val trackBg = Color.White.copy(alpha = 0.11f)

    val regularRatio = if (displayedTotal > 0.0) (regularTotal / displayedTotal).toFloat().coerceIn(0f, 1f) else 0f
    val regularPct = (regularRatio * 100).toInt()
    val extraPct = (100 - regularPct).coerceAtLeast(0)

    val cardGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF07261E),
            Color(0xFF0D202F),
            Color(0xFF0A1422)
        ),
        start = Offset(0f, 0f),
        end = Offset(900f, 600f)
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            mint.copy(alpha = if (isDark) 0.52f else 0.62f),
            Color.White.copy(alpha = 0.14f),
            sky.copy(alpha = 0.30f)
        )
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("incomes_hero_card"),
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
                            colors = listOf(mint.copy(alpha = 0.20f), Color.Transparent),
                            center = Offset(size.width * 0.88f, size.height * 0.12f),
                            radius = size.width * 0.58f
                        ),
                        radius = size.width * 0.58f,
                        center = Offset(size.width * 0.88f, size.height * 0.12f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(sky.copy(alpha = 0.10f), Color.Transparent),
                            center = Offset(size.width * 0.12f, size.height * 0.92f),
                            radius = size.width * 0.44f
                        ),
                        radius = size.width * 0.44f,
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
                // 1. Header Strip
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
                            text = "TOPLAM GELİR",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp,
                            color = subtleText,
                            softWrap = false,
                            maxLines = 1
                        )
                        Surface(
                            color = Color.White.copy(alpha = 0.09f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = periodTag,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFCBD5E1),
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (showMomBadge && momPct != null) {
                            val isUp = momPct >= 0.0
                            val badgeColor = if (isUp) mint else coral
                            Surface(
                                color = badgeColor.copy(alpha = 0.18f),
                                border = BorderStroke(0.6.dp, badgeColor.copy(alpha = 0.42f)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = String.format(Locale("tr"), "%s%.1f%%", if (isUp) "↗ +" else "↘ ", momPct),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = badgeColor,
                                    softWrap = false,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable { onToggleVisibility() }
                                .testTag("incomes_visibility_toggle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isBalanceHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Gelirleri Gizle veya Göster",
                                tint = Color(0xFFCBD5E1),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 2. Hero Tabular Amount + Count Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = if (isBalanceHidden) "•••••••• ₺" else format.format(displayedTotal),
                        style = TabularHeroStyle,
                        fontSize = 33.sp,
                        lineHeight = 38.sp,
                        color = mint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "$displayedCount kayıt",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFCBD5E1),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // 3. Income Stability Bar (Sabit vs Ek Gelir)
                if (displayedTotal > 0.0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(trackBg)
                    ) {
                        if (regularRatio > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(regularRatio.coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .background(mint)
                            )
                        }
                        if (regularRatio < 1f) {
                            Box(
                                modifier = Modifier
                                    .weight((1f - regularRatio).coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .background(sky)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(mint))
                            Text(
                                text = "Sabit %$regularPct · ${if (isBalanceHidden) "••••" else format.format(regularTotal)}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFCBD5E1),
                                maxLines = 1
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(sky))
                            Text(
                                text = "Ek %$extraPct · ${if (isBalanceHidden) "••••" else format.format(extraTotal)}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFCBD5E1),
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 4. Three Recessed Glass KPI Tiles (Bu Ay / Geçen Ay / 6 Ay Ort.)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IncomeHeroGlassTile(
                        label = "Bu Ay",
                        value = if (isBalanceHidden) "••••" else format.format(totalThisMonth),
                        accent = mint,
                        modifier = Modifier.weight(1f)
                    )
                    IncomeHeroGlassTile(
                        label = "Geçen Ay",
                        value = if (isBalanceHidden) "••••" else format.format(totalPrevMonth),
                        accent = sky,
                        modifier = Modifier.weight(1f)
                    )
                    IncomeHeroGlassTile(
                        label = "6 Ay Ort.",
                        value = if (isBalanceHidden) "••••" else format.format(sixMonthAvg),
                        accent = amber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun IncomeHeroGlassTile(
    label: String,
    value: String,
    accent: Color,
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
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFB6C4D8),
                    softWrap = false,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = TabularAmountStyle,
                fontSize = 13.5.sp,
                color = Color(0xFFF8FAFC),
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Unified Compact Income Analytics Panel combining:
 * - Tab 0 ("6A Trend"): Interactive 6-Month Bar Chart + 3-column recessed KPI strip + dashed avg line
 * - Tab 1 ("Dağılım"): Family Person Contribution bar + tappable Category Source bars
 * Collapsible to preserve screen density and keep the income ledger front and center.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IncomeAnalyticsDeckCard(
    series: List<Pair<String, Double>>,
    personBreakdown: List<Triple<String, Double, Float>>,
    categoryBreakdown: List<Triple<String, Double, Float>>,
    selectedPerson: String?,
    selectedCategory: String?,
    onTogglePersonFilter: (String) -> Unit,
    onToggleCategoryFilter: (String) -> Unit,
    isBalanceHidden: Boolean,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    format: NumberFormat,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)
    val indigo = if (isDark) CyberNeonPurple else Color(0xFF6366F1)
    val amber = if (isDark) CyberNeonOrange else Color(0xFFD97706)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)

    val cardBg = if (isDark) Color(0xFF121826) else Color.White
    val headerBg = if (isDark) Color(0xFF161F31) else Color(0xFFF8FAFC)
    val stripBg = if (isDark) Color(0xFF0C111C) else Color(0xFFF1F5F9)
    val borderColor = if (isDark) Color(0xFF222E44) else Color(0xFFCBD5E1)
    val dividerColor = if (isDark) Color(0xFF1F2B40) else Color(0xFFE2E8F0)
    val trackColor = if (isDark) Color(0xFF1C2538) else Color(0xFFE2E8F0)

    val hasTrend = series.any { it.second > 0.0 }
    val hasBreakdown = personBreakdown.size >= 2 || categoryBreakdown.isNotEmpty()
    if (!hasTrend && !hasBreakdown) return

    var activeTab by remember(hasTrend, hasBreakdown) {
        mutableIntStateOf(if (hasTrend) 0 else 1)
    }
    var selectedMonthIdx by remember(series.size) { mutableIntStateOf((series.size - 1).coerceAtLeast(0)) }

    val nonZeroAvg = remember(series) {
        val active = series.map { it.second }.filter { it > 0.0 }
        if (active.isNotEmpty()) active.average() else 0.0
    }
    val maxVal = remember(series, nonZeroAvg) {
        maxOf(series.maxOfOrNull { it.second } ?: 1.0, nonZeroAvg).coerceAtLeast(1.0)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("incomes_analytics_deck"),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(0.9.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Differentiated Header Band with Mini Tab Switcher + Collapse Toggle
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
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(mint.copy(alpha = if (isDark) 0.18f else 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoGraph,
                            contentDescription = null,
                            tint = mint,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "Gelir Analizi",
                        style = MaterialTheme.typography.titleSmall,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isExpanded && hasTrend && hasBreakdown) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(stripBg)
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            MiniDeckTab(
                                label = "Trend",
                                selected = activeTab == 0,
                                accent = mint,
                                isDark = isDark,
                                onClick = { activeTab = 0 }
                            )
                            MiniDeckTab(
                                label = "Dağılım",
                                selected = activeTab == 1,
                                accent = sky,
                                isDark = isDark,
                                onClick = { activeTab = 1 }
                            )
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

                    if (activeTab == 0 && hasTrend) {
                        val safeIdx = selectedMonthIdx.coerceIn(0, series.lastIndex)
                        val (selLabel, selVal) = series[safeIdx]
                        val diffVsAvgPct = if (nonZeroAvg > 0.0) ((selVal - nonZeroAvg) / nonZeroAvg) * 100.0 else 0.0
                        val diffPositive = diffVsAvgPct >= 0.0

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Recessed 3-Column Selected Month KPI Strip
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(stripBg)
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TrendKpiCell(
                                    label = "$selLabel Geliri",
                                    value = if (isBalanceHidden) "••••" else format.format(selVal),
                                    color = mint,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(modifier = Modifier.width(0.8.dp).height(22.dp).background(dividerColor))
                                TrendKpiCell(
                                    label = "6 Ay Ort.",
                                    value = if (isBalanceHidden) "••••" else format.format(nonZeroAvg),
                                    color = sky,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(modifier = Modifier.width(0.8.dp).height(22.dp).background(dividerColor))
                                TrendKpiCell(
                                    label = "Ort. Farkı",
                                    value = if (isBalanceHidden || nonZeroAvg <= 0.0) "—"
                                    else String.format(Locale("tr"), "%s%.0f%%", if (diffPositive) "+" else "", diffVsAvgPct),
                                    color = if (diffPositive) mint else coral,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            val avgLineColor = sky.copy(alpha = 0.65f)
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(86.dp)
                            ) {
                                val w = size.width
                                val h = size.height
                                val bottomPad = 4.dp.toPx()
                                val usableH = h - bottomPad - 8.dp.toPx()
                                val count = series.size.coerceAtLeast(1)
                                val colW = w / count
                                val barW = (colW * 0.44f).coerceAtMost(24.dp.toPx())

                                series.forEachIndexed { i, (_, value) ->
                                    val x = i * colW + (colW - barW) / 2f
                                    val isSel = i == safeIdx
                                    if (isSel) {
                                        drawRoundRect(
                                            color = mint.copy(alpha = if (isDark) 0.12f else 0.08f),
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
                                            isSel -> mint
                                            else -> mint.copy(alpha = 0.48f)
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
                                series.forEachIndexed { idx, (lbl, _) ->
                                    val isSel = idx == safeIdx
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { selectedMonthIdx = idx },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSel) mint.copy(alpha = if (isDark) 0.20f else 0.14f) else Color.Transparent,
                                        border = if (isSel) BorderStroke(0.7.dp, mint.copy(alpha = 0.45f)) else null
                                    ) {
                                        Text(
                                            text = lbl,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSel) mint else MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else if (hasBreakdown) {
                        val palette = listOf(mint, sky, indigo, amber, coral)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (personBreakdown.size >= 2) {
                                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Text(
                                        text = "AİLE KATKI PAYI (FİLTRELEMEK İÇİN DOKUN)",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape)
                                            .background(trackColor),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        personBreakdown.forEachIndexed { idx, (_, _, ratio) ->
                                            val c = palette[idx % palette.size]
                                            Box(
                                                modifier = Modifier
                                                    .weight(ratio.coerceAtLeast(0.02f))
                                                    .fillMaxHeight()
                                                    .background(c)
                                            )
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        personBreakdown.forEachIndexed { idx, (person, sum, ratio) ->
                                            val c = palette[idx % palette.size]
                                            val isSelected = selectedPerson == person
                                            Surface(
                                                onClick = { onTogglePersonFilter(person) },
                                                shape = RoundedCornerShape(9.dp),
                                                color = if (isSelected) c.copy(alpha = 0.22f) else stripBg,
                                                border = BorderStroke(
                                                    0.8.dp,
                                                    if (isSelected) c else dividerColor
                                                )
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(c))
                                                    Text(
                                                        text = "$person %${(ratio * 100).toInt()} · ${if (isBalanceHidden) "••••" else format.format(sum)}",
                                                        fontSize = 11.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSelected) c else MaterialTheme.colorScheme.onSurface,
                                                        softWrap = false,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (categoryBreakdown.isNotEmpty()) {
                                    HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                                }
                            }

                            if (categoryBreakdown.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "GELİR KAYNAKLARI",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    categoryBreakdown.take(5).forEachIndexed { idx, (cat, amount, ratio) ->
                                        val color = palette[idx % palette.size]
                                        val isCatSelected = selectedCategory == cat
                                        Surface(
                                            onClick = { onToggleCategoryFilter(cat) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isCatSelected) color.copy(alpha = 0.14f) else Color.Transparent,
                                            border = if (isCatSelected) BorderStroke(0.7.dp, color.copy(alpha = 0.5f)) else null
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = if (isCatSelected) 8.dp else 2.dp, vertical = 4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
                                                        Text(
                                                            text = cat,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontSize = 12.5.sp,
                                                            fontWeight = if (isCatSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                            color = if (isCatSelected) color else MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Text(
                                                        text = "%${(ratio * 100).toInt()} · ${if (isBalanceHidden) "••••" else format.format(amount)}",
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = color,
                                                        softWrap = false,
                                                        maxLines = 1
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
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
private fun MiniDeckTab(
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
private fun TrendKpiCell(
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
 * Differentiated Monthly Income Ledger Card with an emerald-tinted header band,
 * recessed income rows with mini calendar date badges, Sabit tag, tap-to-edit,
 * and quick ⋮ menu for Repeat Today & Delete.
 */
@Composable
fun IncomeMonthLedgerCard(
    headerTitle: String,
    headerCountText: String,
    headerTotalText: String,
    transactions: List<Transaction>,
    format: NumberFormat,
    isBalanceHidden: Boolean,
    onEdit: ((Transaction) -> Unit)?,
    onDelete: ((Transaction) -> Unit)?,
    onRepeat: ((Transaction) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val cardBg = if (isDark) Color(0xFF121826) else Color.White
    val rowWellBg = if (isDark) Color(0xFF0D131F) else Color(0xFFF8FAFC)
    val borderColor = if (isDark) Color(0xFF222E44) else Color(0xFFCBD5E1)
    val dividerColor = if (isDark) Color(0xFF1F2B40) else Color(0xFFE2E8F0)

    val daySdf = remember { SimpleDateFormat("dd", Locale("tr", "TR")) }
    val monSdf = remember { SimpleDateFormat("MMM", Locale("tr", "TR")) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(0.9.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Emerald-Tinted Month Header Band
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                mint.copy(alpha = if (isDark) 0.14f else 0.09f),
                                mint.copy(alpha = if (isDark) 0.03f else 0.01f)
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(mint)
                    )
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.65f else 0.85f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = headerCountText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                        )
                    }
                }

                Surface(
                    color = mint.copy(alpha = if (isDark) 0.18f else 0.12f),
                    shape = RoundedCornerShape(7.dp)
                ) {
                    Text(
                        text = headerTotalText,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = mint,
                        softWrap = false,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            HorizontalDivider(thickness = 0.7.dp, color = dividerColor)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                transactions.forEach { tx ->
                    IncomeLedgerRowCard(
                        tx = tx,
                        dayText = daySdf.format(Date(tx.timestamp)),
                        monthText = monSdf.format(Date(tx.timestamp)).uppercase(Locale("tr", "TR")),
                        amountText = if (isBalanceHidden) "••••" else "+${format.format(tx.amount)}",
                        mint = mint,
                        rowBg = rowWellBg,
                        dividerColor = dividerColor,
                        isDark = isDark,
                        onEdit = onEdit,
                        onDelete = onDelete,
                        onRepeat = onRepeat
                    )
                }
            }
        }
    }
}

@Composable
private fun IncomeLedgerRowCard(
    tx: Transaction,
    dayText: String,
    monthText: String,
    amountText: String,
    mint: Color,
    rowBg: Color,
    dividerColor: Color,
    isDark: Boolean,
    onEdit: ((Transaction) -> Unit)?,
    onDelete: ((Transaction) -> Unit)?,
    onRepeat: ((Transaction) -> Unit)?
) {
    var expandedMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)
    val isRegular = remember(tx) { isRegularIncomeTx(tx) }
    val hasMenuActions = onEdit != null || onDelete != null || onRepeat != null

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .clickable(enabled = onEdit != null || hasMenuActions) {
                if (onEdit != null) onEdit(tx) else expandedMenu = true
            }
            .testTag("income_row_${tx.id}"),
        shape = RoundedCornerShape(13.dp),
        color = rowBg,
        border = BorderStroke(0.7.dp, dividerColor.copy(alpha = 0.85f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mini Calendar Date Badge
            Column(
                modifier = Modifier
                    .width(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(mint.copy(alpha = if (isDark) 0.16f else 0.11f))
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = dayText,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = mint,
                    lineHeight = 14.sp
                )
                Text(
                    text = monthText,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = mint.copy(alpha = 0.85f),
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = tx.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isRegular) {
                        Surface(
                            color = sky.copy(alpha = if (isDark) 0.18f else 0.12f),
                            shape = RoundedCornerShape(5.dp)
                        ) {
                            Text(
                                text = "Sabit",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = sky,
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                val meta = buildString {
                    if (tx.category.isNotBlank() && !tx.category.equals(tx.title, ignoreCase = true)) {
                        append(tx.category)
                    }
                    if (!tx.person.isNullOrBlank()) {
                        if (isNotEmpty()) append(" · ")
                        append(tx.person)
                    }
                }
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = amountText,
                style = TabularAmountStyle,
                fontSize = 13.5.sp,
                color = mint,
                softWrap = false,
                maxLines = 1
            )

            if (hasMenuActions) {
                Box {
                    IconButton(
                        onClick = { expandedMenu = true },
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("income_row_menu_${tx.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "İşlem Seçenekleri",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = expandedMenu,
                        onDismissRequest = { expandedMenu = false }
                    ) {
                        if (onEdit != null) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                text = { Text("Düzenle") },
                                onClick = {
                                    expandedMenu = false
                                    onEdit(tx)
                                }
                            )
                        }
                        if (onRepeat != null) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Replay, contentDescription = null, tint = mint, modifier = Modifier.size(18.dp)) },
                                text = { Text("Bugüne Tekrarla") },
                                onClick = {
                                    expandedMenu = false
                                    onRepeat(tx)
                                }
                            )
                        }
                        if (onDelete != null) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                                text = { Text("Sil", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    expandedMenu = false
                                    showDeleteConfirm = true
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            shape = RoundedCornerShape(22.dp),
            title = { Text("Gelir Kaydını Sil", fontWeight = FontWeight.Bold) },
            text = { Text("\"${tx.title}\" kaydını silmek istediğinize emin misiniz?") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(tx)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Sil", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("İptal") }
            }
        )
    }
}
