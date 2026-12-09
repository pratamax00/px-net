package com.pratamax.pxnet.core.vpn

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.pratamax.pxnet.core.storage.PxNetStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Native Android JobScheduler service for periodic Wi-Fi blocklist auto-sync (0 KB extra deps).
 */
class BlocklistSyncJobService : JobService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters?): Boolean {
        scope.launch {
            runCatching {
                val store = PxNetStore(applicationContext)
                val config = store.load()
                val engine = DomainFilterEngine()
                val merged = HashSet<String>()
                val updated = config.remoteBlocklists.map { src ->
                    if (!src.enabled) {
                        src
                    } else {
                        val fetched = engine.fetchBlocklistFromUrl(src.url).getOrNull()
                        if (fetched != null) {
                            merged.addAll(fetched)
                            src.copy(
                                domainCount = fetched.size,
                                lastUpdatedEpoch = System.currentTimeMillis()
                            )
                        } else {
                            src
                        }
                    }
                }
                if (merged.isNotEmpty()) {
                    store.saveBlocklistDomains(merged)
                    store.save(config.copy(remoteBlocklists = updated))
                    PxNetVpnService.reload(applicationContext)
                }
            }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        scope.cancel()
        return true
    }

    companion object {
        private const val JOB_ID = 7042
        private const val INTERVAL_3_DAYS_MS = 3L * 24L * 60L * 60L * 1000L

        fun scheduleOrCancel(context: Context, enabled: Boolean) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            if (!enabled) {
                scheduler.cancel(JOB_ID)
                return
            }
            val info = JobInfo.Builder(
                JOB_ID,
                ComponentName(context, BlocklistSyncJobService::class.java)
            )
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED)
                .setPeriodic(INTERVAL_3_DAYS_MS)
                .setPersisted(true)
                .build()
            runCatching { scheduler.schedule(info) }
        }
    }
}
