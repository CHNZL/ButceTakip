package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TabularAmountStyle
import com.example.ui.theme.TabularHeroStyle

/**
 * Shared immutable data models for [ExecutiveHeroCard] — the single unified
 * top summary card used across all 6 main screens (Anasayfa, Gelirler, Ödemeler,
 * Birikim, Geçmiş, Analiz) so card dimensions, padding, typography, and every
 * internal row's vertical offset stay pixel-locked across tab transitions.
 */
data class ExecutiveHeroSegment(
    val weight: Float,
    val color: Color
)

data class ExecutiveHeroKpiTileData(
    val label: String,
    val value: String,
    val accentColor: Color,
    val valueColor: Color = Color(0xFFF8FAFC),
    val onClick: (() -> Unit)? = null,
    val testTag: String? = null
)

data class ExecutiveHeroRightPill(
    val text: String,
    val textColor: Color = Color(0xFFCBD5E1),
    val containerColor: Color = Color.White.copy(alpha = 0.08f),
    val borderColor: Color? = null,
    val icon: ImageVector? = null,
    val useMono: Boolean = false
)

/**
 * Pixel-Locked Executive Hero Card (total height = 214.dp at 1.0x font scale):
 *  - Top/Bottom padding: 14.dp | Horizontal padding: 16.dp
 *  - Row 1 (30.dp): Uppercase title + period tag pill  |  status pill + optional visibility/action
 *  - Gap: 8.dp
 *  - Row 2 (42.dp): Giant 33.sp tabular headline amount  |  optional 28.dp 1-line metric pill
 *  - Gap: 7.dp
 *  - Row 3 (18.dp): Single-line insight text OR legend row (always ABOVE progress bar)
 *  - Gap: 7.dp
 *  - Row 4 (6.dp):  Proportional segmented progress/allocation bar
 *  - Gap: 12.dp
 *  - Row 5 (56.dp): 3 equal-width recessed glass KPI tiles (2 lines each, identical geometry)
 */
