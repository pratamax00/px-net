package com.pratamax.pxnet.core.vpn

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

enum class ActiveNetworkType {
    WIFI,
    CELLULAR,
    OTHER,
    OFFLINE
}

enum class DnsQueryStatus {
    ALLOWED,
    BLOCKED,
    CACHED,
    ERROR
}

@Immutable
data class DnsLogEntry(
    val id: Long,
    val timestampMs: Long,
    val domain: String,
    val queryType: String,
    val status: DnsQueryStatus,
    val latencyMs: Long,
    val reason: String
)

@Immutable
data class VpnRuntimeState(
    val isRunning: Boolean = false,
    val startedAtMs: Long = 0L,
    val activeNetwork: ActiveNetworkType = ActiveNetworkType.WIFI,
    val activeDnsLabel: String = "Cloudflare",
    val blockedAppsCount: Int = 0,
    val totalQueries: Long = 0L,
    val blockedQueries: Long = 0L,
    val cachedQueries: Long = 0L,
    val totalBlocklistDomains: Int = DomainFilterEngine.BUILTIN_AD_DOMAINS.size
) {
    val blockRatePercent: Int
        get() = if (totalQueries <= 0L) 0 else ((blockedQueries * 100L) / totalQueries).toInt().coerceIn(0, 100)
}

object VpnStateHolder {
    private const val MAX_LOG_ENTRIES = 400
    private val nextId = AtomicLong(1L)

    private val _state = MutableStateFlow(VpnRuntimeState())
    val state: StateFlow<VpnRuntimeState> = _state.asStateFlow()

    private val _logs = MutableStateFlow<List<DnsLogEntry>>(emptyList())
    val logs: StateFlow<List<DnsLogEntry>> = _logs.asStateFlow()

    fun updateState(transform: (VpnRuntimeState) -> VpnRuntimeState) {
        _state.value = transform(_state.value)
    }

    @Synchronized
    fun recordQuery(
        domain: String,
        queryType: String,
        status: DnsQueryStatus,
        latencyMs: Long,
        reason: String
    ) {
        val entry = DnsLogEntry(
            id = nextId.getAndIncrement(),
            timestampMs = System.currentTimeMillis(),
            domain = domain,
            queryType = queryType,
            status = status,
            latencyMs = latencyMs,
            reason = reason
        )
        val current = _logs.value
        val updated = ArrayList<DnsLogEntry>(minOf(current.size + 1, MAX_LOG_ENTRIES))
        updated.add(entry)
        val takeCount = minOf(current.size, MAX_LOG_ENTRIES - 1)
        for (i in 0 until takeCount) {
            updated.add(current[i])
        }
        _logs.value = updated

        val st = _state.value
        _state.value = st.copy(
            totalQueries = st.totalQueries + 1L,
            blockedQueries = if (status == DnsQueryStatus.BLOCKED) st.blockedQueries + 1L else st.blockedQueries,
            cachedQueries = if (status == DnsQueryStatus.CACHED) st.cachedQueries + 1L else st.cachedQueries
        )
    }

    @Synchronized
    fun clearLogs() {
        _logs.value = emptyList()
    }

    @Synchronized
    fun resetStats() {
        _state.value = _state.value.copy(
            totalQueries = 0L,
            blockedQueries = 0L,
            cachedQueries = 0L
        )
    }
}
