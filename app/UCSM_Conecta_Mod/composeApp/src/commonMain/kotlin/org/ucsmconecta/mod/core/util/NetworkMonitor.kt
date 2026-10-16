package org.ucsmconecta.mod.core.util

import kotlinx.coroutines.flow.Flow

interface NetworkMonitor {
    val isConnected: Flow<Boolean>
}

expect fun getNetworkMonitor(): NetworkMonitor