package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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

/**
 * Executive Private-Banking Payment Cockpit Hero Card.
 * Deep obsidian metallic surface with semantic crimson/amber/emerald glow,
 * proportional paid vs pending vs overdue progress bar, and 3 tappable glass KPI tiles.
 */
@Composable
fun PaymentExecutiveHeroCard(
    monthLabel: String,
    thisMonthUnpaidTotal: Double,
    thisMonthUnpaidCount: Int,
    thisMonthPaidTotal: Double,
    thisMonthPaidCount: Int,
    pastDueTotal: Double,
    pastDueCount: Int,
    dueSoonCount: Int,
    progressPct: Int,
    isHidden: Boolean,
    onToggleVisibility: () -> Unit,
    onSelectFilter: (String) -> Unit,
    format: NumberFormat,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val mint = Color(0xFF34D399)
    val coral = Color(0xFFFB7185)
    val amber = Color(0xFFFBBF24)
    val sky = Color(0xFF38BDF8)
    val subtleText = Color(0xFFA3B4CA)
    val primaryText = Color(0xFFF8FAFC)
    val trackBg = Color.White.copy(alpha = 0.11f)

    val totalObligation = thisMonthPaidTotal + thisMonthUnpaidTotal + pastDueTotal
    val totalRemaining = thisMonthUnpaidTotal + pastDueTotal
    val isAllClear = totalRemaining <= 0.0

    val paidRatio by animateFloatAsState(
        targetValue = if (totalObligation > 0.0) (thisMonthPaidTotal / totalObligation).toFloat().coerceIn(0f, 1f) else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "payHeroPaidRatio"
    )
    val unpaidRatio by animateFloatAsState(
        targetValue = if (totalObligation > 0.0) (thisMonthUnpaidTotal / totalObligation).toFloat().coerceIn(0f, 1f - paidRatio) else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "payHeroUnpaidRatio"
    )
    val pastDueRatio = if (totalObligation > 0.0) (1f - paidRatio - unpaidRatio).coerceAtLeast(0f) else 0f

    val primaryGlow = when {
        isAllClear -> mint
        pastDueTotal > 0.0 -> coral
        else -> amber
    }

    val cardGradient = when {
        isAllClear -> Brush.linearGradient(
            colors = listOf(Color(0xFF0A2622), Color(0xFF0E1F2F), Color(0xFF0B1422)),
            start = Offset(0f, 0f),
            end = Offset(900f, 600f)
        )
        pastDueTotal > 0.0 -> Brush.linearGradient(
            colors = listOf(Color(0xFF28121B), Color(0xFF1A1629), Color(0xFF0E1424)),
            start = Offset(0f, 0f),
            end = Offset(900f, 600f)
        )
        else -> Brush.linearGradient(
            colors = listOf(Color(0xFF231A12), Color(0xFF161A2C), Color(0xFF0D1423)),
            start = Offset(0f, 0f),
            end = Offset(900f, 600f)
        )
    }

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            primaryGlow.copy(alpha = if (isDark) 0.50f else 0.60f),
            Color.White.copy(alpha = 0.14f),
            mint.copy(alpha = 0.30f)
        )
    )

    val (statusLabel, statusColor) = when {
        isAllClear && thisMonthPaidCount > 0 -> "Tümü Ödendi ✓" to mint
        isAllClear -> "Plan Temiz" to sky
        pastDueCount > 0 -> "$pastDueCount Geciken" to coral
        dueSoonCount > 0 -> "$dueSoonCount Yaklaşıyor" to amber
        else -> "%$progressPct Ödendi" to mint
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("payments_hero_card"),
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
                            colors = listOf(primaryGlow.copy(alpha = 0.18f), Color.Transparent),
                            center = Offset(size.width * 0.88f, size.height * 0.12f),
                            radius = size.width * 0.56f
                        ),
                        radius = size.width * 0.56f,
                        center = Offset(size.width * 0.88f, size.height * 0.12f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(mint.copy(alpha = 0.09f), Color.Transparent),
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
                            text = if (pastDueTotal > 0.0) "TOPLAM KALAN YÜK" else "BU AY KALAN",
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
                                text = monthLabel,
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
                        Surface(
                            color = statusColor.copy(alpha = 0.18f),
                            border = BorderStroke(0.6.dp, statusColor.copy(alpha = 0.42f)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(statusColor)
                                )
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable { onToggleVisibility() }
                                .testTag("payments_visibility_toggle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Tutarları Gizle veya Göster",
                                tint = Color(0xFFCBD5E1),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 2. Hero Amount + Completion Ratio Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = if (isHidden) "•••••••• ₺" else format.format(totalRemaining),
                        style = TabularHeroStyle,
                        fontSize = 33.sp,
                        lineHeight = 38.sp,
                        color = when {
                            isHidden -> primaryText
                            isAllClear -> mint
                            pastDueTotal > 0.0 -> coral
                            else -> primaryText
                        },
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
                            text = "%$progressPct tamam",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (progressPct >= 100) mint else Color(0xFFCBD5E1),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // 3. Compact Insight Line
                val insightText = when {
                    isHidden -> "Gizlilik modu aktif • ${thisMonthUnpaidCount + pastDueCount} bekleyen kalem"
                    isAllClear && thisMonthPaidCount > 0 -> "Bu ayki $thisMonthPaidCount ödemenin tamamı kapatıldı"
                    isAllClear -> "Bu ay bekleyen veya geciken ödeme bulunmuyor"
                    pastDueCount > 0 -> "Geçmiş aydan $pastDueCount geciken + bu aydan $thisMonthUnpaidCount bekleyen ödeme"
                    dueSoonCount > 0 -> "Önümüzdeki 3 gün içinde vadesi gelen $dueSoonCount ödeme var"
                    else -> "Bu ay $thisMonthUnpaidCount bekleyen · $thisMonthPaidCount tamamlanan kalem"
                }
                Text(
                    text = insightText,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.5.sp,
                    color = subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))

                // 4. Segmented Progress Track (Paid / This Month Unpaid / Past Due)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(trackBg)
                ) {
                    if (totalObligation > 0.0) {
                        if (paidRatio > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(paidRatio.coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .background(mint)
                            )
                        }
                        if (unpaidRatio > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(unpaidRatio.coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .background(amber)
                            )
                        }
                        if (pastDueRatio > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(pastDueRatio.coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .background(coral)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 5. Three Recessed Interactive Glass KPI Tiles (Tap to Filter!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentHeroGlassTile(
                        label = "Ödenen ($thisMonthPaidCount)",
                        value = if (isHidden) "••••" else format.format(thisMonthPaidTotal),
                        accent = mint,
                        onClick = { onSelectFilter("Ödenenler") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("payments_hero_paid_tile")
                    )
                    PaymentHeroGlassTile(
                        label = "Bekleyen ($thisMonthUnpaidCount)",
                        value = if (isHidden) "••••" else format.format(thisMonthUnpaidTotal),
                        accent = amber,
                        onClick = { onSelectFilter("Bekleyenler") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("payments_hero_unpaid_tile")
                    )
                    if (pastDueCount > 0) {
                        PaymentHeroGlassTile(
                            label = "Geciken ($pastDueCount)",
                            value = if (isHidden) "••••" else format.format(pastDueTotal),
                            accent = coral,
                            onClick = { onSelectFilter("Gecikenler") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("payments_hero_overdue_tile")
                        )
                    } else {
                        PaymentHeroGlassTile(
                            label = "Ay Toplam",
                            value = if (isHidden) "••••" else format.format(thisMonthPaidTotal + thisMonthUnpaidTotal),
                            accent = sky,
                            onClick = { onSelectFilter("Tümü") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("payments_hero_total_tile")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentHeroGlassTile(
    label: String,
    value: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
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
                color = Color(0xFFF8FAFC),
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Collapsible Expense Analytics Deck for PaymentsScreen.
 * Tab 0 ("Dağılım"): Tappable category bars + person share chips that cross-filter the bill list.
 * Tab 1 ("6A Trend"): Interactive 6-month spending bar chart with dashed 6-month average line.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentAnalyticsDeckCard(
    sixMonthSeries: List<Pair<String, Double>>,
    categoryBreakdown: List<Triple<String, Double, Float>>,
    personBreakdown: List<Triple<String, Double, Float>>,
    selectedCategory: String?,
    selectedPerson: String?,
    onToggleCategoryFilter: (String) -> Unit,
    onTogglePersonFilter: (String) -> Unit,
    isHidden: Boolean,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    format: NumberFormat,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val amber = if (isDark) CyberNeonOrange else Color(0xFFD97706)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)
    val indigo = if (isDark) CyberNeonPurple else Color(0xFF6366F1)
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)

    val cardBg = if (isDark) Color(0xFF121826) else Color.White
    val headerBg = if (isDark) Color(0xFF161F31) else Color(0xFFF8FAFC)
    val stripBg = if (isDark) Color(0xFF0C111C) else Color(0xFFF1F5F9)
    val borderColor = if (isDark) Color(0xFF222E44) else Color(0xFFCBD5E1)
    val dividerColor = if (isDark) Color(0xFF1F2B40) else Color(0xFFE2E8F0)
    val trackColor = if (isDark) Color(0xFF1C2538) else Color(0xFFE2E8F0)

    val hasBreakdown = categoryBreakdown.isNotEmpty() || personBreakdown.size >= 2
    val hasTrend = sixMonthSeries.any { it.second > 0.0 }
    if (!hasBreakdown && !hasTrend) return

    var activeTab by remember(hasBreakdown, hasTrend) {
        mutableIntStateOf(if (hasBreakdown) 0 else 1)
    }
    var selectedMonthIdx by remember(sixMonthSeries.size) {
        mutableIntStateOf((sixMonthSeries.size - 1).coerceAtLeast(0))
    }

    val topCat = categoryBreakdown.firstOrNull()
    val nonZeroAvg = remember(sixMonthSeries) {
        val active = sixMonthSeries.map { it.second }.filter { it > 0.0 }
        if (active.isNotEmpty()) active.average() else 0.0
    }
    val maxVal = remember(sixMonthSeries, nonZeroAvg) {
        maxOf(sixMonthSeries.maxOfOrNull { it.second } ?: 1.0, nonZeroAvg).coerceAtLeast(1.0)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("payments_analytics_deck"),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(0.9.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Differentiated Header Band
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
                            .background(coral.copy(alpha = if (isDark) 0.18f else 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PieChart,
                            contentDescription = null,
                            tint = coral,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ödeme Analizi",
                            style = MaterialTheme.typography.titleSmall,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        if (!isExpanded && topCat != null) {
                            Text(
                                text = "En büyük pay: ${topCat.first} (%${(topCat.third * 100).toInt()})",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    if (isExpanded && hasBreakdown && hasTrend) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(stripBg)
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            PaymentMiniTab("Dağılım", activeTab == 0, coral, isDark) { activeTab = 0 }
                            PaymentMiniTab("6A Trend", activeTab == 1, amber, isDark) { activeTab = 1 }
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

                    if (activeTab == 0 && hasBreakdown) {
                        val palette = listOf(coral, amber, sky, indigo, mint)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            if (categoryBreakdown.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Text(
                                        text = "BU AY KATEGORİ DAĞILIMI (FİLTRELEMEK İÇİN DOKUN)",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    categoryBreakdown.take(5).forEachIndexed { idx, (cat, amount, ratio) ->
                                        val color = palette[idx % palette.size]
                                        val isSel = selectedCategory == cat
                                        Surface(
                                            onClick = { onToggleCategoryFilter(cat) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSel) color.copy(alpha = 0.14f) else Color.Transparent,
                                            border = if (isSel) BorderStroke(0.7.dp, color.copy(alpha = 0.5f)) else null
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = if (isSel) 8.dp else 2.dp, vertical = 4.dp)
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
                                                            fontSize = 12.sp,
                                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                                                            color = if (isSel) color else MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Text(
                                                        text = "%${(ratio * 100).toInt()} · ${if (isHidden) "••••" else format.format(amount)}",
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontSize = 11.sp,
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

                            if (personBreakdown.size >= 2) {
                                if (categoryBreakdown.isNotEmpty()) {
                                    HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Text(
                                        text = "KİŞİ BAZLI ÖDEMELER",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        personBreakdown.forEachIndexed { idx, (person, sum, ratio) ->
                                            val c = palette[idx % palette.size]
                                            val isSel = selectedPerson == person
                                            Surface(
                                                onClick = { onTogglePersonFilter(person) },
                                                shape = RoundedCornerShape(9.dp),
                                                color = if (isSel) c.copy(alpha = 0.22f) else stripBg,
                                                border = BorderStroke(0.8.dp, if (isSel) c else dividerColor)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Box(modifier = Modifier.size(6.5.dp).clip(CircleShape).background(c))
                                                    Text(
                                                        text = "$person %${(ratio * 100).toInt()} · ${if (isHidden) "••••" else format.format(sum)}",
                                                        fontSize = 11.sp,
                                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSel) c else MaterialTheme.colorScheme.onSurface,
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
                    } else if (hasTrend) {
                        val safeIdx = selectedMonthIdx.coerceIn(0, sixMonthSeries.lastIndex)
                        val (selLabel, selVal) = sixMonthSeries[safeIdx]
                        val diffPct = if (nonZeroAvg > 0.0) ((selVal - nonZeroAvg) / nonZeroAvg) * 100.0 else 0.0
                        // For expenses, below average is favorable (mint), above average is caution (coral)
                        val isBelowAvg = diffPct <= 0.0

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
                                PaymentTrendKpi(
                                    label = "$selLabel Gideri",
                                    value = if (isHidden) "••••" else format.format(selVal),
                                    color = coral,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(modifier = Modifier.width(0.8.dp).height(22.dp).background(dividerColor))
                                PaymentTrendKpi(
                                    label = "6 Ay Ort.",
                                    value = if (isHidden) "••••" else format.format(nonZeroAvg),
                                    color = sky,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(modifier = Modifier.width(0.8.dp).height(22.dp).background(dividerColor))
                                PaymentTrendKpi(
                                    label = "Ort. Farkı",
                                    value = if (isHidden || nonZeroAvg <= 0.0) "—"
                                    else String.format(Locale("tr"), "%s%.0f%%", if (diffPct >= 0) "+" else "", diffPct),
                                    color = if (isBelowAvg) mint else coral,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            val avgLineColor = sky.copy(alpha = 0.65f)
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(84.dp)
                            ) {
                                val w = size.width
                                val h = size.height
                                val bottomPad = 4.dp.toPx()
                                val usableH = h - bottomPad - 8.dp.toPx()
                                val count = sixMonthSeries.size.coerceAtLeast(1)
                                val colW = w / count
                                val barW = (colW * 0.44f).coerceAtMost(24.dp.toPx())

                                sixMonthSeries.forEachIndexed { i, (_, value) ->
                                    val x = i * colW + (colW - barW) / 2f
                                    val isSel = i == safeIdx
                                    if (isSel) {
                                        drawRoundRect(
                                            color = coral.copy(alpha = if (isDark) 0.13f else 0.09f),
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
                                            isSel -> coral
                                            else -> coral.copy(alpha = 0.48f)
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
                                sixMonthSeries.forEachIndexed { idx, (lbl, _) ->
                                    val isSel = idx == safeIdx
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { selectedMonthIdx = idx },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSel) coral.copy(alpha = if (isDark) 0.20f else 0.14f) else Color.Transparent,
                                        border = if (isSel) BorderStroke(0.7.dp, coral.copy(alpha = 0.45f)) else null
                                    ) {
                                        Text(
                                            text = lbl,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSel) coral else MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun PaymentMiniTab(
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
private fun PaymentTrendKpi(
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
 * Differentiated Payment Section Ledger Card.
 * Features a tinted header band with semantic icon & total badge, optional collapse toggle,
 * recessed bill rows with mini calendar date badges, clear urgency labels, tap-to-edit,
 * bold 1-tap "Öde" / "Ödendi" toggle buttons, and compact ⋮ menu for Delete/Edit.
 */
@Composable
fun PaymentSectionLedgerCard(
    title: String,
    count: Int,
    totalText: String,
    accentColor: Color,
    transactions: List<Transaction>,
    isPaidSection: Boolean,
    forcePastDue: Boolean,
    todayStart: Long,
    format: NumberFormat,
    isHidden: Boolean,
    collapsible: Boolean = false,
    initiallyExpanded: Boolean = true,
    onTogglePaid: (Transaction, Boolean) -> Unit,
    onEdit: ((Transaction) -> Unit)?,
    onRequestDelete: (Transaction) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current
    val daySdf = remember { SimpleDateFormat("dd", Locale("tr", "TR")) }
    val monSdf = remember { SimpleDateFormat("MMM", Locale("tr", "TR")) }

    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val amber = if (isDark) CyberNeonOrange else Color(0xFFD97706)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)

    val cardBg = if (isDark) Color(0xFF131A28) else Color.White
    val rowWellBg = if (isDark) Color(0xFF0D131F) else Color(0xFFF8FAFC)
    val dividerColor = if (isDark) Color(0xFF1F2B40) else Color(0xFFE2E8F0)

    var isExpanded by remember(title, initiallyExpanded) { mutableStateOf(initiallyExpanded) }

    val headerIcon = when {
        forcePastDue -> Icons.Rounded.NotificationsActive
        isPaidSection -> Icons.Rounded.Verified
        else -> Icons.Rounded.EventNote
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(
            width = if (forcePastDue) 1.1.dp else 0.9.dp,
            color = accentColor.copy(alpha = if (forcePastDue) 0.48f else if (isDark) 0.30f else 0.32f)
        ),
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
                                accentColor.copy(alpha = if (isDark) 0.16f else 0.10f),
                                accentColor.copy(alpha = if (isDark) 0.04f else 0.02f)
                            )
                        )
                    )
                    .clickable(enabled = collapsible) { isExpanded = !isExpanded }
                    .padding(horizontal = 13.dp, vertical = 10.dp),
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
                            .clip(RoundedCornerShape(8.dp))
                            .background(accentColor.copy(alpha = if (isDark) 0.22f else 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = headerIcon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        color = accentColor.copy(alpha = if (isDark) 0.20f else 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "$count",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = accentColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = totalText,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            softWrap = false,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (collapsible) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (isExpanded) "Daralt" else "Genişlet",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = !collapsible || isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(thickness = 0.7.dp, color = dividerColor)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 9.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        transactions.forEach { tx ->
                            val isPaid = isPaidSection || tx.isPaid
                            val daysDiff = ((tx.timestamp - todayStart) / 86_400_000L).toInt()
                            val isOverdue = !isPaid && (forcePastDue || tx.timestamp < todayStart)
                            val isDueSoon = !isPaid && !isOverdue && daysDiff <= 3

                            val badgeColor = when {
                                isPaid -> mint
                                isOverdue -> coral
                                isDueSoon -> amber
                                else -> sky
                            }
                            val statusTag = when {
                                isPaid -> "Ödendi"
                                isOverdue -> "${(-daysDiff).coerceAtLeast(1)} gün gecikti"
                                daysDiff == 0 -> "Bugün son gün"
                                daysDiff == 1 -> "Yarın"
                                else -> "$daysDiff gün kaldı"
                            }

                            var showMenu by remember(tx.id) { mutableStateOf(false) }

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .clickable {
                                        if (onEdit != null) onEdit(tx) else onTogglePaid(tx, !tx.isPaid)
                                    }
                                    .testTag("payment_row_${tx.id}"),
                                shape = RoundedCornerShape(13.dp),
                                color = rowWellBg,
                                border = BorderStroke(
                                    0.7.dp,
                                    if (isOverdue) coral.copy(alpha = 0.34f) else dividerColor.copy(alpha = 0.9f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Mini Calendar Date Badge
                                    Column(
                                        modifier = Modifier
                                            .width(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(badgeColor.copy(alpha = if (isDark) 0.18f else 0.12f))
                                            .padding(vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = daySdf.format(Date(tx.timestamp)),
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 13.5.sp,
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
                                            color = if (isPaid) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                                            else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = statusTag,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeColor,
                                                softWrap = false,
                                                maxLines = 1
                                            )
                                            val metaExtra = buildString {
                                                if (tx.category.isNotBlank() && !tx.category.equals(tx.title, ignoreCase = true)) {
                                                    append("· ")
                                                    append(tx.category)
                                                }
                                                if (!tx.person.isNullOrBlank()) {
                                                    if (isNotEmpty()) append(" ")
                                                    append("· ")
                                                    append(tx.person)
                                                }
                                            }
                                            if (metaExtra.isNotEmpty()) {
                                                Text(
                                                    text = metaExtra,
                                                    fontSize = 10.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = if (isHidden) "••••" else format.format(tx.amount),
                                            style = TabularAmountStyle,
                                            fontSize = 13.5.sp,
                                            color = when {
                                                isPaid -> mint
                                                isOverdue -> coral
                                                else -> MaterialTheme.colorScheme.onSurface
                                            },
                                            softWrap = false,
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Surface(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onTogglePaid(tx, !tx.isPaid)
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isPaid) {
                                                mint.copy(alpha = if (isDark) 0.18f else 0.12f)
                                            } else {
                                                mint
                                            },
                                            border = if (isPaid) BorderStroke(0.7.dp, mint.copy(alpha = 0.42f)) else null,
                                            modifier = Modifier.testTag("payment_toggle_${tx.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = if (isPaid) "Ödendi" else "Öde",
                                                    tint = if (isPaid) mint else if (isDark) Color(0xFF031B12) else Color.White,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = if (isPaid) "Ödendi" else "Öde",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (isPaid) mint else if (isDark) Color(0xFF031B12) else Color.White,
                                                    softWrap = false,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }

                                    Box {
                                        IconButton(
                                            onClick = { showMenu = true },
                                            modifier = Modifier
                                                .size(28.dp)
                                                .testTag("payment_more_${tx.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MoreVert,
                                                contentDescription = "Seçenekler",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = showMenu,
                                            onDismissRequest = { showMenu = false }
                                        ) {
                                            DropdownMenuItem(
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = if (isPaid) Icons.Rounded.RadioButtonUnchecked else Icons.Rounded.CheckCircle,
                                                        contentDescription = null,
                                                        tint = mint,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                text = { Text(if (isPaid) "Ödenmedi İşaretle" else "Ödendi İşaretle") },
                                                onClick = {
                                                    showMenu = false
                                                    onTogglePaid(tx, !tx.isPaid)
                                                }
                                            )
                                            if (onEdit != null) {
                                                DropdownMenuItem(
                                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                    text = { Text("Düzenle") },
                                                    onClick = {
                                                        showMenu = false
                                                        onEdit(tx)
                                                    }
                                                )
                                            }
                                            DropdownMenuItem(
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Rounded.DeleteOutline,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                text = { Text("Sil", color = MaterialTheme.colorScheme.error) },
                                                onClick = {
                                                    showMenu = false
                                                    onRequestDelete(tx)
                                                }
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