@Composable
fun ExecutiveHeroCard(
    title: String,
    tag: String?,
    headlineText: String,
    headlineColor: Color = Color(0xFFF8FAFC),
    gradientColors: List<Color>,
    primaryGlowColor: Color,
    secondaryGlowColor: Color,
    borderStartColor: Color = primaryGlowColor,
    borderEndColor: Color = secondaryGlowColor,
    headerStatusBadge: (@Composable () -> Unit)? = null,
    headerTrailingAction: (@Composable () -> Unit)? = null,
    headlineRightPill: ExecutiveHeroRightPill? = null,
    insightText: String? = null,
    insightAnnotatedText: AnnotatedString? = null,
    insightCustomRow: (@Composable RowScope.() -> Unit)? = null,
    segments: List<ExecutiveHeroSegment> = emptyList(),
    tiles: List<ExecutiveHeroKpiTileData>,
    cardTestTag: String? = null,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val subtleText = Color(0xFFA3B4CA)
    val trackBg = Color.White.copy(alpha = 0.11f)

    val cardGradient = Brush.linearGradient(
        colors = gradientColors,
        start = Offset(0f, 0f),
        end = Offset(900f, 600f)
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            borderStartColor.copy(alpha = if (isDark) 0.50f else 0.60f),
            Color.White.copy(alpha = 0.14f),
            borderEndColor.copy(alpha = 0.34f)
        )
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (cardTestTag != null) Modifier.testTag(cardTestTag) else Modifier),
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
                            colors = listOf(primaryGlowColor.copy(alpha = 0.18f), Color.Transparent),
                            center = Offset(size.width * 0.88f, size.height * 0.12f),
                            radius = size.width * 0.56f
                        ),
                        radius = size.width * 0.56f,
                        center = Offset(size.width * 0.88f, size.height * 0.12f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(secondaryGlowColor.copy(alpha = 0.11f), Color.Transparent),
                            center = Offset(size.width * 0.12f, size.height * 0.92f),
                            radius = size.width * 0.45f
                        ),
                        radius = size.width * 0.45f,
                        center = Offset(size.width * 0.12f, size.height * 0.92f)
                    )
                }
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // ROW 1: Header Strip (locked 30.dp minimum height)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 30.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp,
                            color = subtleText,
                            softWrap = false,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!tag.isNullOrBlank()) {
                            Surface(
                                color = Color.White.copy(alpha = 0.09f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFCBD5E1),
                                    softWrap = false,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (headerStatusBadge != null || headerTrailingAction != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            headerStatusBadge?.invoke()
                            headerTrailingAction?.invoke()
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // ROW 2: Giant Tabular Headline + Optional Compact 1-Line Right Pill (locked 42.dp minimum height)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 42.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = headlineText,
                        style = TabularHeroStyle,
                        fontSize = 33.sp,
                        lineHeight = 38.sp,
                        color = headlineColor,
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (headlineRightPill != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = headlineRightPill.containerColor,
                            border = headlineRightPill.borderColor?.let { BorderStroke(0.65.dp, it) },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.heightIn(min = 26.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (headlineRightPill.icon != null) {
                                    Icon(
                                        imageVector = headlineRightPill.icon,
                                        contentDescription = null,
                                        tint = headlineRightPill.textColor,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = headlineRightPill.text,
                                    fontFamily = if (headlineRightPill.useMono) JetBrainsMonoFamily else null,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = headlineRightPill.textColor,
                                    softWrap = false,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(7.dp))

                // ROW 3: Single-Line Insight or Legend Row (locked 18.dp minimum height, ALWAYS above bar)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when {
                        insightCustomRow != null -> insightCustomRow()
                        insightAnnotatedText != null -> Text(
                            text = insightAnnotatedText,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            color = subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        insightText != null -> Text(
                            text = insightText,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            color = subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(7.dp))

                // ROW 4: Proportional Segmented Bar (locked exact 6.dp height)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(trackBg),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val activeSegments = segments.filter { it.weight > 0f }
                    activeSegments.forEach { seg ->
                        Box(
                            modifier = Modifier
                                .weight(seg.weight.coerceAtLeast(0.02f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(seg.color)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // ROW 5: 3 Recessed Glass KPI Tiles (locked 56.dp minimum height, identical 2-line anatomy)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tiles.forEach { tile ->
                        ExecutiveHeroGlassTile(
                            tile = tile,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExecutiveHeroStatusPill(
    text: String,
    accentColor: Color,
    icon: ImageVector? = null,
    showDot: Boolean = icon == null,
    useMono: Boolean = false
) {
    Surface(
        color = accentColor.copy(alpha = 0.17f),
        border = BorderStroke(0.65.dp, accentColor.copy(alpha = 0.42f)),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.heightIn(min = 24.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(12.dp)
                )
            } else if (showDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = if (useMono) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
                    fontFeatureSettings = if (useMono) "tnum" else null
                ),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                softWrap = false,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ExecutiveHeroVisibilityButton(
    isHidden: Boolean,
    contentDescription: String,
    onToggle: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .clickable { onToggle() }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
            contentDescription = contentDescription,
            tint = Color(0xFFCBD5E1),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun ExecutiveHeroGlassTile(
    tile: ExecutiveHeroKpiTileData,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(13.dp))
            .then(if (tile.onClick != null) Modifier.clickable { tile.onClick.invoke() } else Modifier)
            .then(if (tile.testTag != null) Modifier.testTag(tile.testTag) else Modifier),
        shape = RoundedCornerShape(13.dp),
        color = Color.White.copy(alpha = 0.065f),
        border = BorderStroke(0.7.dp, tile.accentColor.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 9.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(tile.accentColor)
                    )
                    Text(
                        text = tile.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFB6C4D8),
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (tile.onClick != null) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = tile.accentColor.copy(alpha = 0.75f),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Text(
                text = tile.value,
                style = TabularAmountStyle,
                fontSize = 13.5.sp,
                color = tile.valueColor,
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
