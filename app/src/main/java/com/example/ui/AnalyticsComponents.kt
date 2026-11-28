package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

data class AnalyticsCategoryItem(
    val name: String,
    val amount: Double,
    val count: Int,
    val color: Color,
    val subtitle: String? = null
)

data class AnalyticsMonthPoint(
    val label: String,
    val income: Double,
    val expense: Double,
    val saving: Double
) {
    val net: Double get() = income - expense - saving
}

/**
 * Top 3-tab segmented switcher for Analiz (Genel Bakış · Kişi · Aylık Kıyas).
 */
@Composable
fun AnalyticsSegmentedTopBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val borderColor = if (isDark) CyberBorderStroke else Color(0xFFD8E1EC)
    val containerBg = if (isDark) Color(0xFF141C2B) else Color.White

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(15.dp),
        color = containerBg,
        border = BorderStroke(0.9.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 1.5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val tabs = listOf(
                Triple(0, "Genel Bakış", Icons.Rounded.PieChart),
                Triple(1, "Kişi", Icons.Rounded.Groups),
                Triple(2, "Aylık Kıyas", Icons.AutoMirrored.Rounded.TrendingUp)
            )
            tabs.forEach { (index, title, icon) ->
                val isSelected = selectedTab == index
                val activeBg = if (isDark) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.primary
                val contentColor = when {
                    isSelected && isDark -> MaterialTheme.colorScheme.primary
                    isSelected -> MaterialTheme.colorScheme.onPrimary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(
                    onClick = { onSelectTab(index) },
                    shape = RoundedCornerShape(11.dp),
                    color = if (isSelected) activeBg else Color.Transparent,
                    border = if (isSelected && isDark) BorderStroke(0.7.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) else null,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .testTag("analytics_tab_$index")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = contentColor
                        )
                    }
                }
            }
        }
    }
}

/**
 * Executive Cashflow & Weighted Financial Health Hero Card.
 * Deep metallic obsidian-emerald vault surface with smooth 0–100 health score,
 * proportional allocation bar, and 3 recessed glass KPI tiles.
 */
