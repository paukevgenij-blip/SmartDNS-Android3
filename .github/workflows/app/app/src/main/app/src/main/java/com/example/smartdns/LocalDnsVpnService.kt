package com.example.smartdns

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor

class LocalDnsVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopVpn()
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                val dnsServer = intent?.getStringExtra(EXTRA_DNS) ?: "1.1.1.1"
                startVpn(dnsServer)
            }
        }
        return START_STICKY
    }

    private fun startVpn(dnsServer: String) {
        if (vpnInterface != null) return

        val builder = Builder()
            .setSession("SmartDNS")
            .addAddress("10.10.0.2", 32)
            .addDnsServer(dnsServer)
            .addRoute(dnsServer, 32)

        vpnInterface = builder.establish()
    }

    private fun stopVpn() {
        try {
            vpnInterface?.close()
        } catch (_: Exception) {
        } finally {
            vpnInterface = null
        }
    }

    override fun onDestroy() {
        stopVpn()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.smartdns.START"
        const val ACTION_STOP = "com.example.smartdns.STOP"
        const val EXTRA_DNS = "extra_dns"
    }
}
