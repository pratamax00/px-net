package com.pratamax.pxnet.core.vpn

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import com.pratamax.pxnet.core.storage.PxNetStore

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val config = PxNetStore(context.applicationContext).load()
        if (config.autoStartOnBoot && VpnService.prepare(context.applicationContext) == null) {
            PxNetVpnService.start(context.applicationContext)
        }
    }
}
