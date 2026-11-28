package com.example.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlin.math.abs

/**
 * Executive Private-Banking Hero Card for Anasayfa.
 * Features a distinct deep metallic emerald-obsidian surface in BOTH dark and light themes
 * so the primary balance commands immediate visual hierarchy against surrounding sections,
 * with tight information density and 3 recessed tappable metric tiles.
 */
@Composable
fun HomeWealthHeroCard(
    monthLabel: String,
    balance: Double,
    income: Double,
    expense: Double,
    saving: Double,
    elapsedMonthFraction: Float,
    remainingDaysInMonth: Int,
    isBalanceHidden: Boolean,
    onToggleVisibility: () -> Unit,
    onOpenIncomes: () -> Unit,
    onOpenPayments: () -> Unit,
    onOpenSavings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val format = remember {
        com.example.util.FormatUtil.getCurrencyFormat().apply { maximumFractionDigits = 0 }
    }

    // Luminous high-contrast semantic accents tuned for the dark metallic vault surface
    val mint = Color(0xFF34D399)
    val coral = Color(0xFFFB7185)
    val sky = Color(0xFF38BDF8)
    val amber = Color(0xFFFBBF24)

    val safePool = maxOf(income, expense + saving).coerceAtLeast(1.0)
    val expenseRatio by animateFloatAsState(
        targetValue = (expense / safePool).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "heroExpenseRatio"
    )
    val savingRatio by animateFloatAsState(
        targetValue = (saving / safePool).toFloat().coerceIn(0f, 1f - expenseRatio),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "heroSavingRatio"
    )
    val remainingRatio = (1f - expenseRatio - savingRatio).coerceAtLeast(0f)

    // CFO Budget Pace intelligence
    val spentFraction = if (income > 0.0) (expense / income).toFloat() else 0f
    val (paceLabel, paceColor) = when {
        income == 0.0 && expense == 0.0 && saving == 0.0 -> "Yeni Dönem" to sky
        balance < 0.0 -> "Kasa Ekside" to coral
        income > 0.0 && spentFraction > elapsedMonthFraction + 0.15f -> "Harcama Hızlı" to amber
        income > 0.0 && (saving / income) >= 0.20 -> "Tasarruf Güçlü" to mint
        else -> "Tempo Dengeli" to mint
    }

    val dailyAllowance = if (balance > 0.0) balance / remainingDaysInMonth.coerceAtLeast(1) else 0.0
    val cardGradient = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF0E2526),
                Color(0xFF101C2E),
                Color(0xFF0B1322)
            ),
            start = Offset(0f, 0f),
            end = Offset(900f, 600f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF0A2429),
                Color(0xFF0E2238),
                Color(0xFF111C30)
            ),
            start = Offset(0f, 0f),
            end = Offset(900f, 600f)
        )
    }

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            mint.copy(alpha = if (isDark) 0.45f else 0.55f),
            Color.White.copy(alpha = 0.14f),
            sky.copy(alpha = 0.30f)
        )
    )

    val subtleText = Color(0xFFA3B4CA)
    val primaryText = Color(0xFFF8FAFC)
    val trackBg = Color.White.copy(alpha = 0.11f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_wealth_hero_card"),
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
                    // Subtle atmospheric emerald radial glow top-right
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                mint.copy(alpha = 0.17f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.90f, size.height * 0.10f),
                            radius = size.width * 0.55f
                        ),
                        radius = size.width * 0.55f,
                        center = Offset(size.width * 0.90f, size.height * 0.10f)
                    )
                    // Subtle cyan accent glow bottom-left
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                sky.copy(alpha = 0.10f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.10f, size.height * 0.95f),
                            radius = size.width * 0.45f
                        ),
                        radius = size.width * 0.45f,
                        center = Offset(size.width * 0.10f, size.height * 0.95f)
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
                // 1. Compact Executive Header Row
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
                            text = "SERBEST NAKİT",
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
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            color = paceColor.copy(alpha = 0.16f),
                            border = BorderStroke(0.6.dp, paceColor.copy(alpha = 0.40f)),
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
                                        .background(paceColor)
                                )
                                Text(
                                    text = paceLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = paceColor,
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
                                .testTag("hero_visibility_toggle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isBalanceHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Bakiyeyi Gizle veya Göster",
                                tint = Color(0xFFCBD5E1),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 2. Giant Tabular Net Balance + Daily Allowance Insight
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = if (isBalanceHidden) "•••••••• ₺" else format.format(balance),
                        style = TabularHeroStyle,
                        fontSize = 33.sp,
                        lineHeight = 38.sp,
                        color = if (balance < 0.0 && !isBalanceHidden) coral else primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (!isBalanceHidden && balance > 0.0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = mint.copy(alpha = 0.14f),
                            border = BorderStroke(0.6.dp, mint.copy(alpha = 0.32f)),
                            shape = RoundedCornerShape(9.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "GÜNLÜK LİMİT",
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    color = mint.copy(alpha = 0.85f),
                                    maxLines = 1
                                )
                                Text(
                                    text = "${format.format(dailyAllowance)} / gün",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = mint,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // 3. Compact CFO Pace Subtitle
                Text(
                    text = buildAnnotatedString {
                        when {
                            isBalanceHidden -> {
                                append("Gizlilik modu aktif • Ay sonuna $remainingDaysInMonth gün kaldı")
                            }
                            income == 0.0 && expense == 0.0 && saving == 0.0 -> {
                                append("Bu ay henüz kayıt yok • Aşağıdan ilk işleminizi ekleyin")
                            }
                            balance >= 0.0 -> {
                                append("Ay sonuna ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = primaryText)) {
                                    append("$remainingDaysInMonth gün")
                                }
                                if (income > 0.0) {
                                    val expPct = ((expense / income) * 100).toInt().coerceAtLeast(0)
                                    val savPct = ((saving / income) * 100).toInt().coerceAtLeast(0)
                                    val remPct = (100 - expPct - savPct).coerceAtLeast(0)
                                    append(" • %$expPct gider · %$savPct birikim · %$remPct serbest")
                                }
                            }
                            else -> {
                                append("Gider ve birikim bu ay geliri ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = coral)) {
                                    append(format.format(abs(balance)))
                                }
                                append(" aştı")
                            }
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.5.sp,
                    color = subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))

                // 4. Crisp Proportional Allocation Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(trackBg)
                ) {
                    if (income > 0.0 || expense > 0.0 || saving > 0.0) {
                        if (expenseRatio > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(expenseRatio.coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .background(coral)
                            )
                        }
                        if (savingRatio > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(savingRatio.coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .background(sky)
                            )
                        }
                        if (remainingRatio > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(remainingRatio.coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .background(mint)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 5. Recessed 3-Column Interactive Metric Deck (Distinct Glass Tiles)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroMetricGlassTile(
                        label = "Gelir",
                        value = if (isBalanceHidden) "••••" else format.format(income),
                        accentColor = mint,
                        onClick = onOpenIncomes,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hero_income_tile")
                    )
                    HeroMetricGlassTile(
                        label = "Gider",
                        value = if (isBalanceHidden) "••••" else format.format(expense),
                        accentColor = coral,
                        onClick = onOpenPayments,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hero_expense_tile")
                    )
                    HeroMetricGlassTile(
                        label = "Birikim",
                        value = if (isBalanceHidden) "••••" else format.format(saving),
                        accentColor = sky,
                        onClick = onOpenSavings,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hero_saving_tile")
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetricGlassTile(
    label: String,
    value: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(13.dp),
        color = Color.White.copy(alpha = 0.065f),
        border = BorderStroke(0.7.dp, accentColor.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 8.dp)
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
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFB6C4D8),
                        softWrap = false,
                        maxLines = 1
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = accentColor.copy(alpha = 0.75f),
                    modifier = Modifier.size(13.dp)
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = value,
                style = TabularAmountStyle,
                fontSize = 14.sp,
                color = Color(0xFFF8FAFC),
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * High-Contrast Color-Coded Quick Action Dock for rapid 1-tap data entry right from Anasayfa.
 * Each button uses its own semantic gradient wash, crisp colored border, and solid icon badge
 * so interactive entry triggers stand out unmistakably from passive data cards.
 */
@Composable
fun HomeQuickCommandRow(
    onAddIncome: () -> Unit,
    onAddExpense: () -> Unit,
    onAddSaving: () -> Unit,
    onOpenAnalytics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)
    val indigo = if (isDark) CyberNeonPurple else Color(0xFF6366F1)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        QuickActionTile(
            label = "Gelir Ekle",
            shortLabel = "+ Gelir",
            icon = Icons.Rounded.Add,
            accent = mint,
            isDark = isDark,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onAddIncome()
            },
            modifier = Modifier
                .weight(1f)
                .testTag("quick_add_income")
        )
        QuickActionTile(
            label = "Gider Ekle",
            shortLabel = "- Gider",
            icon = Icons.Rounded.Remove,
            accent = coral,
            isDark = isDark,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onAddExpense()
            },
            modifier = Modifier
                .weight(1f)
                .testTag("quick_add_expense")
        )
        QuickActionTile(
            label = "Birikim Ekle",
            shortLabel = "+ Birikim",
            icon = Icons.Rounded.Savings,
            accent = sky,
            isDark = isDark,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onAddSaving()
            },
            modifier = Modifier
                .weight(1f)
                .testTag("quick_add_saving")
        )
        QuickActionTile(
            label = "Analiz",
            shortLabel = "Analiz",
            icon = Icons.Rounded.Insights,
            accent = indigo,
            isDark = isDark,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenAnalytics()
            },
            modifier = Modifier
                .weight(1f)
                .testTag("quick_open_analytics")
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    shortLabel: String,
    icon: ImageVector,
    accent: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaceBrush = Brush.verticalGradient(
        colors = if (isDark) {
            listOf(
                accent.copy(alpha = 0.20f),
                accent.copy(alpha = 0.09f)
            )
        } else {
            listOf(
                accent.copy(alpha = 0.13f),
                Color.White
            )
        }
    )
    val borderColor = accent.copy(alpha = if (isDark) 0.42f else 0.34f)
    val iconContentTint = if (isDark) Color(0xFF07111A) else Color.White

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(15.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(15.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 1.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(surfaceBrush)
                .padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconContentTint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = shortLabel,
                style = MaterialTheme.typography.labelMedium,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDark) Color(0xFFF1F5F9) else accent,
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
