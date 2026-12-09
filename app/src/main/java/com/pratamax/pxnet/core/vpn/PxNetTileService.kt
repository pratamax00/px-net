package com.pratamax.pxnet.core.vpn

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.pratamax.pxnet.MainActivity

/**
 * Android Quick Settings Tile for 1-tap PX-Net toggle from Control Center.
 */
class PxNetTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTileUi()
    }

    override fun onClick() {
        super.onClick()
        val st = VpnStateHolder.state.value
        if (st.isRunning) {
            PxNetVpnService.stop(applicationContext)
        } else {
            val prepareIntent = VpnService.prepare(applicationContext)
            if (prepareIntent == null) {
                PxNetVpnService.start(applicationContext)
            } else {
                // Need user consent via MainActivity
                val open = Intent(applicationContext, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val pi = android.app.PendingIntent.getActivity(
                        applicationContext,
                        0,
                        open,
                        android.app.PendingIntent.FLAG_IMMUTABLE
                    )
                    startActivityAndCollapse(pi)
                } else {
                    @Suppress("DEPRECATION")
                    startActivityAndCollapse(open)
                }
            }
        }
        syncTileUi()
    }

    private fun syncTileUi() {
        val tile = qsTile ?: return
        val st = VpnStateHolder.state.value
        tile.label = "PX-Net"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                st.isRunning && st.isPaused -> "Dijeda"
                st.isRunning -> st.activeDnsLabel
                else -> "Nonaktif"
            }
        }
        tile.state = when {
            st.isRunning && !st.isPaused -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        tile.updateTile()
    }

    companion object {
        fun requestSync(context: Context) {
            runCatching {
                requestListeningState(
                    context,
                    ComponentName(context, PxNetTileService::class.java)
                )
            }
        }
    }
}
