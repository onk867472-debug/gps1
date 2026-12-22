package com.geopro.spoofer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationManager
import android.location.provider.ProviderProperties
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import kotlin.random.Random

class MockLocationService : Service() {

    private lateinit var locationManager: LocationManager
    private val handler = Handler(Looper.getMainLooper())
    private var isRunning = false

    private var baseLat = -8.7056 // Default: Praya, Lombok Tengah
    private var baseLng = 116.2704
    private var altitude = 115.0
    private var driftMeters = 3.0
    private var intervalMs = 1000L

    private val mockRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            injectMockLocation()
            handler.postDelayed(this, intervalMs)
        }
    }

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopMocking()
            stopSelf()
            return START_NOT_STICKY
        }

        baseLat = intent?.getDoubleExtra(EXTRA_LAT, baseLat) ?: baseLat
        baseLng = intent?.getDoubleExtra(EXTRA_LNG, baseLng) ?: baseLng
        driftMeters = intent?.getDoubleExtra(EXTRA_DRIFT, driftMeters) ?: driftMeters
        intervalMs = intent?.getLongExtra(EXTRA_INTERVAL, intervalMs) ?: intervalMs

        startForeground(NOTIF_ID, buildNotification("Aktif di $baseLat, $baseLng"))
        startMocking()
        return START_STICKY
    }

    private fun startMocking() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                locationManager.addTestProvider(
                    LocationManager.GPS_PROVIDER,
                    false, false, false, false, true, true, true,
                    ProviderProperties.POWER_USAGE_LOW,
                    ProviderProperties.ACCURACY_FINE
                )
            } else {
                @Suppress("DEPRECATION")
                locationManager.addTestProvider(
                    LocationManager.GPS_PROVIDER,
                    false, false, false, false, true, true, true, 1, 1
                )
            }
            locationManager.setTestProviderEnabled(LocationManager.GPS_PROVIDER, true)
            isRunning = true
            handler.removeCallbacks(mockRunnable)
            handler.post(mockRunnable)
        } catch (_: SecurityException) {
            stopSelf()
        } catch (_: IllegalArgumentException) {
            isRunning = true
            handler.removeCallbacks(mockRunnable)
            handler.post(mockRunnable)
        }
    }

    private fun injectMockLocation() {
        // Konversi drift meter ke derajat koordinat
        val driftLat = (Random.nextDouble(-driftMeters, driftMeters)) / 111320.0
        val driftLng = (Random.nextDouble(-driftMeters, driftMeters)) / (111320.0 * Math.cos(Math.toRadians(baseLat)))

        val mockLocation = Location(LocationManager.GPS_PROVIDER).apply {
            latitude = baseLat + driftLat
            longitude = baseLng + driftLng
            altitude = this@MockLocationService.altitude + Random.nextDouble(-0.5, 0.5)
            time = System.currentTimeMillis()
            elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
            accuracy = 2.5f + Random.nextFloat() * 1.5f
            speed = 0.0f
            bearing = Random.nextFloat() * 360f
        }

        try {
            locationManager.setTestProviderLocation(LocationManager.GPS_PROVIDER, mockLocation)
        } catch (_: Exception) { }
    }

    private fun stopMocking() {
        isRunning = false
        handler.removeCallbacks(mockRunnable)
        try {
            locationManager.removeTestProvider(LocationManager.GPS_PROVIDER)
        } catch (_: Exception) { }
    }

    override fun onDestroy() {
        stopMocking()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "GeoPro Mock Location",
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(text: String): Notification {
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("GeoPro Spoofer Ultimate")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "geopro_mock_channel"
        const val NOTIF_ID = 1001
        const val ACTION_STOP = "com.geopro.spoofer.STOP"
        const val EXTRA_LAT = "extra_lat"
        const val EXTRA_LNG = "extra_lng"
        const val EXTRA_DRIFT = "extra_drift"
        const val EXTRA_INTERVAL = "extra_interval"
    }
}