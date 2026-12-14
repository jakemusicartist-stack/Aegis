package com.shivam.aegis.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivam.aegis.ui.theme.AegisColors
import com.shivam.aegis.ui.theme.AegisIcons

@Composable
fun ProtectionModuleRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    statusSubtitle: String,
    statusColor: Color = AegisColors.TextSecondary,
    checked: Boolean,
    toggleEnabled: Boolean,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    onRowClick: (() -> Unit)? = null,
    trailingCountLabel: String? = null,
    expanded: Boolean = false,
    expandedContent: (@Composable () -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isPressed && onRowClick != null) AegisColors.ElevatedGlass else Color.Transparent)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 68.dp)
                .then(
                    if (onRowClick != null) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRowClick()
                        }
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Apple Settings 32dp squircle badge (9dp radius, 15% tint, 17dp hairline icon)
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(iconTint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(17.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.2).sp,
                    color = AegisColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = statusSubtitle,
                    fontSize = 13.sp,
                    color = statusColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (onCheckedChange != null) {
                AppleToggleSwitch(
                    checked = checked,
                    enabled = toggleEnabled,
                    onCheckedChange = onCheckedChange
                )
            } else if (trailingCountLabel != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = trailingCountLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = AegisColors.AppleBlue,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    Icon(
                        imageVector = AegisIcons.ChevronRight,
                        contentDescription = null,
                        tint = AegisColors.TextTertiary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        if (expandedContent != null) {
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)) +
                    expandVertically(spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 60.dp, end = 16.dp, bottom = 14.dp)
                ) {
                    HorizontalDivider(thickness = 0.5.dp, color = AegisColors.HairlineDivider)
                    Spacer(modifier = Modifier.height(10.dp))
                    expandedContent()
                }
            }
        }
    }
}

@Composable
fun InsetHairlineDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 56.dp),
        thickness = 0.5.dp,
        color = AegisColors.HairlineDivider
    )
}
