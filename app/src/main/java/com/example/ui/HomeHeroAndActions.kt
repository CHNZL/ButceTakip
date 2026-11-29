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
    val gradientColors = if (isDark) {
        listOf(Color(0xFF0E2526), Color(0xFF101C2E), Color(0xFF0B1322))
    } else {
        listOf(Color(0xFF0A2429), Color(0xFF0E2238), Color(0xFF111C30))
    }
    val primaryText = Color(0xFFF8FAFC)

    val insightAnnotated = buildAnnotatedString {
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
    }

    val segments = if (income > 0.0 || expense > 0.0 || saving > 0.0) {
        listOf(
            ExecutiveHeroSegment(expenseRatio, coral),
            ExecutiveHeroSegment(savingRatio, sky),
            ExecutiveHeroSegment(remainingRatio, mint)
        )
    } else emptyList()

    ExecutiveHeroCard(
        title = "SERBEST NAKİT",
        tag = monthLabel,
        headlineText = if (isBalanceHidden) "•••••••• ₺" else format.format(balance),
        headlineColor = if (balance < 0.0 && !isBalanceHidden) coral else primaryText,
        gradientColors = gradientColors,
        primaryGlowColor = mint,
        secondaryGlowColor = sky,
        headerStatusBadge = {
            ExecutiveHeroStatusPill(
                text = paceLabel,
                accentColor = paceColor
            )
        },
        headerTrailingAction = {
            ExecutiveHeroVisibilityButton(
                isHidden = isBalanceHidden,
                contentDescription = "Bakiyeyi Gizle veya Göster",
                onToggle = onToggleVisibility,
                testTag = "hero_visibility_toggle"
            )
        },
        headlineRightPill = if (!isBalanceHidden && balance > 0.0) {
            ExecutiveHeroRightPill(
                text = "${format.format(dailyAllowance)} / gün",
                textColor = mint,
                containerColor = mint.copy(alpha = 0.14f),
                borderColor = mint.copy(alpha = 0.34f),
                useMono = true
            )
        } else null,
        insightAnnotatedText = insightAnnotated,
        segments = segments,
        tiles = listOf(
            ExecutiveHeroKpiTileData(
                label = "Gelir",
                value = if (isBalanceHidden) "••••" else format.format(income),
                accentColor = mint,
                onClick = onOpenIncomes,
                testTag = "hero_income_tile"
            ),
            ExecutiveHeroKpiTileData(
                label = "Gider",
                value = if (isBalanceHidden) "••••" else format.format(expense),
                accentColor = coral,
                onClick = onOpenPayments,
                testTag = "hero_expense_tile"
            ),
            ExecutiveHeroKpiTileData(
                label = "Birikim",
                value = if (isBalanceHidden) "••••" else format.format(saving),
                accentColor = sky,
                onClick = onOpenSavings,
                testTag = "hero_saving_tile"
            )
        ),
        cardTestTag = "home_wealth_hero_card",
        modifier = modifier
    )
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
    val cardBrush = Brush.verticalGradient(
        colors = if (isDark) {
            listOf(Color(0xFF172033), Color(0xFF111827))
        } else {
            listOf(Color.White, Color(0xFFF8FAFC))
        }
    )
    val borderColor = if (isDark) Color(0xFF24324B) else Color(0xFFD8E1EC)

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(0.9.dp, borderColor),
        shadowElevation = if (isDark) 1.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .padding(vertical = 9.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = if (isDark) 0.16f else 0.11f))
                    .border(0.8.dp, accent.copy(alpha = if (isDark) 0.36f else 0.28f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = shortLabel,
                style = MaterialTheme.typography.labelMedium,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
