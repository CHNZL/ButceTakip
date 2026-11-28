package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Transaction
import com.example.data.TransactionType
import com.example.ui.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Executive Ledger Hero Card for Geçmiş screen.
 * Deep metallic obsidian-indigo surface with live period summary,
 * integrated PDF export button, proportional cashflow bar, and 3 recessed KPI tiles.
 */
@Composable
fun HistoryExecutiveHeroCard(
    periodLabel: String,
    recordCount: Int,
    totalIncome: Double,
    totalExpense: Double,
    totalSaving: Double,
    pendingCount: Int,
    currencyFormat: NumberFormat,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val netBalance = totalIncome - totalExpense - totalSaving

    val mint = Color(0xFF34D399)
    val coral = Color(0xFFFB7185)
    val sky = Color(0xFF38BDF8)
    val indigo = Color(0xFF818CF8)
    val amber = Color(0xFFFBBF24)
    val netColor = if (netBalance >= 0) mint else coral
    val subtleText = Color(0xFFA3B4CA)
    val primaryText = Color(0xFFF8FAFC)

    val cardGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF15192B),
            Color(0xFF101929),
            Color(0xFF0A1220)
        ),
        start = Offset(0f, 0f),
        end = Offset(900f, 550f)
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            indigo.copy(alpha = if (isDark) 0.50f else 0.58f),
            Color.White.copy(alpha = 0.14f),
            netColor.copy(alpha = 0.36f)
        )
    )

    val totalVolume = (totalIncome + totalExpense + totalSaving).coerceAtLeast(1.0)
    val incWeight = (totalIncome / totalVolume).toFloat().coerceIn(0f, 1f)
    val expWeight = (totalExpense / totalVolume).toFloat().coerceIn(0f, 1f)
    val savWeight = (totalSaving / totalVolume).toFloat().coerceIn(0f, 1f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("history_hero_card"),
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
                            colors = listOf(indigo.copy(alpha = 0.18f), Color.Transparent),
                            center = Offset(size.width * 0.88f, size.height * 0.12f),
                            radius = size.width * 0.56f
                        ),
                        radius = size.width * 0.56f,
                        center = Offset(size.width * 0.88f, size.height * 0.12f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(netColor.copy(alpha = 0.12f), Color.Transparent),
                            center = Offset(size.width * 0.12f, size.height * 0.90f),
                            radius = size.width * 0.48f
                        ),
                        radius = size.width * 0.48f,
                        center = Offset(size.width * 0.12f, size.height * 0.90f)
                    )
                }
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header: Period + Record Count + PDF Export Action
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
                            text = "İŞLEM DEFTERİ",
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
                                text = "$periodLabel · $recordCount",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFCBD5E1),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onExportPdf,
                        shape = RoundedCornerShape(10.dp),
                        color = coral.copy(alpha = 0.16f),
                        border = BorderStroke(0.7.dp, coral.copy(alpha = 0.42f)),
                        modifier = Modifier
                            .heightIn(min = 32.dp)
                            .testTag("pdf_export_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = "PDF Rapor İndir",
                                tint = coral,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "PDF",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFFE4E6),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Hero Net Flow Figure + Pending Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${if (netBalance > 0) "+" else ""}${currencyFormat.format(netBalance)}",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontFeatureSettings = "tnum",
                                fontSize = 30.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.8).sp
                            ),
                            color = primaryText,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Dönem net nakit akışı (Gelir − Gider − Birikim)",
                            style = MaterialTheme.typography.labelSmall,
                            color = subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (pendingCount > 0) {
                        Surface(
                            color = amber.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.6.dp, amber.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = amber,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "$pendingCount bekleyen",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = amber,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Proportional 3-Segment Volume Bar
                if (totalIncome > 0 || totalExpense > 0 || totalSaving > 0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f)),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (incWeight > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(incWeight.coerceAtLeast(0.03f))
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(mint)
                            )
                        }
                        if (expWeight > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(expWeight.coerceAtLeast(0.03f))
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(coral)
                            )
                        }
                        if (savWeight > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(savWeight.coerceAtLeast(0.03f))
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(sky)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 3 Recessed Glass KPI Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistoryHeroKpiTile(
                        label = "Gelir",
                        value = currencyFormat.format(totalIncome),
                        accent = mint,
                        modifier = Modifier.weight(1f)
                    )
                    HistoryHeroKpiTile(
                        label = "Gider",
                        value = currencyFormat.format(totalExpense),
                        accent = coral,
                        modifier = Modifier.weight(1f)
                    )
                    HistoryHeroKpiTile(
                        label = "Birikim",
                        value = currencyFormat.format(totalSaving),
                        accent = sky,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryHeroKpiTile(
    label: String,
    value: String,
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
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
        }
    }
}

