package com.pratamax.pxnet

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.pratamax.pxnet.core.storage.PxNetStore
import com.pratamax.pxnet.core.updater.GitHubUpdater
import com.pratamax.pxnet.core.vpn.PxNetVpnService
import com.pratamax.pxnet.data.InstalledAppRepository
import com.pratamax.pxnet.ui.PxNetApp

class MainActivity : ComponentActivity() {

    private var pendingStartVpnAfterPermission = false

    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            PxNetVpnService.start(applicationContext)
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        if (pendingStartVpnAfterPermission) {
            pendingStartVpnAfterPermission = false
            launchVpnPreparation()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        enableHighestRefreshRate()

        val appCtx = applicationContext
        val store = PxNetStore(appCtx)
        val appRepository = InstalledAppRepository(appCtx)
        val updater = GitHubUpdater(appCtx)
        Thread { updater.cleanupCachedUpdates() }.start()

        setContent {
            PxNetApp(
                store = store,
                appRepository = appRepository,
                updater = updater,
                onRequestStartVpn = { requestStartVpn() },
                onRequestStopVpn = { PxNetVpnService.stop(appCtx) },
                onPauseVpn = { mins -> PxNetVpnService.pause(appCtx, mins) },
                onResumeVpn = { PxNetVpnService.resume(appCtx) },
                onReloadVpn = { PxNetVpnService.reload(appCtx) }
            )
        }
    }

    private fun requestStartVpn() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingStartVpnAfterPermission = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        launchVpnPreparation()
    }

    private fun launchVpnPreparation() {
        val prepareIntent: Intent? = VpnService.prepare(this)
        if (prepareIntent != null) {
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            PxNetVpnService.start(applicationContext)
        }
    }

    private fun enableHighestRefreshRate() {
        runCatching {
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            }
            val bestMode = display?.supportedModes?.maxByOrNull { it.refreshRate }
            if (bestMode != null) {
                val attrs = window.attributes
                attrs.preferredDisplayModeId = bestMode.modeId
                window.attributes = attrs
            }
        }
    }
}
