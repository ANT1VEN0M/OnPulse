package com.bunker.onpulse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Background = Color(0xFF090A0C)
private val SignalRed = Color(0xFFE0444E)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { OnPulseHome() }
    }
}

@Composable
private fun OnPulseHome() {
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
                    Column(Modifier.padding(horizontal = 42.dp, vertical = 38.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("●", color = SignalRed, fontSize = 38.sp)
                        Text("НЕ ПОДКЛЮЧЕНО", color = Color.LightGray, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(28.dp))
                Text("VPN-движок ещё не подключён", color = Color.Gray)
                Spacer(Modifier.height(24.dp))
                Button(onClick = { }, enabled = false) { Text("ПОДКЛЮЧИТЬСЯ") }
            }
        }
    }
}