/**
 * Compact Search + Structured Control Deck for Geçmiş.
 * Separates Search, Dropdown Controls (Period/Sort/Category/Person), and Type Chips cleanly.
 */
@Composable
fun HistorySearchAndFilterDeck(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedTimeFilter: String,
    timeFilters: List<String>,
    onSelectTimeFilter: (String) -> Unit,
    sortLabel: String,
    isCustomSort: Boolean,
    sortOptions: List<Pair<String, () -> Unit>>,
    selectedCategoryFilter: String,
    categoryFilters: List<String>,
    onSelectCategoryFilter: (String) -> Unit,
    selectedPersonFilter: String,
    personFilters: List<String>,
    onSelectPersonFilter: (String) -> Unit,
    selectedTypeFilter: String,
    typeCounts: Map<String, Int>,
    onSelectTypeFilter: (String) -> Unit,
    hasActiveFilters: Boolean,
    activeFilterSummary: String,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val borderColor = if (isDark) CyberBorderStroke else Color(0xFFD8E1EC)
    val surfaceBg = if (isDark) Color(0xFF141C2B) else Color.White
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)
    val amber = if (isDark) CyberNeonOrange else Color(0xFFD97706)

    var expandedTime by remember { mutableStateOf(false) }
    var expandedSort by remember { mutableStateOf(false) }
    var expandedCategory by remember { mutableStateOf(false) }
    var expandedPerson by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Compact Recessed Search Input
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp),
            shape = RoundedCornerShape(14.dp),
            color = surfaceBg,
            border = BorderStroke(0.9.dp, if (searchQuery.isNotBlank()) MaterialTheme.colorScheme.primary else borderColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = if (searchQuery.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "İşlem, kişi veya kategori ara...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Surface(
                        onClick = { onSearchChange("") },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Aramayı Temizle",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Dropdown Controls Row (Period, Sort, Category, Person)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            item {
                Box {
                    HistoryControlPill(
                        icon = Icons.Rounded.CalendarMonth,
                        label = selectedTimeFilter,
                        active = true,
                        accent = MaterialTheme.colorScheme.primary,
                        trailingChevron = true,
                        onClick = { expandedTime = true },
                        testTag = "history_time_filter"
                    )
                    DropdownMenu(expanded = expandedTime, onDismissRequest = { expandedTime = false }) {
                        timeFilters.forEach { t ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        t,
                                        fontWeight = if (selectedTimeFilter == t) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selectedTimeFilter == t) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    onSelectTimeFilter(t)
                                    expandedTime = false
                                }
                            )
                        }
                    }
                }
            }

            item {
                Box {
                    HistoryControlPill(
                        icon = Icons.Rounded.SwapVert,
                        label = sortLabel,
                        active = isCustomSort,
                        accent = MaterialTheme.colorScheme.primary,
                        trailingChevron = true,
                        onClick = { expandedSort = true },
                        testTag = "history_sort_filter"
                    )
                    DropdownMenu(expanded = expandedSort, onDismissRequest = { expandedSort = false }) {
                        sortOptions.forEach { (label, action) ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        label,
                                        fontWeight = if (sortLabel == label) FontWeight.Bold else FontWeight.Normal,
                                        color = if (sortLabel == label) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    action()
                                    expandedSort = false
                                }
                            )
                        }
                    }
                }
            }

            if (categoryFilters.size > 1) {
                item {
                    Box {
                        HistoryControlPill(
                            icon = Icons.Rounded.Category,
                            label = if (selectedCategoryFilter == "Tüm Kategoriler") "Kategori" else selectedCategoryFilter,
                            active = selectedCategoryFilter != "Tüm Kategoriler",
                            accent = sky,
                            trailingChevron = true,
                            onClick = { expandedCategory = true },
                            testTag = "history_category_filter"
                        )
                        DropdownMenu(expanded = expandedCategory, onDismissRequest = { expandedCategory = false }) {
                            categoryFilters.forEach { c ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            c,
                                            fontWeight = if (selectedCategoryFilter == c) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selectedCategoryFilter == c) sky else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        onSelectCategoryFilter(c)
                                        expandedCategory = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (personFilters.size > 2) {
                item {
                    Box {
                        HistoryControlPill(
                            icon = Icons.Rounded.Person,
                            label = if (selectedPersonFilter == "Tüm Kişiler") "Kişi" else selectedPersonFilter,
                            active = selectedPersonFilter != "Tüm Kişiler",
                            accent = mint,
                            trailingChevron = true,
                            onClick = { expandedPerson = true },
                            testTag = "history_person_filter"
                        )
                        DropdownMenu(expanded = expandedPerson, onDismissRequest = { expandedPerson = false }) {
                            personFilters.forEach { p ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            p,
                                            fontWeight = if (selectedPersonFilter == p) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selectedPersonFilter == p) mint else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        onSelectPersonFilter(p)
                                        expandedPerson = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Type Filter Chips with Live Counts
        val typeItems = listOf(
            Triple("Tümü", null, MaterialTheme.colorScheme.primary),
            Triple("Gelir", Icons.AutoMirrored.Rounded.TrendingUp, mint),
            Triple("Gider", Icons.AutoMirrored.Rounded.TrendingDown, coral),
            Triple("Birikim", Icons.Rounded.Savings, sky),
            Triple("Bekleyen", Icons.Rounded.Schedule, amber)
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            items(typeItems) { (typeName, icon, accent) ->
                val count = typeCounts[typeName] ?: 0
                val selected = selectedTypeFilter == typeName
                val chipBg = when {
                    selected -> accent.copy(alpha = if (isDark) 0.22f else 0.14f)
                    else -> surfaceBg
                }
                val chipBorder = if (selected) accent.copy(alpha = 0.70f) else borderColor
                val textColor = if (selected) accent else MaterialTheme.colorScheme.onSurface

                Surface(
                    onClick = { onSelectTypeFilter(typeName) },
                    shape = RoundedCornerShape(11.dp),
                    color = chipBg,
                    border = BorderStroke(0.9.dp, chipBorder),
                    modifier = Modifier.testTag("history_type_$typeName")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (icon != null) {
                            Icon(icon, contentDescription = null, tint = textColor, modifier = Modifier.size(13.dp))
                        }
                        Text(
                            text = typeName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = textColor,
                            maxLines = 1
                        )
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = if (selected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontFeatureSettings = "tnum",
                                    fontSize = 10.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Compact Active Filter Reset Pill (only when extra filters active)
        if (hasActiveFilters) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = mint.copy(alpha = if (isDark) 0.14f else 0.09f),
                border = BorderStroke(0.8.dp, mint.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.FilterList, contentDescription = null, tint = mint, modifier = Modifier.size(15.dp))
                        Text(
                            text = activeFilterSummary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        onClick = onResetFilters,
                        shape = RoundedCornerShape(8.dp),
                        color = mint.copy(alpha = 0.18f),
                        modifier = Modifier.testTag("history_reset_filters")
                    ) {
                        Text(
                            text = "Sıfırla",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = mint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryControlPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    trailingChevron: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val borderColor = if (isDark) CyberBorderStroke else Color(0xFFD8E1EC)
    val bg = if (active) accent.copy(alpha = if (isDark) 0.20f else 0.12f) else if (isDark) Color(0xFF141C2B) else Color.White
    val contentColor = if (active) accent else MaterialTheme.colorScheme.onSurface

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = bg,
        border = BorderStroke(0.9.dp, if (active) accent.copy(alpha = 0.65f) else borderColor),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (trailingChevron) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = contentColor, modifier = Modifier.size(15.dp))
            }
        }
    }
}

/**
 * High-contrast Day Group Ledger Card with tinted header band and recessed transaction wells.
 */
@Composable
fun HistoryDayLedgerCard(
    dayLabel: String,
    dayTransactions: List<Transaction>,
    itemDateSdf: SimpleDateFormat,
    currencyFormat: NumberFormat,
    onSelectTransaction: (Transaction) -> Unit,
    onTogglePaid: ((Transaction, Boolean) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)
    val amber = if (isDark) CyberNeonOrange else Color(0xFFD97706)

    val dayIncome = dayTransactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    val dayExpense = dayTransactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    val dayNet = dayIncome - dayExpense

    val cardBg = if (isDark) Color(0xFF141C2B) else Color.White
    val borderColor = if (isDark) CyberBorderStroke else Color(0xFFDCE4EF)
    val headerTint = if (isDark) Color(0xFF1A2538) else Color(0xFFF3F6FB)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(0.9.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 1.5.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Tinted Day Header Band
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerTint)
                    .padding(horizontal = 13.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = dayLabel.uppercase(Locale("tr", "TR")),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isDark) 0.16f else 0.10f)
                    ) {
                        Text(
                            text = "${dayTransactions.size}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }

                if (dayIncome > 0 || dayExpense > 0) {
                    val netAccent = if (dayNet >= 0) mint else coral
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = netAccent.copy(alpha = if (isDark) 0.16f else 0.11f)
                    ) {
                        Text(
                            text = "${if (dayNet >= 0) "+" else ""}${currencyFormat.format(dayNet)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = netAccent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.7.dp, color = borderColor.copy(alpha = 0.8f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                dayTransactions.forEach { tx ->
                    HistoryRecessedTxRow(
                        tx = tx,
                        dateText = itemDateSdf.format(Date(tx.timestamp)),
                        currencyFormat = currencyFormat,
                        mint = mint,
                        coral = coral,
                        sky = sky,
                        amber = amber,
                        onClick = { onSelectTransaction(tx) },
                        onTogglePaid = onTogglePaid
                    )
                }
            }
        }
    }
}

/**
 * Flat sorted ledger card (for Amount or Category sorting).
 */
@Composable
fun HistoryFlatLedgerCard(
    sortTitle: String,
    transactions: List<Transaction>,
    itemDateSdf: SimpleDateFormat,
    currencyFormat: NumberFormat,
    onSelectTransaction: (Transaction) -> Unit,
    onTogglePaid: ((Transaction, Boolean) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)
    val amber = if (isDark) CyberNeonOrange else Color(0xFFD97706)

    val cardBg = if (isDark) Color(0xFF141C2B) else Color.White
    val borderColor = if (isDark) CyberBorderStroke else Color(0xFFDCE4EF)
    val headerTint = if (isDark) Color(0xFF1A2538) else Color(0xFFF3F6FB)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(0.9.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 1.5.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerTint)
                    .padding(horizontal = 13.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SIRALAMA · ${sortTitle.uppercase(Locale("tr", "TR"))}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${transactions.size} işlem",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider(thickness = 0.7.dp, color = borderColor.copy(alpha = 0.8f))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                transactions.forEach { tx ->
                    HistoryRecessedTxRow(
                        tx = tx,
                        dateText = itemDateSdf.format(Date(tx.timestamp)),
                        currencyFormat = currencyFormat,
                        mint = mint,
                        coral = coral,
                        sky = sky,
                        amber = amber,
                        onClick = { onSelectTransaction(tx) },
                        onTogglePaid = onTogglePaid
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryRecessedTxRow(
    tx: Transaction,
    dateText: String,
    currencyFormat: NumberFormat,
    mint: Color,
    coral: Color,
    sky: Color,
    amber: Color,
    onClick: () -> Unit,
    onTogglePaid: ((Transaction, Boolean) -> Unit)?
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val rowBg = if (isDark) Color(0xFF0D131F) else Color(0xFFF8FAFC)
    val rowBorder = if (isDark) Color(0xFF1F2B42) else Color(0xFFE6ECF4)

    val typeColor = when (tx.type) {
        TransactionType.INCOME -> mint
        TransactionType.EXPENSE -> coral
        TransactionType.SAVING -> sky
    }
    val typeSign = when (tx.type) {
        TransactionType.INCOME -> "+"
        TransactionType.EXPENSE -> "-"
        TransactionType.SAVING -> ""
    }
    val icon = resolveHistoryTxIcon(tx)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(13.dp),
        color = rowBg,
        border = BorderStroke(0.8.dp, rowBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_row_${tx.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(typeColor.copy(alpha = if (isDark) 0.16f else 0.11f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = typeColor, modifier = Modifier.size(19.dp))
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val metaParts = buildList {
                    if (tx.category.isNotBlank() && !tx.category.equals(tx.title, ignoreCase = true)) {
                        add(tx.category)
                    }
                    if (!tx.person.isNullOrBlank()) {
                        add(tx.person)
                    }
                    if (tx.type == TransactionType.SAVING && (tx.quantity ?: 0.0) > 0.0) {
                        val qtyStr = com.example.util.FormatUtil.getNumberFormat(2).format(tx.quantity)
                        add("$qtyStr birim")
                    }
                    add(dateText)
                }
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$typeSign${currencyFormat.format(tx.amount)}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontFeatureSettings = "tnum",
                        fontSize = 14.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = typeColor,
                    softWrap = false,
                    maxLines = 1
                )
                if (tx.type == TransactionType.EXPENSE) {
                    Spacer(modifier = Modifier.height(3.dp))
                    val statusAccent = if (tx.isPaid) mint else amber
                    Surface(
                        onClick = { onTogglePaid?.invoke(tx, !tx.isPaid) },
                        enabled = onTogglePaid != null,
                        shape = RoundedCornerShape(6.dp),
                        color = statusAccent.copy(alpha = if (isDark) 0.16f else 0.12f),
                        border = BorderStroke(0.5.dp, statusAccent.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (tx.isPaid) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = statusAccent,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = if (tx.isPaid) "Ödendi" else "Bekliyor",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = statusAccent
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Executive Transaction Detail & Quick Action Modal Bottom Sheet.
 * Replaces cramped anchored DropdownMenu with clear metadata + tactile 48dp action buttons.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryTransactionDetailSheet(
    tx: Transaction,
    currencyFormat: NumberFormat,
    onDismiss: () -> Unit,
    onTogglePaid: ((Transaction, Boolean) -> Unit)?,
    onRepeat: ((Transaction) -> Unit)?,
    onEdit: ((Transaction) -> Unit)?,
    onRequestDelete: (Transaction) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)
    val amber = if (isDark) CyberNeonOrange else Color(0xFFD97706)
    val wellBg = if (isDark) Color(0xFF0D131F) else Color(0xFFF8FAFC)
    val borderColor = if (isDark) CyberBorderStroke else Color(0xFFE2E8F0)

    val typeColor = when (tx.type) {
        TransactionType.INCOME -> mint
        TransactionType.EXPENSE -> coral
        TransactionType.SAVING -> sky
    }
    val typeLabel = when (tx.type) {
        TransactionType.INCOME -> "Gelir"
        TransactionType.EXPENSE -> "Gider"
        TransactionType.SAVING -> "Birikim"
    }
    val typeSign = when (tx.type) {
        TransactionType.INCOME -> "+"
        TransactionType.EXPENSE -> "-"
        TransactionType.SAVING -> ""
    }
    val fullDateSdf = remember { SimpleDateFormat("dd MMMM yyyy, EEEE", Locale("tr", "TR")) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (isDark) Color(0xFF131B2B) else Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Summary Block
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(typeColor.copy(alpha = if (isDark) 0.18f else 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(resolveHistoryTxIcon(tx), contentDescription = null, tint = typeColor, modifier = Modifier.size(24.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tx.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = fullDateSdf.format(Date(tx.timestamp)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = typeColor.copy(alpha = if (isDark) 0.18f else 0.12f)
                ) {
                    Text(
                        text = typeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = typeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Recessed Metadata Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = wellBg,
                border = BorderStroke(0.8.dp, borderColor)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tutar", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "$typeSign${currencyFormat.format(tx.amount)}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = typeColor
                        )
                    }
                    HorizontalDivider(thickness = 0.6.dp, color = borderColor.copy(alpha = 0.7f))
                    HistoryDetailMetaLine("Kategori", tx.category.ifBlank { "Belirtilmedi" })
                    if (!tx.person.isNullOrBlank()) {
                        HistoryDetailMetaLine("Kişi", tx.person)
                    }
                    if (tx.type == TransactionType.EXPENSE) {
                        HistoryDetailMetaLine(
                            label = "Ödeme Durumu",
                            value = if (tx.isPaid) "Ödendi" else "Bekliyor",
                            valueColor = if (tx.isPaid) mint else amber
                        )
                    }
                    if (tx.type == TransactionType.SAVING && (tx.quantity ?: 0.0) > 0.0) {
                        val qtyStr = com.example.util.FormatUtil.getNumberFormat(2).format(tx.quantity)
                        HistoryDetailMetaLine("Miktar", "$qtyStr birim")
                        if ((tx.unitPrice ?: 0.0) > 0.0) {
                            HistoryDetailMetaLine("Alış Birim Fiyatı", currencyFormat.format(tx.unitPrice))
                        }
                    }
                }
            }

            // Primary Action Buttons
            if (tx.type == TransactionType.EXPENSE && onTogglePaid != null) {
                val targetPaid = !tx.isPaid
                val actionAccent = if (targetPaid) mint else amber
                Button(
                    onClick = {
                        onTogglePaid(tx, targetPaid)
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("history_sheet_toggle_paid"),
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = actionAccent,
                        contentColor = Color(0xFF06101B)
                    )
                ) {
                    Icon(
                        imageVector = if (targetPaid) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (targetPaid) "Ödendi Olarak İşaretle" else "Bekliyor Olarak İşaretle",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onRepeat != null) {
                    OutlinedButton(
                        onClick = {
                            onRepeat(tx)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("history_sheet_repeat"),
                        shape = RoundedCornerShape(13.dp),
                        border = BorderStroke(0.9.dp, borderColor)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tekrarla", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
                if (onEdit != null) {
                    OutlinedButton(
                        onClick = {
                            onEdit(tx)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("history_sheet_edit"),
                        shape = RoundedCornerShape(13.dp),
                        border = BorderStroke(0.9.dp, borderColor)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Düzenle", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onRequestDelete(tx)
                    },
                    modifier = Modifier
                        .height(46.dp)
                        .testTag("history_sheet_delete"),
                    shape = RoundedCornerShape(13.dp),
                    border = BorderStroke(0.9.dp, coral.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = coral),
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun HistoryDetailMetaLine(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            textAlign = TextAlign.End
        )
    }
}

private fun resolveHistoryTxIcon(tx: Transaction): ImageVector {
    val cat = tx.category.lowercase(Locale("tr"))
    return when {
        tx.type == TransactionType.INCOME -> Icons.AutoMirrored.Rounded.TrendingUp
        tx.type == TransactionType.SAVING -> Icons.Rounded.Savings
        cat.contains("kira") -> Icons.Rounded.Home
        cat.contains("market") -> Icons.Rounded.ShoppingCart
        cat.contains("fatura") -> Icons.Rounded.ReceiptLong
        cat.contains("kredi") -> Icons.Rounded.CreditCard
        cat.contains("ulaşım") || cat.contains("yakıt") -> Icons.Rounded.DirectionsCar
        cat.contains("sağlık") -> Icons.Rounded.LocalHospital
        else -> Icons.Rounded.Payments
    }
}
