package com.shivam.aegis.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivam.aegis.safety.OemProfile
import com.shivam.aegis.safety.OemTelemetryCatalog
import com.shivam.aegis.shizuku.ShizukuStatus
import com.shivam.aegis.ui.theme.AegisColors
import com.shivam.aegis.ui.theme.AegisIcons

@Composable
fun OnboardingView(
    detectedProfile: OemProfile,
    selectedProfile: OemProfile,
    shizukuStatus: ShizukuStatus,
    isDownloadingShizuku: Boolean,
    downloadProgress: Float,
    statusTicker: String,
    onSelectProfile: (OemProfile) -> Unit,
    onSetupShizuku: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val deviceLabel = OemTelemetryCatalog.getDeviceLabel()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AegisColors.ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(26.dp))

            // Centered 56dp squircle emblem with SpecularStroke
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(AegisColors.ElevatedGlass)
                    .border(0.75.dp, AegisColors.SpecularStroke, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AegisIcons.Shield,
                    contentDescription = "Aegis",
                    tint = AegisColors.TextPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Aegis",
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.5).sp,
                color = AegisColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Reversible system privacy via Shizuku.",
                fontSize = 15.sp,
                color = AegisColors.TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Quiet translucent Shizuku Bridge status card (no loud solid blocks)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(AegisColors.GroupSurface)
                    .border(0.75.dp, AegisColors.SpecularStroke, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val (statusTitle, actionText, tintColor) = when (shizukuStatus) {
                    ShizukuStatus.READY_UID_2000 -> Triple(
                        "UID 2000 Bridge Ready",
                        "Active",
                        AegisColors.AppleGreen
                    )
                    ShizukuStatus.PERMISSION_REQUIRED -> Triple(
                        "Shizuku Running • Permission Needed",
                        "Authorize",
                        AegisColors.AppleBlue
                    )
                    ShizukuStatus.NOT_RUNNING -> Triple(
                        "Shizuku Installed • Start Wireless Debug",
                        "Open",
                        AegisColors.AppleAmber
                    )
                    ShizukuStatus.NOT_INSTALLED -> Triple(
                        "Shizuku Missing • Official GitHub APK",
                        if (isDownloadingShizuku) "Fetching..." else "Install",
                        AegisColors.AppleBlue
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = statusTitle,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AegisColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Hardware: $deviceLabel",
                            fontSize = 12.sp,
                            color = AegisColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(tintColor.copy(alpha = 0.14f))
                            .border(0.5.dp, tintColor.copy(alpha = 0.35f), RoundedCornerShape(50))
                            .clickable(
                                enabled = shizukuStatus != ShizukuStatus.READY_UID_2000 && !isDownloadingShizuku
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetupShizuku()
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = actionText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tintColor
                        )
                    }
                }

                AnimatedVisibility(visible = isDownloadingShizuku && downloadProgress > 0f) {
                    LinearProgressIndicator(
                        progress = { downloadProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = AegisColors.AppleBlue,
                        trackColor = AegisColors.ElevatedGlass
                    )
                }

                if (statusTicker.isNotBlank()) {
                    Text(
                        text = statusTicker,
                        fontSize = 11.5.sp,
                        color = AegisColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Section header
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "DEVICE PROFILE",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = AegisColors.TextSecondary,
                    modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                )
            }

            // Unified iOS Inset Grouped List for OEM selection (no radio circles)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(AegisColors.GroupSurface)
                    .border(0.75.dp, AegisColors.SpecularStroke, RoundedCornerShape(18.dp))
            ) {
                val orderedProfiles = buildList {
                    add(detectedProfile)
                    OemProfile.entries.filter { it != detectedProfile }.forEach { add(it) }
                }

                orderedProfiles.forEachIndexed { index, profile ->
                    val isSelected = profile == selectedProfile
                    val isDetected = profile == detectedProfile

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectProfile(profile)
                            }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = profile.displayName,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = AegisColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = profile.uiSkinName,
                            fontSize = 13.sp,
                            color = AegisColors.TextTertiary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (isDetected) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(AegisColors.AppleBlue.copy(alpha = 0.14f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Detected",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = AegisColors.AppleBlue
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = AegisIcons.Checkmark,
                                contentDescription = "Selected",
                                tint = AegisColors.AppleBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (index < orderedProfiles.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 16.dp),
                            thickness = 0.5.dp,
                            color = AegisColors.HairlineDivider
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Minimal centered lock + TextTertiary guarantee caption
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = AegisIcons.LockDns,
                    contentDescription = null,
                    tint = AegisColors.TextTertiary,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(13.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Core OS, telephony, biometrics & banking apps are permanently locked from modification.",
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = AegisColors.TextTertiary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // High-contrast Apple monochrome primary CTA pinned cleanly above gesture bar
        Button(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onContinue()
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AegisColors.TextPrimary,
                contentColor = Color.Black
            )
        ) {
            Text(
                text = "Continue with ${selectedProfile.displayName}",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
