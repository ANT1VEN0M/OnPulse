package com.bunker.onpulse.vpn

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object VpnStatus {
    private val mutableMessage = MutableStateFlow("VPN-движок готов к запуску")
    val message = mutableMessage.asStateFlow()

    private val mutableConnected = MutableStateFlow(false)
    val connected = mutableConnected.asStateFlow()

    // True while libXray is starting/stopping or after an unconfirmed stop.
    // Server checks must never launch a second native Xray instance in this state.
    private val mutableEngineBusy = MutableStateFlow(false)
    val engineBusy = mutableEngineBusy.asStateFlow()

    internal fun setEngineBusy(busy: Boolean) {
        mutableEngineBusy.value = busy
    }

    internal fun update(message: String, connected: Boolean) {
        mutableMessage.value = message
        mutableConnected.value = connected
    }
}
