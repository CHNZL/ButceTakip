package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BankRate
import com.example.data.GoldPrice
import com.example.data.MarketPriceAlarm
import com.example.data.MarketScheduleConfig
import com.example.ui.theme.*

/**
 * High-Contrast Live Market Terminal Strip for the top of Anasayfa.
 * Distinct dark obsidian-gold gradient terminal aesthetic in both Light & Dark themes
 * with a pulsing live beacon, recessed asset capsules (GRAM, USD, EUR, ÇEYREK),
 * and an unmistakable Market Desk & Alarm trigger on the right.
 */
@Composable
fun HomeLiveTickerStrip(
    goldPrices: List<GoldPrice>,
    bankRates: List<BankRate>,
    ziraatRates: List<BankRate>,
    isFetching: Boolean,
    activeAlertsCount: Int = 0,
    onOpenMarketSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val goldAccent = Color(0xFFFBBF24)
    val mintAccent = Color(0xFF34D399)
    val cyanAccent = Color(0xFF38BDF8)

    val ribbonBrush = if (isDark) {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF1C170D),
                Color(0xFF131B29),
                Color(0xFF0E1D23)
            )
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF121826),
                Color(0xFF192234),
                Color(0xFF12232B)
            )
        )
    }
    val borderBrush = Brush.horizontalGradient(
        colors = listOf(
            goldAccent.copy(alpha = if (isDark) 0.52f else 0.65f),
            Color.White.copy(alpha = 0.14f),
            mintAccent.copy(alpha = 0.40f)
        )
    )

    // Subtle live pulsing dot animation
    val infiniteTransition = rememberInfiniteTransition(label = "marketLivePulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val gramGold = remember(goldPrices) {
        goldPrices.firstOrNull { it.name.contains("gram", ignoreCase = true) } ?: goldPrices.firstOrNull()
    }
    val ceyrekGold = remember(goldPrices) {
        goldPrices.firstOrNull {
            it.name.contains("çeyrek", ignoreCase = true) || it.name.contains("ceyrek", ignoreCase = true)
        }
    }
    val usdRate = remember(bankRates, ziraatRates) {
        bankRates.firstOrNull { it.code.equals("USD", ignoreCase = true) }
            ?: ziraatRates.firstOrNull { it.code.equals("USD", ignoreCase = true) }
    }
    val eurRate = remember(bankRates, ziraatRates) {
        bankRates.firstOrNull { it.code.equals("EUR", ignoreCase = true) }
            ?: ziraatRates.firstOrNull { it.code.equals("EUR", ignoreCase = true) }
    }

    val tickers = remember(gramGold, ceyrekGold, usdRate, eurRate) {
        buildList {
            if (gramGold != null) add(Triple("GRAM", gramGold.sell.ifBlank { gramGold.buy }, goldAccent))
            if (usdRate != null && usdRate.sell != "0,00" && usdRate.sell != "-") add(Triple("USD", usdRate.sell, mintAccent))
            if (eurRate != null && eurRate.sell != "0,00" && eurRate.sell != "-") add(Triple("EUR", eurRate.sell, cyanAccent))
            if (ceyrekGold != null) add(Triple("ÇEYREK", ceyrekGold.sell.ifBlank { ceyrekGold.buy }, goldAccent))
        }
    }

    val beaconColor = if (isFetching) goldAccent else mintAccent

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .clickable { onOpenMarketSheet() }
            .testTag("home_live_ticker_strip"),
        shape = RoundedCornerShape(15.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderBrush),
        shadowElevation = if (isDark) 2.dp else 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ribbonBrush)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Pulsing CANLI Pill
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = beaconColor.copy(alpha = 0.16f),
                border = BorderStroke(0.6.dp, beaconColor.copy(alpha = 0.42f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier.size(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(beaconColor.copy(alpha = pulseAlpha * 0.45f))
                        )
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(beaconColor)
                        )
                    }
                    Text(
                        text = if (isFetching) "YÜKLENİYOR" else "CANLI",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp,
                        color = beaconColor,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (tickers.isEmpty()) {
                Text(
                    text = if (isFetching) "Canlı piyasa kurları alınıyor..." else "Altın & Döviz Piyasa Masası",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFCBD5E1),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tickers.forEach { (code, price, accent) ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.075f),
                            border = BorderStroke(0.6.dp, accent.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = code,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accent,
                                    softWrap = false,
                                    maxLines = 1
                                )
                                Text(
                                    text = price,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF8FAFC),
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            if (activeAlertsCount > 0) {
                Surface(
                    color = goldAccent.copy(alpha = 0.22f),
                    border = BorderStroke(0.6.dp, goldAccent.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "Aktif Piyasa Alarmları",
                            tint = goldAccent,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "$activeAlertsCount",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = goldAccent,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
            }

            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Tüm Piyasaları Aç",
                    tint = goldAccent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Full Live Market Drawer / Sheet opened on tapping the Home Ticker Strip.
 * Includes live rates with 1-tap price alarm buttons and a dedicated Notifications & Alarms tab.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeMarketBottomSheet(
    goldPrices: List<GoldPrice>,
    isFetchingGold: Boolean,
    lastGoldUpdate: String?,
    onRefreshGold: () -> Unit,
    bankRates: List<BankRate>,
    isFetchingBank: Boolean,
    lastBankUpdate: String?,
    onRefreshBank: () -> Unit,
    ziraatRates: List<BankRate>,
    isFetchingZiraat: Boolean,
    lastZiraatUpdate: String?,
    onRefreshZiraat: () -> Unit,
    scheduleConfig: MarketScheduleConfig = MarketScheduleConfig(),
    priceAlarms: List<MarketPriceAlarm> = emptyList(),
    onUpdateSchedule: (MarketScheduleConfig) -> Unit = {},
    onSaveAlarm: (MarketPriceAlarm) -> Unit = {},
    onToggleAlarm: (String, Boolean) -> Unit = { _, _ -> },
    onDeleteAlarm: (String) -> Unit = {},
    onSendTestSummary: ((Boolean, String) -> Unit) -> Unit = {},
    onDismiss: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var activeSection by remember { mutableIntStateOf(0) } // 0 = Kurlar, 1 = Bildirim & Alarm
    var selectedSource by remember { mutableIntStateOf(0) }
    var quickAlarmAssetKey by remember { mutableStateOf<String?>(null) }

    val currentFetching = when (selectedSource) {
        0 -> isFetchingGold
        1 -> isFetchingBank
        else -> isFetchingZiraat
    }
    val currentLastUpdate = when (selectedSource) {
        0 -> lastGoldUpdate
        1 -> lastBankUpdate
        else -> lastZiraatUpdate
    }
    val activeCount = priceAlarms.count { it.isEnabled } + if (scheduleConfig.enabled) 1 else 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Canlı Piyasa Masası",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!currentLastUpdate.isNullOrBlank() && activeSection == 0) {
                        Text(
                            text = "Son güncelleme: $currentLastUpdate",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (activeSection == 1) {
                        Text(
                            text = "Saatlik özetler ve hedef fiyat alarmları",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (activeSection == 0) {
                    IconButton(
                        onClick = {
                            when (selectedSource) {
                                0 -> onRefreshGold()
                                1 -> onRefreshBank()
                                else -> onRefreshZiraat()
                            }
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        if (currentFetching) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Yenile",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Top Segmented Switch: Canlı Kurlar vs Bildirim & Alarm
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isDark) CyberDarkSurfaceVariant else CyberLightSurfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MarketTabPill(
                    title = "Canlı Kurlar",
                    isSelected = activeSection == 0,
                    modifier = Modifier.weight(1f)
                ) { activeSection = 0 }
                MarketTabPill(
                    title = if (activeCount > 0) "Bildirim & Alarm ($activeCount)" else "Bildirim & Alarm",
                    isSelected = activeSection == 1,
                    modifier = Modifier.weight(1f)
                ) { activeSection = 1 }
            }

            if (activeSection == 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isDark) CyberDarkSurfaceVariant else CyberLightSurfaceVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MarketTabPill("Altın (Sivas)", selectedSource == 0, Modifier.weight(1f)) { selectedSource = 0 }
                    MarketTabPill("Yapı Kredi", selectedSource == 1, Modifier.weight(1f)) { selectedSource = 1 }
                    MarketTabPill("Ziraat", selectedSource == 2, Modifier.weight(1f)) { selectedSource = 2 }
                }

                val items = when (selectedSource) {
                    0 -> goldPrices.map { Triple("gp_${it.name}", it.name to "Altın", it.buy to it.sell) }
                    1 -> bankRates.map { Triple("yk_${it.code}", it.code to it.name, it.buy to it.sell) }
                    else -> ziraatRates.map { Triple("zr_${it.code}", it.code to it.name, it.buy to it.sell) }
                }

                if (items.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (currentFetching) "Piyasa kurları alınıyor..." else "Veri alınamadı, yenilemeyi deneyin.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (isDark) CyberDarkSurfaceVariant.copy(alpha = 0.55f) else Color(0xFFF8FAFC))
                    ) {
                        items.forEachIndexed { idx, (assetKey, titlePair, prices) ->
                            val hasAlarm = priceAlarms.any { it.assetKey == assetKey && it.isEnabled }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = titlePair.first,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = titlePair.second,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Alış", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = prices.first,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Satış", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = prices.second,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            quickAlarmAssetKey = assetKey
                                            activeSection = 1
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (hasAlarm) Icons.Rounded.NotificationsActive else Icons.Rounded.AddAlert,
                                            contentDescription = "${titlePair.first} için fiyat alarmı kur",
                                            tint = if (hasAlarm) CyberNeonOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            if (idx < items.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.6.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                MarketAlertsControlPanel(
                    scheduleConfig = scheduleConfig,
                    priceAlarms = priceAlarms,
                    goldPrices = goldPrices,
                    bankRates = bankRates,
                    ziraatRates = ziraatRates,
                    onUpdateSchedule = onUpdateSchedule,
                    onSaveAlarm = onSaveAlarm,
                    onToggleAlarm = onToggleAlarm,
                    onDeleteAlarm = onDeleteAlarm,
                    onSendTestSummary = onSendTestSummary,
                    preselectedAssetKeyForNewAlarm = quickAlarmAssetKey,
                    onConsumePreselectedAsset = { quickAlarmAssetKey = null }
                )
            }
        }
    }
}