@Composable
fun AnalyticsExecutiveHealthHero(
    periodLabel: String,
    income: Double,
    expense: Double,
    saving: Double,
    paidExpenseRatio: Double,
    currencyFormat: NumberFormat,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val netBalance = income - expense - saving

    val mint = Color(0xFF34D399)
    val coral = Color(0xFFFB7185)
    val sky = Color(0xFF38BDF8)
    val amber = Color(0xFFFBBF24)
    val subtleText = Color(0xFFA3B4CA)
    val primaryText = Color(0xFFF8FAFC)

    // Transparent weighted 0–100 Financial Health Score:
    // 50 pts: Expense/Income discipline (<=50% full 50, >=100% 0)
    // 35 pts: Saving/Income rate (>=25% full 35)
    // 15 pts: Payment completion discipline (paidExpenseRatio * 15)
    val healthScore = remember(income, expense, saving, paidExpenseRatio) {
        if (income <= 0.0 && expense <= 0.0 && saving <= 0.0) {
            0
        } else if (income <= 0.0) {
            15
        } else {
            val expRatio = (expense / income).coerceIn(0.0, 1.2)
            val expPts = ((1.0 - expRatio) / 0.5).coerceIn(0.0, 1.0) * 50.0
            val savRatio = (saving / income).coerceIn(0.0, 0.5)
            val savPts = (savRatio / 0.25).coerceIn(0.0, 1.0) * 35.0
            val payPts = paidExpenseRatio.coerceIn(0.0, 1.0) * 15.0
            (expPts + savPts + payPts).toInt().coerceIn(5, 100)
        }
    }

    val healthColor = when {
        healthScore >= 80 -> mint
        healthScore >= 60 -> sky
        healthScore >= 40 -> amber
        healthScore > 0 -> coral
        else -> subtleText
    }
    val healthLabel = when {
        healthScore >= 85 -> "Mükemmel"
        healthScore >= 70 -> "Güçlü"
        healthScore >= 50 -> "Dengeli"
        healthScore >= 30 -> "Dikkat"
        healthScore > 0 -> "Riskli"
        else -> "Veri Yok"
    }

    val expPctOfIncome = if (income > 0) ((expense / income) * 100).toInt().coerceIn(0, 999) else 0
    val savPctOfIncome = if (income > 0) ((saving / income) * 100).toInt().coerceIn(0, 999) else 0

    val totalBase = maxOf(income, expense + saving).coerceAtLeast(1.0)
    val expBar = (expense / totalBase).toFloat().coerceIn(0f, 1f)
    val savBar = (saving / totalBase).toFloat().coerceIn(0f, 1f - expBar)
    val remBar = (1f - expBar - savBar).coerceAtLeast(0f)

    val cardGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF0E1F26),
            Color(0xFF111B2D),
            Color(0xFF09131F)
        ),
        start = Offset(0f, 0f),
        end = Offset(900f, 580f)
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            healthColor.copy(alpha = if (isDark) 0.52f else 0.62f),
            Color.White.copy(alpha = 0.14f),
            sky.copy(alpha = 0.34f)
        )
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("analytics_health_hero"),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderBrush),
        shadowElevation = if (isDark) 4.dp else 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardGradient)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(healthColor.copy(alpha = 0.18f), Color.Transparent),
                            center = Offset(size.width * 0.88f, size.height * 0.14f),
                            radius = size.width * 0.56f
                        ),
                        radius = size.width * 0.56f,
                        center = Offset(size.width * 0.88f, size.height * 0.14f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(sky.copy(alpha = 0.11f), Color.Transparent),
                            center = Offset(size.width * 0.12f, size.height * 0.90f),
                            radius = size.width * 0.45f
                        ),
                        radius = size.width * 0.45f,
                        center = Offset(size.width * 0.12f, size.height * 0.90f)
                    )
                }
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header Row + Health Score Badge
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
                            text = "NET NAKİT AKIŞI",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp,
                            color = subtleText,
                            maxLines = 1,
                            softWrap = false
                        )
                        Surface(
                            color = Color.White.copy(alpha = 0.09f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = periodLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFCBD5E1),
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Surface(
                        color = healthColor.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(0.7.dp, healthColor.copy(alpha = 0.42f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = healthColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (healthScore > 0) "Skor $healthScore · $healthLabel" else healthLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = healthColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Main Net Flow Number
                Text(
                    text = "${if (netBalance > 0) "+" else ""}${currencyFormat.format(netBalance)}",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontFeatureSettings = "tnum",
                        fontSize = 31.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.8).sp
                    ),
                    color = primaryText,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Proportional Allocation Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.11f)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (expBar > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(expBar.coerceAtLeast(0.03f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(coral)
                        )
                    }
                    if (savBar > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(savBar.coerceAtLeast(0.03f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(sky)
                        )
                    }
                    if (remBar > 0f && income > 0) {
                        Box(
                            modifier = Modifier
                                .weight(remBar.coerceAtLeast(0.03f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(mint)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 3 Recessed Glass KPI Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnalyticsHeroGlassTile(
                        label = "Gelir",
                        value = currencyFormat.format(income),
                        sub = if (income > 0) "Taban %100" else "—",
                        accent = mint,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsHeroGlassTile(
                        label = "Gider",
                        value = currencyFormat.format(expense),
                        sub = if (income > 0) "Gelirin %$expPctOfIncome'i" else "—",
                        accent = coral,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsHeroGlassTile(
                        label = "Birikim",
                        value = currencyFormat.format(saving),
                        sub = if (income > 0) "Oran %$savPctOfIncome" else "—",
                        accent = sky,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalyticsHeroGlassTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(13.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.10f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(accent))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8),
                    maxLines = 1
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontFeatureSettings = "tnum",
                    fontSize = 13.sp
                ),
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color(0xFFCBD5E1).copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 2x2 Scannable Executive Pulse KPI Grid for Genel Bakış.
 * Replaces verbose prose rows with structured high-contrast metric cards.
 */
@Composable
fun AnalyticsPulseKpiGrid(
    dailyBurnRate: Double,
    projectedMonthEnd: Double?,
    isWithinBudget: Boolean?,
    prevMonthDiffPct: Int?,
    prevMonthExpense: Double,
    topExpenseCategory: String?,
    topExpenseAmount: Double,
    topExpenseSharePct: Int,
    unpaidCount: Int,
    unpaidTotal: Double,
    currencyFormat: NumberFormat,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)
    val amber = if (isDark) CyberNeonOrange else Color(0xFFD97706)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Tile 1: Günlük Hız & Ay Sonu Tahmini
            val burnSub = if (projectedMonthEnd != null && projectedMonthEnd > 0.0) {
                val status = when (isWithinBudget) {
                    true -> " · Bütçe içi"
                    false -> " · Aşım riski"
                    null -> ""
                }
                "Tahmin: ${currencyFormat.format(projectedMonthEnd)}$status"
            } else {
                "Seçili dönem günlük ortalama"
            }
            AnalyticsPulseTile(
                icon = Icons.Rounded.Speed,
                accent = if (isWithinBudget == false) coral else sky,
                label = "GÜNLÜK HIZ",
                headline = if (dailyBurnRate > 0.0) "${currencyFormat.format(dailyBurnRate)}/gün" else "—",
                subtext = burnSub,
                modifier = Modifier.weight(1f)
            )

            // Tile 2: Geçen Aya Kıyas
            val momAccent = when {
                prevMonthDiffPct == null -> MaterialTheme.colorScheme.onSurfaceVariant
                prevMonthDiffPct <= 0 -> mint
                else -> coral
            }
            val momHeadline = when {
                prevMonthDiffPct == null -> "Veri Yok"
                prevMonthDiffPct <= 0 -> "-%${abs(prevMonthDiffPct)} Tasarruf"
                else -> "+%$prevMonthDiffPct Artış"
            }
            val momSub = if (prevMonthExpense > 0.0) {
                "Önceki ay: ${currencyFormat.format(prevMonthExpense)}"
            } else {
                "Önceki ay gideri yok"
            }
            AnalyticsPulseTile(
                icon = if ((prevMonthDiffPct ?: 0) <= 0) Icons.AutoMirrored.Rounded.TrendingDown else Icons.AutoMirrored.Rounded.TrendingUp,
                accent = momAccent,
                label = "AYLIK KIYAS",
                headline = momHeadline,
                subtext = momSub,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Tile 3: En Büyük Gider Kalemi
            AnalyticsPulseTile(
                icon = Icons.Rounded.LocalFireDepartment,
                accent = amber,
                label = "EN BÜYÜK KALEM",
                headline = if (topExpenseCategory != null) "$topExpenseCategory (%$topExpenseSharePct)" else "—",
                subtext = if (topExpenseCategory != null) currencyFormat.format(topExpenseAmount) else "Bu dönemde gider yok",
                modifier = Modifier.weight(1f)
            )

            // Tile 4: Ödeme Durumu
            val allPaid = unpaidCount == 0
            AnalyticsPulseTile(
                icon = if (allPaid) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                accent = if (allPaid) mint else amber,
                label = "ÖDEME DURUMU",
                headline = if (allPaid) "Tümü Ödendi" else "$unpaidCount Bekleyen",
                subtext = if (allPaid) "Bekleyen borç kaydı yok" else "Toplam ${currencyFormat.format(unpaidTotal)}",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AnalyticsPulseTile(
    icon: ImageVector,
    accent: Color,
    label: String,
    headline: String,
    subtext: String,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardBg = if (isDark) Color(0xFF141C2B) else Color.White
    val borderColor = if (isDark) CyberBorderStroke else Color(0xFFDCE4EF)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(0.9.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(accent.copy(alpha = if (isDark) 0.18f else 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = headline,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontFeatureSettings = "tnum",
                    fontSize = 14.sp
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Interactive Category Breakdown Card with Donut Visualization + Recessed Ranked Bars.
 * Tapping any category row highlights its arc and displays its exact value inside the donut center.
 */
@Composable
fun AnalyticsCategoryBreakdownCard(
    title: String,
    subtitle: String,
    items: List<AnalyticsCategoryItem>,
    totalLabel: String,
    emptyMessage: String,
    currencyFormat: NumberFormat,
    headerAccent: Color,
    modeSwitcher: (@Composable () -> Unit)? = null,
    footerContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardBg = if (isDark) Color(0xFF141C2B) else Color.White
    val borderColor = if (isDark) CyberBorderStroke else Color(0xFFDCE4EF)
    val headerTint = headerAccent.copy(alpha = if (isDark) 0.10f else 0.06f)
    val wellBg = if (isDark) Color(0xFF0D131F) else Color(0xFFF8FAFC)
    val wellBorder = if (isDark) Color(0xFF1F2B42) else Color(0xFFE6ECF4)
    val trackBg = if (isDark) Color(0xFF1C273B) else Color(0xFFE4ECF5)

    var selectedIdx by remember(items) { mutableStateOf<Int?>(null) }
    val totalValue = remember(items) { items.sumOf { it.amount } }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(0.9.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 1.5.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Tinted Header Band
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerTint)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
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
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(headerAccent.copy(alpha = if (isDark) 0.20f else 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.DonutLarge, contentDescription = null, tint = headerAccent, modifier = Modifier.size(16.dp))
                    }
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (items.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = headerAccent.copy(alpha = if (isDark) 0.18f else 0.12f)
                    ) {
                        Text(
                            text = "${items.size} kalem",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = headerAccent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.7.dp, color = borderColor.copy(alpha = 0.8f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (modeSwitcher != null) {
                    modeSwitcher()
                }

                if (items.isEmpty() || totalValue <= 0.0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(wellBg)
                            .padding(vertical = 26.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = emptyMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    // Interactive Donut Ring
                    val activeItem = selectedIdx?.let { items.getOrNull(it) }
                    val centerTopLabel = activeItem?.name?.uppercase(Locale("tr", "TR")) ?: totalLabel
                    val centerValue = activeItem?.amount ?: totalValue
                    val centerShare = if (activeItem != null) {
                        "%${((activeItem.amount / totalValue) * 100).toInt()}"
                    } else null

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(
                            modifier = Modifier
                                .size(156.dp)
                                .clickable { selectedIdx = null }
                        ) {
                            val strokeW = 20.dp.toPx()
                            val activeStrokeW = 25.dp.toPx()
                            val inset = activeStrokeW / 2f + 2.dp.toPx()
                            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                            val topLeft = Offset(inset, inset)

                            drawArc(
                                color = trackBg,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW)
                            )

                            var startAngle = -90f
                            val gapDegrees = if (items.size > 1) 3.2f else 0f
                            items.forEachIndexed { idx, item ->
                                val sweep = ((item.amount / totalValue) * 360.0).toFloat()
                                val isSel = selectedIdx == idx
                                val alpha = if (selectedIdx == null || isSel) 1f else 0.30f
                                val drawSweep = (sweep - gapDegrees).coerceAtLeast(1.5f)
                                drawArc(
                                    color = item.color.copy(alpha = alpha),
                                    startAngle = startAngle,
                                    sweepAngle = drawSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(
                                        width = if (isSel) activeStrokeW else strokeW,
                                        cap = StrokeCap.Butt
                                    )
                                )
                                startAngle += sweep
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.widthIn(max = 104.dp)
                        ) {
                            Text(
                                text = centerTopLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp
                                ),
                                color = activeItem?.color ?: MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = currencyFormat.format(centerValue),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontFeatureSettings = "tnum",
                                    fontSize = 15.sp
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (centerShare != null) {
                                Text(
                                    text = "$centerShare pay",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = activeItem?.color ?: headerAccent
                                )
                            }
                        }
                    }

                    // Recessed Ranked Category Progress Rows
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        items.forEachIndexed { idx, item ->
                            val share = (item.amount / totalValue).toFloat().coerceIn(0f, 1f)
                            val sharePct = (share * 100f).toInt()
                            val isSel = selectedIdx == idx
                            Surface(
                                onClick = { selectedIdx = if (isSel) null else idx },
                                shape = RoundedCornerShape(13.dp),
                                color = if (isSel) item.color.copy(alpha = if (isDark) 0.16f else 0.10f) else wellBg,
                                border = BorderStroke(
                                    width = if (isSel) 1.dp else 0.7.dp,
                                    color = if (isSel) item.color.copy(alpha = 0.6f) else wellBorder
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 11.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(item.color.copy(alpha = if (isDark) 0.22f else 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${idx + 1}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 10.sp
                                                ),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = item.color
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val meta = item.subtitle ?: "${item.count} işlem"
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = currencyFormat.format(item.amount),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontFeatureSettings = "tnum",
                                                    fontSize = 13.sp
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "%$sharePct",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 10.sp
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = item.color
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(trackBg)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(share.coerceAtLeast(0.02f))
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .background(item.color)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (footerContent != null) {
                    footerContent()
                }
            }
        }
    }
}

/**
 * Interactive 6-Month Cashflow & Savings Chart Card.
 * Tap any month column to inspect its exact Income, Expense, Saving, and Net Flow.
 */
@Composable
fun AnalyticsSixMonthFlowCard(
    months: List<AnalyticsMonthPoint>,
    currencyFormat: NumberFormat,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)

    val cardBg = if (isDark) Color(0xFF141C2B) else Color.White
    val borderColor = if (isDark) CyberBorderStroke else Color(0xFFDCE4EF)
    val headerTint = sky.copy(alpha = if (isDark) 0.10f else 0.06f)
    val wellBg = if (isDark) Color(0xFF0D131F) else Color(0xFFF8FAFC)
    val wellBorder = if (isDark) Color(0xFF1F2B42) else Color(0xFFE6ECF4)
    val gridColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0)

    var selectedIdx by remember(months) { mutableIntStateOf((months.lastIndex).coerceAtLeast(0)) }
    val activeMonth = months.getOrNull(selectedIdx)
    val maxVal = remember(months) {
        months.maxOfOrNull { maxOf(it.income, it.expense, it.saving) }?.coerceAtLeast(1.0) ?: 1.0
    }
    val avgIncome = remember(months) { if (months.isEmpty()) 0.0 else months.sumOf { it.income } / months.size }
    val avgExpense = remember(months) { if (months.isEmpty()) 0.0 else months.sumOf { it.expense } / months.size }
    val avgSaving = remember(months) { if (months.isEmpty()) 0.0 else months.sumOf { it.saving } / months.size }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(0.9.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 1.5.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Tinted Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerTint)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(sky.copy(alpha = if (isDark) 0.20f else 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.BarChart, contentDescription = null, tint = sky, modifier = Modifier.size(16.dp))
                    }
                    Column {
                        Text(
                            text = "6 Aylık Nakit & Birikim Akışı",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Detay görmek için bir aya dokunun",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.7.dp, color = borderColor.copy(alpha = 0.8f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Selected Month Callout Strip
                if (activeMonth != null) {
                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = wellBg,
                        border = BorderStroke(0.8.dp, wellBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeMonth.label.uppercase(Locale("tr", "TR")),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MiniInlineValue("G", currencyFormat.format(activeMonth.income), mint)
                                MiniInlineValue("H", currencyFormat.format(activeMonth.expense), coral)
                                MiniInlineValue("B", currencyFormat.format(activeMonth.saving), sky)
                            }
                        }
                    }
                }

                // Interactive Canvas Bar Chart (3 grouped bars: Income, Expense, Saving)
                if (months.isNotEmpty()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                            .pointerInput(months) {
                                detectTapGestures { offset ->
                                    val colW = size.width / months.size.toFloat()
                                    val tapped = (offset.x / colW).toInt().coerceIn(0, months.lastIndex)
                                    selectedIdx = tapped
                                }
                            }
                    ) {
                        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        for (g in 1..3) {
                            val y = size.height * (g / 4f)
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f, pathEffect = dash)
                        }

                        val slotW = size.width / months.size.toFloat()
                        val barW = (slotW * 0.19f).coerceIn(5.dp.toPx(), 12.dp.toPx())
                        val gap = 2.dp.toPx()
                        val groupW = barW * 3 + gap * 2
                        val chartH = size.height - 8.dp.toPx()

                        months.forEachIndexed { idx, pt ->
                            val isSel = idx == selectedIdx
                            val slotX = idx * slotW
                            if (isSel) {
                                drawRoundRect(
                                    color = sky.copy(alpha = if (isDark) 0.12f else 0.08f),
                                    topLeft = Offset(slotX + 3.dp.toPx(), 0f),
                                    size = Size(slotW - 6.dp.toPx(), size.height),
                                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                                )
                            }
                            val startX = slotX + (slotW - groupW) / 2f
                            val alpha = if (isSel) 1f else 0.55f

                            val incH = ((pt.income / maxVal).toFloat() * chartH).coerceAtLeast(if (pt.income > 0) 4.dp.toPx() else 0f)
                            val expH = ((pt.expense / maxVal).toFloat() * chartH).coerceAtLeast(if (pt.expense > 0) 4.dp.toPx() else 0f)
                            val savH = ((pt.saving / maxVal).toFloat() * chartH).coerceAtLeast(if (pt.saving > 0) 4.dp.toPx() else 0f)

                            if (incH > 0f) {
                                drawRoundRect(
                                    color = mint.copy(alpha = alpha),
                                    topLeft = Offset(startX, size.height - incH),
                                    size = Size(barW, incH),
                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                )
                            }
                            if (expH > 0f) {
                                drawRoundRect(
                                    color = coral.copy(alpha = alpha),
                                    topLeft = Offset(startX + barW + gap, size.height - expH),
                                    size = Size(barW, expH),
                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                )
                            }
                            if (savH > 0f) {
                                drawRoundRect(
                                    color = sky.copy(alpha = alpha),
                                    topLeft = Offset(startX + (barW + gap) * 2, size.height - savH),
                                    size = Size(barW, savH),
                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                )
                            }
                        }
                    }

                    // Month Labels Row
                    Row(modifier = Modifier.fillMaxWidth()) {
                        months.forEachIndexed { idx, pt ->
                            val isSel = idx == selectedIdx
                            Text(
                                text = pt.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSel) sky else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedIdx = idx }
                                    .padding(vertical = 2.dp)
                            )
                        }
                    }
                }

                // 3-Column Average KPI Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnalyticsMicroAvgWell("Ort. Gelir", currencyFormat.format(avgIncome), mint, Modifier.weight(1f))
                    AnalyticsMicroAvgWell("Ort. Gider", currencyFormat.format(avgExpense), coral, Modifier.weight(1f))
                    AnalyticsMicroAvgWell("Ort. Birikim", currencyFormat.format(avgSaving), sky, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MiniInlineValue(tag: String, value: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontFeatureSettings = "tnum",
                fontSize = 11.sp
            ),
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun AnalyticsMicroAvgWell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(11.dp),
        color = if (isDark) Color(0xFF0D131F) else Color(0xFFF8FAFC),
        border = BorderStroke(0.7.dp, if (isDark) Color(0xFF1F2B42) else Color(0xFFE6ECF4))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Executive Hero Card for the selected Person in PersonAnalysisScreen.
 */
@Composable
fun PersonExecutiveKpiCard(
    personName: String,
    typeLabel: String,
    totalAmount: Double,
    txCount: Int,
    avgAmount: Double,
    shareOfAllPct: Int?,
    accent: Color,
    currencyFormat: NumberFormat,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardGradient = Brush.linearGradient(
        colors = listOf(Color(0xFF161D2F), Color(0xFF0E1626)),
        start = Offset(0f, 0f),
        end = Offset(800f, 450f)
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(accent.copy(alpha = 0.55f), Color.White.copy(alpha = 0.14f))
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderBrush),
        shadowElevation = if (isDark) 3.dp else 5.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardGradient)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.18f), Color.Transparent),
                            center = Offset(size.width * 0.90f, size.height * 0.15f),
                            radius = size.width * 0.52f
                        ),
                        radius = size.width * 0.52f,
                        center = Offset(size.width * 0.90f, size.height * 0.15f)
                    )
                }
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${personName.uppercase(Locale("tr", "TR"))} · $typeLabel",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color(0xFFA3B4CA),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (shareOfAllPct != null) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = accent.copy(alpha = 0.20f)
                        ) {
                            Text(
                                text = "Toplamın %$shareOfAllPct'i",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = currencyFormat.format(totalAmount),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontFeatureSettings = "tnum",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = Color(0xFFF8FAFC),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnalyticsHeroGlassTile(
                        label = "İşlem Adedi",
                        value = "$txCount işlem",
                        sub = "Seçili dönem",
                        accent = accent,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsHeroGlassTile(
                        label = "İşlem Ortalaması",
                        value = currencyFormat.format(avgAmount),
                        sub = "İşlem başına",
                        accent = Color(0xFFCBD5E1),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/**
 * Side-by-side Person Comparison Share Card.
 * Shows how each person contributes to the selected metric; tapping a person filters into them.
 */
@Composable
fun PersonComparisonShareCard(
    personTotals: List<Triple<String, Double, Int>>,
    accent: Color,
    currencyFormat: NumberFormat,
    onSelectPerson: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardBg = if (isDark) Color(0xFF141C2B) else Color.White
    val borderColor = if (isDark) CyberBorderStroke else Color(0xFFDCE4EF)
    val wellBg = if (isDark) Color(0xFF0D131F) else Color(0xFFF8FAFC)
    val wellBorder = if (isDark) Color(0xFF1F2B42) else Color(0xFFE6ECF4)
    val trackBg = if (isDark) Color(0xFF1C273B) else Color(0xFFE4ECF5)
    val grandTotal = personTotals.sumOf { it.second }.coerceAtLeast(1.0)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(0.9.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 1.5.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accent.copy(alpha = if (isDark) 0.10f else 0.06f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Kişi Pay Karşılaştırması",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Filtrelemek için dokunun",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider(thickness = 0.7.dp, color = borderColor.copy(alpha = 0.8f))
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                personTotals.forEach { (person, amount, count) ->
                    val share = (amount / grandTotal).toFloat().coerceIn(0f, 1f)
                    val pct = (share * 100).toInt()
                    Surface(
                        onClick = { onSelectPerson(person) },
                        shape = RoundedCornerShape(13.dp),
                        color = wellBg,
                        border = BorderStroke(0.7.dp, wellBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 11.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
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
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = if (isDark) 0.20f else 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = person.take(1).uppercase(Locale("tr")),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = accent
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = person,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$count işlem",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = currencyFormat.format(amount),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontFeatureSettings = "tnum",
                                            fontSize = 13.sp
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "%$pct",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.sp
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(trackBg)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(share.coerceAtLeast(0.02f))
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
