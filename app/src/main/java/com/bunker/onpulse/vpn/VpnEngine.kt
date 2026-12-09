package com.bunker.onpulse.vpn

/**
 * Contract between the app UI and a future, independently licensed VPN engine.
 * Implementations must report real tunnel state; never mark connected on config load.
 */
interface VpnEngine {
    suspend fun connect(configuration: VpnConfiguration)
    suspend fun disconnect()
    fun state(): VpnEngineState
}

data class VpnConfiguration(
    val profileName: String,
    val serverAddress: String,
    val serverPort: Int,
    val protocol: String
)

enum class VpnEngineState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    DISCONNECTING,
    ERROR
}
