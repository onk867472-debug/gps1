package com.geopro.spoofer

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SpooferScreen(
                        onStart = { lat, lng, drift, interval ->
                            val intent = Intent(this, MockLocationService::class.java).apply {
                                putExtra(MockLocationService.EXTRA_LAT, lat)
                                putExtra(MockLocationService.EXTRA_LNG, lng)
                                putExtra(MockLocationService.EXTRA_DRIFT, drift)
                                putExtra(MockLocationService.EXTRA_INTERVAL, interval)
                            }
                            startForegroundService(intent)
                        },
                        onStop = {
                            val intent = Intent(this, MockLocationService::class.java).apply {
                                action = MockLocationService.ACTION_STOP
                            }
                            startService(intent)
                        },
                        onOpenDevOptions = {
                            startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SpooferScreen(
    onStart: (Double, Double, Double, Long) -> Unit,
    onStop: () -> Unit,
    onOpenDevOptions: () -> Unit
) {
    var latText by remember { mutableStateOf("-8.7056") }
    var lngText by remember { mutableStateOf("116.2704") }
    var driftText by remember { mutableStateOf("3.0") }
    var intervalText by remember { mutableStateOf("1000") }
    var status by remember { mutableStateOf("Siap digunakan") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("GeoPro Spoofer Ultimate", style = MaterialTheme.typography.headlineSmall)
        Text("Status: $status", style = MaterialTheme.typography.bodyMedium)

        OutlinedTextField(
            value = latText,
            onValueChange = { latText = it },
            label = { Text("Latitude") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = lngText,
            onValueChange = { lngText = it },
            label = { Text("Longitude") },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = driftText,
                onValueChange = { driftText = it },
                label = { Text("Drift (m)") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = intervalText,
                onValueChange = { intervalText = it },
                label = { Text("Interval (ms)") },
                modifier = Modifier.weight(1f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val lat = latText.toDoubleOrNull() ?: -8.7056
                    val lng = lngText.toDoubleOrNull() ?: 116.2704
                    val drift = driftText.toDoubleOrNull() ?: 3.0
                    val interval = intervalText.toLongOrNull() ?: 1000L
                    onStart(lat, lng, drift, interval)
                    status = "Aktif di $lat, $lng"
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Mulai Spoof")
            }
            OutlinedButton(
                onClick = {
                    onStop()
                    status = "Dihentikan"
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Hentikan")
            }
        }

        TextButton(onClick = onOpenDevOptions) {
            Text("Buka Opsi Pengembang (Pilih Lokasi Tiruan)")
        }
    }
}