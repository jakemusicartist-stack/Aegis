package com.shivam.aegis

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shivam.aegis.safety.OemProfile
import com.shivam.aegis.safety.OemTelemetryCatalog
import com.shivam.aegis.safety.VerificationReport
import com.shivam.aegis.shizuku.PrivacyRepository
import com.shivam.aegis.shizuku.RiskyAppPermissionItem
import com.shivam.aegis.shizuku.ShizukuInstallOutcome
import com.shivam.aegis.shizuku.ShizukuInstaller
import com.shivam.aegis.shizuku.ShizukuStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class PrivacyUiState(
    val showOnboarding: Boolean = true,
    val detectedOem: OemProfile = OemProfile.PIXEL_AOSP,
    val selectedOem: OemProfile = OemProfile.PIXEL_AOSP,
    val shizukuStatus: ShizukuStatus = ShizukuStatus.NOT_RUNNING,
    val hasSnapshot: Boolean = false,
    val isBusy: Boolean = false,
    val isDownloadingShizuku: Boolean = false,
    val batchProgress: Float = 0f,
    val statusTicker: String = "",
    val report: VerificationReport = VerificationReport(
        listeningShieldActive = false,
        hotwordIgnored = false,
        assistScreenOff = false,
        listenerRemoved = false,
        telemetryBlocked = false,
        installedTelemetryCount = 0,
        suspendedTelemetryCount = 0,
        telemetryDetails = emptyList(),
        adGuardDnsActive = false,
        currentDnsSpecifier = "auto",
        speedOptimized = false,
        animScaleLabel = "1x / 1x / 1x",
        riskyPermissionCount = 0
    ),
    val riskyApps: List<RiskyAppPermissionItem> = emptyList(),
    val telemetryExpanded: Boolean = false,
    val scannerSheetVisible: Boolean = false
)

class PrivacyViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repo = PrivacyRepository(appContext)
    private var pendingDownloadedApk: File? = null
    private var waitingForInstallPermission: Boolean = false

    private val _uiState = MutableStateFlow(
        PrivacyUiState(
            showOnboarding = !repo.isOnboardingCompleted(),
            detectedOem = OemTelemetryCatalog.detectOemProfile(appContext),
            selectedOem = repo.getSelectedOemProfile(),
            shizukuStatus = repo.shell.getStatus(),
            hasSnapshot = repo.snapshots.hasSnapshot()
        )
    )
    val uiState: StateFlow<PrivacyUiState> = _uiState.asStateFlow()

    init {
        repo.shell.onBinderDiedMidSession = {
            _uiState.update {
                it.copy(
                    shizukuStatus = ShizukuStatus.NOT_RUNNING,
                    isBusy = false,
                    batchProgress = 0f,
                    statusTicker = "Shizuku service stopped • Switched to Audit Mode"
                )
            }
        }
        refresh()
    }

    fun selectOnboardingOem(profile: OemProfile) {
        repo.setSelectedOemProfile(profile)
        _uiState.update { it.copy(selectedOem = profile) }
        refresh()
    }

    fun completeOnboarding() {
        repo.setOnboardingCompleted(_uiState.value.selectedOem)
        _uiState.update { it.copy(showOnboarding = false) }
        if (repo.shell.getStatus() == ShizukuStatus.PERMISSION_REQUIRED) {
            repo.shell.requestPermission(2000)
        }
        refresh()
    }

    fun openOemSelector() {
        _uiState.update { it.copy(showOnboarding = true) }
    }

    fun onShizukuStateChanged() {
        val status = repo.shell.getStatus()
        if (waitingForInstallPermission &&
            status == ShizukuStatus.NOT_INSTALLED &&
            appContext.packageManager.canRequestPackageInstalls()
        ) {
            waitingForInstallPermission = false
            val apk = pendingDownloadedApk ?: ShizukuInstaller.getCachedApk(appContext)
            if (apk != null) {
                ShizukuInstaller.launchInstallOrRequestPermission(appContext, apk)
            }
        }
        if (status == ShizukuStatus.PERMISSION_REQUIRED && !_uiState.value.showOnboarding) {
            repo.shell.requestPermission(2000)
        }
        refresh()
    }

    fun handleShizukuAction() {
        when (repo.shell.getStatus()) {
            ShizukuStatus.NOT_INSTALLED -> downloadAndInstallOfficialShizuku()
            ShizukuStatus.NOT_RUNNING -> openShizukuApp()
            ShizukuStatus.PERMISSION_REQUIRED -> repo.shell.requestPermission(2000)
            ShizukuStatus.READY_UID_2000 -> refresh()
        }
    }

    fun downloadAndInstallOfficialShizuku() {
        if (_uiState.value.isDownloadingShizuku || _uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingShizuku = true,
                    batchProgress = 0.05f,
                    statusTicker = "Connecting to official GitHub (RikkaApps/Shizuku)..."
                )
            }

            when (val outcome = ShizukuInstaller.downloadLatestFromGithub(appContext) { p, msg ->
                _uiState.update { it.copy(batchProgress = p, statusTicker = msg) }
            }) {
                is ShizukuInstallOutcome.ReadyToInstall -> {
                    pendingDownloadedApk = outcome.apkFile
                    val launched = ShizukuInstaller.launchInstallOrRequestPermission(
                        appContext,
                        outcome.apkFile
                    )
                    if (!launched) {
                        waitingForInstallPermission = true
                        _uiState.update {
                            it.copy(
                                isDownloadingShizuku = false,
                                batchProgress = 0f,
                                statusTicker = "Allow 'Install unknown apps' for Aegis, then return to install Shizuku."
                            )
                        }
                    } else {
                        waitingForInstallPermission = false
                        _uiState.update {
                            it.copy(
                                isDownloadingShizuku = false,
                                batchProgress = 0f,
                                statusTicker = "Confirm Shizuku install, then open Shizuku to start Wireless Debugging."
                            )
                        }
                    }
                }
                is ShizukuInstallOutcome.Error -> {
                    _uiState.update {
                        it.copy(
                            isDownloadingShizuku = false,
                            batchProgress = 0f,
                            statusTicker = "Download error: ${outcome.message}"
                        )
                    }
                }
            }
        }
    }

    private fun openShizukuApp() {
        val intent = appContext.packageManager
            .getLaunchIntentForPackage(ShizukuInstaller.SHIZUKU_PACKAGE)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
            _uiState.update {
                it.copy(statusTicker = "Start Shizuku via Wireless Debugging, then return to Aegis.")
            }
        } else {
            downloadAndInstallOfficialShizuku()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            val status = repo.shell.getStatus()
            val profile = _uiState.value.selectedOem
            val (report, risky) = repo.inspectAll(profile)
            _uiState.update {
                it.copy(
                    shizukuStatus = status,
                    hasSnapshot = repo.snapshots.hasSnapshot(),
                    report = report,
                    riskyApps = risky
                )
            }
        }
    }

    fun toggleListeningShield(enable: Boolean) = runGuarded {
        repo.setListeningShield(enable, _uiState.value.selectedOem, ::postTicker)
    }

    fun toggleTelemetryBlocker(enable: Boolean) = runGuarded {
        repo.setTelemetryBlocker(enable, _uiState.value.selectedOem, ::postTicker)
    }

    fun toggleAdGuardDns(enable: Boolean) = runGuarded {
        repo.setAdGuardDns(enable, _uiState.value.selectedOem, ::postTicker)
    }

    fun toggleSpeedOptimizer(enable: Boolean) = runGuarded {
        repo.setSpeedOptimizer(enable, _uiState.value.selectedOem, ::postTicker)
    }

    fun activateFullPrivacyMode() = runGuarded {
        repo.activateFullPrivacyMode(
            profile = _uiState.value.selectedOem,
            onProgress = { p -> _uiState.update { it.copy(batchProgress = p) } },
            onTick = ::postTicker
        )
    }

    fun restoreBaselineState() = runGuarded {
        repo.restoreBaselineState(
            profile = _uiState.value.selectedOem,
            onProgress = { p -> _uiState.update { it.copy(batchProgress = p) } },
            onTick = ::postTicker
        )
    }

    fun toggleTelemetryDrawer() {
        _uiState.update { it.copy(telemetryExpanded = !it.telemetryExpanded) }
    }

    fun openScannerSheet() {
        _uiState.update { it.copy(scannerSheetVisible = true) }
        refresh()
    }

    fun closeScannerSheet() {
        _uiState.update { it.copy(scannerSheetVisible = false) }
    }

    fun revokeAppPermission(packageName: String, permission: String) = runGuarded {
        repo.revokePermission(packageName, permission, _uiState.value.selectedOem, ::postTicker)
    }

    private fun runGuarded(block: suspend () -> Unit) {
        if (_uiState.value.isBusy || _uiState.value.isDownloadingShizuku) return
        if (!repo.shell.isReady()) {
            handleShizukuAction()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, batchProgress = 0.08f) }
            try {
                block()
                val (report, risky) = repo.inspectAll(_uiState.value.selectedOem)
                _uiState.update {
                    it.copy(
                        shizukuStatus = repo.shell.getStatus(),
                        hasSnapshot = repo.snapshots.hasSnapshot(),
                        report = report,
                        riskyApps = risky,
                        batchProgress = 1f
                    )
                }
            } finally {
                _uiState.update { it.copy(isBusy = false, batchProgress = 0f) }
            }
        }
    }

    private fun postTicker(message: String) {
        _uiState.update { it.copy(statusTicker = message) }
    }
}
