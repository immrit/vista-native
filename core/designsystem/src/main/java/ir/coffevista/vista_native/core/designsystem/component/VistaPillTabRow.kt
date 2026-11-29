package ir.coffevista.vista_native.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.designsystem.motion.vistaPressScale
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily

/**
 * Unified Liquid Glass pill tab bar replacing raw Material3 TabRow/ScrollableTabRow.
 */
@Composable
fun VistaPillTabRow(
    titles: List<String>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 4.dp),
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val containerColor = if (isDark) Color(0xFF171B22) else Color(0xFFEBEEF3)
    val borderColor = if (isDark) Color(0x1EFFFFFF) else Color(0x12000000)

    val rowModifier = modifier
        .clip(RoundedCornerShape(16.dp))
        .background(containerColor)
        .border(0.75.dp, borderColor, RoundedCornerShape(16.dp))
        .padding(4.dp)
        .let { base ->
            if (scrollable) {
                base.horizontalScroll(rememberScrollState()).padding(contentPadding)
            } else {
                base.fillMaxWidth()
            }
        }

    Row(
        modifier = rowModifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        titles.forEachIndexed { index, title ->
            val selected = index == selectedIndex
            val pillBg by animateColorAsState(
                targetValue = when {
                    selected && isDark -> Color(0xFF232B38)
                    selected -> Color.White
                    else -> Color.Transparent
                },
                animationSpec = spring(stiffness = 520f, dampingRatio = 0.85f),
                label = "vista-pill-tab-bg",
            )
            val textColor by animateColorAsState(
                targetValue = if (selected) {
                    VistaBrandColors.ViuBlue
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                label = "vista-pill-tab-fg",
            )
            val haptics = rememberVistaHaptics()
            val interactionSource = remember { MutableInteractionSource() }
            val tabMod = if (scrollable) {
                Modifier
            } else {
                Modifier.weight(1f)
            }
            Box(
                modifier = tabMod
                    .vistaPressScale(pressedScale = 0.96f, interactionSource = interactionSource)
                    .clip(RoundedCornerShape(12.dp))
                    .background(pillBg)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Tab,
                    ) {
                        haptics.tap()
                        onTabSelected(index)
                    }
                    .padding(horizontal = if (scrollable) 14.dp else 8.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = title,
                    fontFamily = VistaFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
