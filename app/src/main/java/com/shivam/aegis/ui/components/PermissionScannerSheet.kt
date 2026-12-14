package com.shivam.aegis.ui.components

import android.Manifest
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivam.aegis.shizuku.RiskyAppPermissionItem
import com.shivam.aegis.ui.theme.AegisColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionScannerSheet(
    apps: List<RiskyAppPermissionItem>,
    shizukuReady: Boolean,
    isBusy: Boolean,
    onRevoke: (packageName: String, permission: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AegisColors.ElevatedGlass,
        contentColor = AegisColors.TextPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Mic & Location Audit",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
                color = AegisColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (shizukuReady) {
                    "User apps with Microphone or Background Location (core & banking excluded)."
                } else {
                    "Audit Mode • Authorize Shizuku to revoke sensor permissions."
                },
                fontSize = 13.sp,
                color = AegisColors.TextSecondary
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (apps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(AegisColors.GroupSurface)
                        .border(0.5.dp, AegisColors.HairlineDivider, RoundedCornerShape(18.dp))
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No unessential apps hold Mic or Background Location.",
                        fontSize = 13.5.sp,
                        color = AegisColors.AppleGreen,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .clip(RoundedCornerShape(18.dp))
                        .background(AegisColors.GroupSurface)
                        .border(0.75.dp, AegisColors.SpecularStroke, RoundedCornerShape(18.dp))
                ) {
                    itemsIndexed(apps, key = { _, item -> item.packageName }) { index, app ->
                        Column(modifier = Modifier.animateItem()) {
                            RiskyAppRow(
                                item = app,
                                shizukuReady = shizukuReady,
                                isBusy = isBusy,
                                onRevoke = onRevoke
                            )
                            if (index < apps.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 58.dp),
                                    thickness = 0.5.dp,
                                    color = AegisColors.HairlineDivider
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RiskyAppRow(
    item: RiskyAppPermissionItem,
    shizukuReady: Boolean,
    isBusy: Boolean,
    onRevoke: (String, String) -> Unit
) {
    val iconBitmap = remember(item.packageName) { drawableToBitmap(item.icon) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap.asImageBitmap(),
                contentDescription = item.appName,
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AegisColors.ElevatedGlass),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.appName.take(1).uppercase(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AegisColors.TextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.appName,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = AegisColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (item.hasMicPermission) {
                    SensorBadge(text = "Mic", color = AegisColors.AppleAmber)
                }
                if (item.hasBackgroundLocation) {
                    SensorBadge(text = "Background Loc", color = AegisColors.AppleRed)
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.End
        ) {
            if (item.hasMicPermission) {
                RevokePill(
                    label = "Revoke Mic",
                    enabled = shizukuReady && !isBusy,
                    onClick = { onRevoke(item.packageName, Manifest.permission.RECORD_AUDIO) }
                )
            }
            if (item.hasBackgroundLocation) {
                RevokePill(
                    label = "Revoke Loc",
                    enabled = shizukuReady && !isBusy,
                    onClick = {
                        onRevoke(item.packageName, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                    }
                )
            }
        }
    }
}

@Composable
private fun SensorBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .border(0.5.dp, color.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = color
        )
    }
}

@Composable
private fun RevokePill(label: String, enabled: Boolean, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (enabled) AegisColors.AppleRed.copy(alpha = 0.14f)
                else AegisColors.ElevatedGlass
            )
            .border(
                width = 0.5.dp,
                color = if (enabled) AegisColors.AppleRed.copy(alpha = 0.35f)
                else AegisColors.HairlineDivider,
                shape = RoundedCornerShape(50)
            )
            .clickable(enabled = enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 11.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) AegisColors.AppleRed else AegisColors.TextTertiary
        )
    }
}

private fun drawableToBitmap(drawable: Drawable?): Bitmap? {
    if (drawable == null) return null
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return drawable.bitmap
    }
    val w = drawable.intrinsicWidth.coerceAtLeast(1).coerceAtMost(96)
    val h = drawable.intrinsicHeight.coerceAtLeast(1).coerceAtMost(96)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}
