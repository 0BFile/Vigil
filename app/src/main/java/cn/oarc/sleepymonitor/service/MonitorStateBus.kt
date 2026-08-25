package cn.oarc.sleepymonitor.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object MonitorStateBus {
    private val _monitoring = MutableStateFlow(false)

    val monitoring: StateFlow<Boolean> = _monitoring.asStateFlow()

    fun start() {
        _monitoring.value = true
    }

    fun stop() {
        _monitoring.value = false
    }
}
