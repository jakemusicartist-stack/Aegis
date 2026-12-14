package com.shivam.aegis

import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivam.aegis.safety.OemTelemetryCatalog
import com.shivam.aegis.shizuku.ShizukuStatus
import com.shivam.aegis.ui.components.AnimatedScoreRing
import com.shivam.aegis.ui.components.InsetHairlineDivider
import com.shivam.aegis.ui.components.OnboardingView
import com.shivam.aegis.ui.components.PermissionScannerSheet
import com.shivam.aegis.ui.components.ProtectionModuleRow
import com.shivam.aegis.ui.theme.AegisColors
import com.shivam.aegis.ui.theme.AegisIcons
import com.shivam.aegis.ui.theme.AegisTheme
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {

    private val viewModel: PrivacyViewModel by viewModels()

    private val binderListener = Shizuku.OnBinderReceivedListener {
        viewModel.onShizukuStateChanged()
    }
    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        viewModel.onShizukuStateChanged()
    }
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        if (grantResult == PackageManager.PERMISSION_GRANTED) {
            viewModel.onShizukuStateChanged()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        Shizuku.addBinderReceivedListenerSticky(binderListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionListener)

        setContent {
            AegisTheme {
                val state by viewModel.uiState.collectAsState()

                Scaffold(
                    containerColor = AegisColors.ObsidianBg
                ) { _ ->
                    AnimatedContent(
                        targetState = state.showOnboarding,
                        transitionSpec = {
                            fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                        },
                        modifier = Modifier.fillMaxSize(),
                        label = "RootScreen"
                    ) { isOnboarding ->
                        if (isOnboarding) {
                            OnboardingView(
                                detectedProfile = state.detectedOem,
                                selectedProfile = state.selectedOem,
                                shizukuStatus = state.shizukuStatus,
                                isDownloadingShizuku = state.isDownloadingShizuku,
                                downloadProgress = state.batchProgress,
                                statusTicker = state.statusTicker,
                                onSelectProfile = viewModel::selectOnboardingOem,
                                onSetupShizuku = viewModel::handleShizukuAction,
                                onContinue = viewModel::completeOnboarding
                            )
                        } else {
                            AegisDashboard(
                                state = state,
                                viewModel = viewModel
                            )
                        }
                    }

                    if (state.scannerSheetVisible) {
                        PermissionScannerSheet(
                            apps = state.riskyApps,
                            shizukuReady = state.shizukuStatus == ShizukuStatus.READY_UID_2000,
                            isBusy = state.isBusy,
                            onRevoke = viewModel::revokeAppPermission,
                            onDismiss = viewModel::closeScannerSheet
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onShizukuStateChanged()
    }

    override fun onDestroy() {
        super.onDestroy()
        Shizuku.removeBinderReceivedListener(binderListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(permissionListener)
    }
}

@Composable
private fun AegisDashboard(
    state: PrivacyUiState,
    viewModel: PrivacyViewModel
) {
    val haptic = LocalHapticFeedback.current
    val shizukuReady = state.shizukuStatus == ShizukuStatus.READY_UID_2000
    val report = state.report
    val allActive = report.activeModuleCount >= 4 &&
        report.listeningShieldActive &&
        report.telemetryBlocked &&
        report.adGuardDnsActive &&
        report.speedOptimized

    val hardwareLabel = OemTelemetryCatalog.getDeviceLabel()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AegisColors.ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 12.dp,
            bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Large iOS Navigation Title + Compact Capsule Pill + Clean Inline Sub-header
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Aegis",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.8).sp,
                        color = AegisColors.TextPrimary
                    )

                    ShizukuCapsulePill(
                        status = state.shizukuStatus,
                        isDownloading = state.isDownloadingShizuku,
                        onClick = viewModel::handleShizukuAction
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "$hardwareLabel • Core & Banking Protected",
                    fontSize = 12.sp,
                    color = AegisColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { viewModel.openOemSelector() }
                )
            }
        }

        // Hero Shield Gauge Card (ElevatedGlass, 24dp radius, SpecularStroke, 24dp padding)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(AegisColors.ElevatedGlass)
                    .border(0.75.dp, AegisColors.SpecularStroke, RoundedCornerShape(24.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedScoreRing(score = report.shieldScore)

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "${report.activeModuleCount} of 5 Shields Active",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = AegisColors.TextSecondary,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Understated Hero control pill (0xFF262629 fill, 0.75dp 0x26FFFFFF border, #F5F5F7 SemiBold 15sp)
                val pillBg = androidx.compose.ui.graphics.Color(0xFF262629)
                val pillBorder = androidx.compose.ui.graphics.Color(0x26FFFFFF)
                val pillTextColor = AegisColors.TextPrimary
                val pillLabel = when {
                    state.isDownloadingShizuku -> "Downloading Shizuku..."
                    state.isBusy -> "Verifying Changes..."
                    state.shizukuStatus == ShizukuStatus.NOT_INSTALLED -> "Install Official Shizuku"
                    state.shizukuStatus == ShizukuStatus.NOT_RUNNING -> "Authorize Shizuku"
                    state.shizukuStatus == ShizukuStatus.PERMISSION_REQUIRED -> "Authorize Shizuku"
                    allActive -> "Restore Baseline"
                    else -> "Activate All Shields"
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(pillBg)
                        .border(0.75.dp, pillBorder, RoundedCornerShape(14.dp))
                        .clickable(enabled = !state.isBusy && !state.isDownloadingShizuku) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (!shizukuReady) {
                                viewModel.handleShizukuAction()
                            } else if (allActive) {
                                viewModel.restoreBaselineState()
                            } else {
                                viewModel.activateFullPrivacyMode()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pillLabel,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = pillTextColor
                    )
                }

                AnimatedVisibility(
                    visible = (state.isBusy || state.isDownloadingShizuku) && state.batchProgress > 0f
                ) {
                    LinearProgressIndicator(
                        progress = { state.batchProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = AegisColors.AppleBlue,
                        trackColor = AegisColors.GroupSurface
                    )
                }

                AnimatedVisibility(
                    visible = state.statusTicker.isNotBlank(),
                    enter = fadeIn(spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)) +
                        expandVertically(spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)),
                    exit = fadeOut(tween(150)) + shrinkVertically(tween(150))
                ) {
                    Text(
                        text = state.statusTicker,
                        fontSize = 12.sp,
                        color = AegisColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }
        }

        // Section Header
        item {
            Text(
                text = "PROTECTION MODULES",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                color = AegisColors.TextSecondary,
                modifier = Modifier.padding(start = 16.dp, top = 6.dp)
            )
        }

        // Unified iOS Inset Grouped Container for ALL 5 Protection Modules
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(AegisColors.GroupSurface)
                    .border(0.75.dp, AegisColors.SpecularStroke, RoundedCornerShape(20.dp))
            ) {
                // 1. Listening & Screen Shield
                ProtectionModuleRow(
                    icon = AegisIcons.MicOff,
                    iconTint = AegisColors.AppleBlue,
                    title = "Listening & Screen Shield",
                    statusSubtitle = when {
                        report.listeningShieldActive -> "Hotword & assist capture blocked"
                        report.assistScreenOff -> "Assist off • Authorize Shizuku for hotword"
                        else -> "Hotword & assist capture exposed"
                    },
                    statusColor = if (report.listeningShieldActive) AegisColors.TextSecondary else AegisColors.AppleAmber,
                    checked = report.listeningShieldActive,
                    toggleEnabled = shizukuReady && !state.isBusy,
                    onCheckedChange = viewModel::toggleListeningShield
                )

                InsetHairlineDivider()

                // 2. Telemetry Blocker (inline expandable accordion)
                ProtectionModuleRow(
                    icon = AegisIcons.RadarBlock,
                    iconTint = AegisColors.AppleGreen,
                    title = "${state.selectedOem.displayName} & Google Telemetry",
                    statusSubtitle = if (report.installedTelemetryCount == 0) {
                        "No telemetry targets installed"
                    } else {
                        "${report.suspendedTelemetryCount} of ${report.installedTelemetryCount} telemetry packages suspended"
                    },
                    statusColor = if (report.telemetryBlocked) AegisColors.TextSecondary else AegisColors.AppleAmber,
                    checked = report.telemetryBlocked,
                    toggleEnabled = shizukuReady && !state.isBusy && report.installedTelemetryCount > 0,
                    onCheckedChange = viewModel::toggleTelemetryBlocker,
                    onRowClick = viewModel::toggleTelemetryDrawer,
                    expanded = state.telemetryExpanded,
                    expandedContent = {
                        if (report.telemetryDetails.isEmpty()) {
                            Text(
                                text = "No matching telemetry packages detected.",
                                fontSize = 12.sp,
                                color = AegisColors.TextSecondary
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                report.telemetryDetails.forEach { pkg ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = pkg.packageName,
                                            fontSize = 11.5.sp,
                                            color = AegisColors.TextPrimary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = if (pkg.isSuspendedOrDisabled) "Suspended" else "Active",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (pkg.isSuspendedOrDisabled) AegisColors.AppleGreen else AegisColors.AppleAmber
                                        )
                                    }
                                }
                            }
                        }
                    }
                )

                InsetHairlineDivider()

                // 3. AdGuard Encrypted DNS
                ProtectionModuleRow(
                    icon = AegisIcons.LockDns,
                    iconTint = AegisColors.AppleBlue,
                    title = "AdGuard Encrypted DNS",
                    statusSubtitle = if (report.adGuardDnsActive) {
                        "dns.adguard-dns.com"
                    } else {
                        "Current: ${report.currentDnsSpecifier}"
                    },
                    statusColor = if (report.adGuardDnsActive) AegisColors.AppleGreen else AegisColors.AppleAmber,
                    checked = report.adGuardDnsActive,
                    toggleEnabled = shizukuReady && !state.isBusy,
                    onCheckedChange = viewModel::toggleAdGuardDns
                )

                InsetHairlineDivider()

                // 4. Speed & Standby Optimizer
                ProtectionModuleRow(
                    icon = AegisIcons.BoltSpeed,
                    iconTint = AegisColors.AppleAmber,
                    title = "Speed & Standby Optimizer",
                    statusSubtitle = if (report.speedOptimized) {
                        "0.5x scales & rare standby active"
                    } else {
                        "Animation scales: ${report.animScaleLabel}"
                    },
                    statusColor = AegisColors.TextSecondary,
                    checked = report.speedOptimized,
                    toggleEnabled = shizukuReady && !state.isBusy,
                    onCheckedChange = viewModel::toggleSpeedOptimizer
                )

                InsetHairlineDivider()

                // 5. Mic & Location Audit (Navigation Row — calm TextSecondary subtitle + AppleBlue count)
                ProtectionModuleRow(
                    icon = AegisIcons.ScanSearch,
                    iconTint = AegisColors.AppleRed,
                    title = "Mic & Location Audit",
                    statusSubtitle = if (report.riskyPermissionCount == 0) {
                        "0 unessential sensor grants"
                    } else {
                        "Tap to inspect microphone & location"
                    },
                    statusColor = AegisColors.TextSecondary,
                    checked = false,
                    toggleEnabled = true,
                    onCheckedChange = null,
                    onRowClick = viewModel::openScannerSheet,
                    trailingCountLabel = "${report.riskyPermissionCount} apps"
                )
            }
        }
    }
}

@Composable
private fun ShizukuCapsulePill(
    status: ShizukuStatus,
    isDownloading: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val infiniteTransition = rememberInfiniteTransition(label = "PulseTransition")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseDotAlpha"
    )

    val (label, accent, isPulsing) = when {
        isDownloading -> Triple("Fetching", AegisColors.AppleBlue, true)
        status == ShizukuStatus.READY_UID_2000 -> Triple("UID 2000", AegisColors.AppleGreen, true)
        status == ShizukuStatus.NOT_INSTALLED -> Triple("Get Shizuku", AegisColors.AppleBlue, false)
        status == ShizukuStatus.PERMISSION_REQUIRED -> Triple("Authorize", AegisColors.AppleBlue, false)
        else -> Triple("Audit Mode", AegisColors.AppleAmber, false)
    }

    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(50))
            .background(accent.copy(alpha = 0.14f))
            .border(0.5.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(50))
            .clickable(enabled = !isDownloading) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .alpha(if (isPulsing) pulseAlpha else 1f)
                .clip(CircleShape)
                .background(accent)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = accent,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}

