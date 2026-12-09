package com.bunker.onpulse.vpn

import android.net.VpnService
import android.os.ParcelFileDescriptor

/**
 * Android VPN entry point.
 *
 * The service deliberately does not establish a tunnel yet. A real engine must
 * be integrated before this service can safely create a TUN interface.
 */
class OnPulseVpnService : VpnService() {
    private var tunInterface: ParcelFileDescriptor? = null

    override fun onDestroy() {
        tunInterface?.close()
        tunInterface = null
        super.onDestroy()
    }
}
