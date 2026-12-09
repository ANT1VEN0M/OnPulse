package com.bunker.onpulse

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Background = Color(0xFF090A0C)
private val SignalRed = Color(0xFFE0444E)

class MainActivity : ComponentActivity() {
    private var permissionGranted by mutableStateOf(false)
    private var message by mutableStateOf("VPN-движок ещё не подключён")

    private val vpnPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            permissionGranted = result.resultCode == Activity.RESULT_OK
            message = if (permissionGranted) {
                "Разрешение Android получено. Движок ещё не запущен."
            } else {
                "Разрешение VPN не выдано"
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        permissionGranted = VpnService.prepare(this) == null
        setContent {
            OnPulseHome(
                permissionGranted = permissionGranted,
                message = message,
                onVpnAction = ::requestVpnPermission
            )
        }
    }

    private fun requestVpnPermission() {
        val intent = VpnService.prepare(this)
        if (intent != null) {
            vpnPermissionLauncher.launch(intent)
        } else {
            permissionGranted = true
            message = "Разрешение Android получено. Движок ещё не запущен."
        }
    }
}

@androidx.compose.runtime.Composable
private fun OnPulseHome(
    permissionGranted: Boolean,
    message: String,
    onVpnAction: () -> Unit
) {
    MaterialTheme {
        Surface(Modifier.fillMaxSize(), color = Background) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("OnPulse", color = Color.White, fontSize = 32.sp)
                Text("BUNKER NETWORK", color = SignalRed, fontSize = 12.sp)
                Spacer(Modifier.height(56.dp))
                Surface(shape = CircleShape, color = Color(0xFF17191D)) {
                    Column(
                        Modifier.padding(horizontal = 42.dp, vertical = 38.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("●", color = SignalRed, fontSize = 38.sp)
                        Text("НЕ ПОДКЛЮЧЕНО", color = Color.LightGray, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(28.dp))
                Text(message, color = Color.Gray)
                Spacer(Modifier.height(24.dp))
                Button(onClick = onVpnAction) {
                    Text(if (permissionGranted) "VPN РАЗРЕШЁН" else "РАЗРЕШИТЬ VPN")
                }
                if (permissionGranted) {
                    Spacer(Modifier.height(8.dp))
                    Text("Подключение пока недоступно: движок не добавлен.", color = Color.Gray, fontSize = 11.sp)
                }
            }
        }
    }
}
