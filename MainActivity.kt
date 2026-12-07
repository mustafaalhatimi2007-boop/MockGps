package com.example.mockgps

import android.app.Activity
import android.content.Context
import android.location.Criteria
import android.location.Location
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private val provider = LocationManager.GPS_PROVIDER
    private lateinit var lm: LocationManager
    private lateinit var status: TextView
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var lat = 0.0
    private var lon = 0.0

    private val loop = object : Runnable {
        override fun run() {
            if (!running) return
            push()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager

        val numType = InputType.TYPE_CLASS_NUMBER or
                InputType.TYPE_NUMBER_FLAG_DECIMAL or
                InputType.TYPE_NUMBER_FLAG_SIGNED

        val latField = EditText(this).apply {
            hint = "Latitude (خط العرض)"; setText("95.0"); inputType = numType
        }
        val lonField = EditText(this).apply {
            hint = "Longitude (خط الطول)"; setText("10.0"); inputType = numType
        }
        status = TextView(this).apply { text = "متوقف"; textSize = 16f }

        val startBtn = Button(this).apply {
            text = "تشغيل"
            setOnClickListener {
                lat = latField.text.toString().toDoubleOrNull() ?: 0.0
                lon = lonField.text.toString().toDoubleOrNull() ?: 0.0
                start()
            }
        }
        val stopBtn = Button(this).apply {
            text = "إيقاف"
            setOnClickListener { stop() }
        }

        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
            addView(latField); addView(lonField)
            addView(startBtn); addView(stopBtn); addView(status)
        })
    }

    private fun start() {
        try {
            try { lm.removeTestProvider(provider) } catch (_: Exception) {}
            lm.addTestProvider(
                provider, false, false, false, false, true, true, true,
                Criteria.POWER_LOW, Criteria.ACCURACY_FINE
            )
            lm.setTestProviderEnabled(provider, true)
            running = true
            handler.post(loop)
        } catch (e: SecurityException) {
            status.text = "اختر التطبيق في: خيارات المطور > Select mock location app"
        } catch (e: Exception) {
            status.text = "خطأ: ${e.message}"
        }
    }

    private fun push() {
        try {
            val loc = Location(provider).apply {
                latitude = lat
                longitude = lon
                altitude = 0.0
                accuracy = 1f
                time = System.currentTimeMillis()
                elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
            }
            lm.setTestProviderLocation(provider, loc)
            status.text = "يرسل: $lat , $lon"
        } catch (e: Exception) {
            status.text = "النظام رفض القيمة: ${e.message}"
            running = false
        }
    }

    private fun stop() {
        running = false
        handler.removeCallbacks(loop)
        try {
            lm.setTestProviderEnabled(provider, false)
            lm.removeTestProvider(provider)
        } catch (_: Exception) {}
        status.text = "متوقف"
    }

    override fun onDestroy() {
        stop()
        super.onDestroy()
    }
}
