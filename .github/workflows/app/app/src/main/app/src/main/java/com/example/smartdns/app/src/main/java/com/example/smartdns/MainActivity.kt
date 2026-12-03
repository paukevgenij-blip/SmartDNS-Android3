package com.example.smartdns

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

data class AiServiceItem(
    val name: String,
    val url: String,
    val status: String = "не проверено",
    val color: Color = Color.Gray
)

class MainActivity : ComponentActivity() {

    private var pendingDns: String = "1.1.1.1"
    private var onVpnGranted: (() -> Unit)? = null

    private val vpnPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                onVpnGranted?.invoke()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val profiles = listOf(
            "Профиль 1" to "1.1.1.1",
            "Профиль 2" to "8.8.8.8",
            "Профиль 3" to "9.9.9.9"
        )

        setContent {
            val scope = rememberCoroutineScope()
            var isEnabled by remember { mutableStateOf(false) }
            var selectedProfileIndex by remember { mutableIntStateOf(0) }
            var services by remember {
                mutableStateOf(
                    listOf(
                        AiServiceItem("ChatGPT", "https://chatgpt.com"),
                        AiServiceItem("Claude", "https://claude.ai"),
                        AiServiceItem("Gemini", "https://gemini.google.com"),
                        AiServiceItem("Perplexity", "https://www.perplexity.ai"),
                        AiServiceItem("OpenRouter", "https://openrouter.ai")
                    )
                )
            }

            val currentDns = profiles[selectedProfileIndex].second

            fun toggleDns() {
                if (isEnabled) {
                    startService(Intent(this, LocalDnsVpnService::class.java).apply {
                        action = LocalDnsVpnService.ACTION_STOP
                    })
                    isEnabled = false
                } else {
                    pendingDns = currentDns
                    val prepareIntent = VpnService.prepare(this)
                    val launchService = {
                        startService(Intent(this, LocalDnsVpnService::class.java).apply {
                            action = LocalDnsVpnService.ACTION_START
                            putExtra(LocalDnsVpnService.EXTRA_DNS, pendingDns)
                        })
                        isEnabled = true
                    }
                    if (prepareIntent != null) {
                        onVpnGranted = launchService
                        vpnPermissionLauncher.launch(prepareIntent)
                    } else {
                        launchService()
                    }
                }
            }

            fun runChecks() {
                scope.launch {
                    val updated = services.map { item ->
                        val res = checkUrl(item.url)
                        item.copy(status = res.first, color = res.second)
                    }
                    services = updated
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0B0A12))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Доступ к сервисам",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(24.dp))

                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .clip(CircleShape)
                        .background(if (isEnabled) Color(0xFFF7D954) else Color(0xFF252336))
                        .clickable { toggleDns() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isEnabled) "ВКЛ" else "ВЫКЛ",
                        color = if (isEnabled) Color.Black else Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (isEnabled) "DNS включён ($currentDns)" else "DNS выключен",
                    color = if (isEnabled) Color(0xFFF7D954) else Color.LightGray,
                    fontSize = 15.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    profiles.forEachIndexed { index, pair ->
                        val active = index == selectedProfileIndex
                        Button(
                            onClick = { selectedProfileIndex = index },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (active) Color(0xFFF7D954) else Color(0xFF1B1929),
                                contentColor = if (active) Color.Black else Color.White
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(pair.first, fontSize = 13.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { runChecks() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2B2645)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Проверить сервисы", color = Color.White)
                }

                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF151320))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(services) { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(item.color)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(item.name, color = Color.White, fontSize = 15.sp)
                            }
                            Text(item.status, color = item.color, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

private suspend fun checkUrl(target: String): Pair<String, Color> = withContext(Dispatchers.IO) {
    try {
        val conn = (URL(target).openConnection() as HttpURLConnection).apply {
            connectTimeout = 4000
            readTimeout = 4000
            requestMethod = "HEAD"
        }
        val code = conn.responseCode
        conn.disconnect()
        when (code) {
            in 200..399 -> "открывается" to Color(0xFF4ADE80)
            403, 451 -> "блок страны" to Color(0xFFF87171)
            else -> "ответ $code" to Color(0xFFFACC15)
        }
    } catch (_: Exception) {
        "нет связи" to Color(0xFFF87171)
    }
}
