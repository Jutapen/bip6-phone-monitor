package id.bip6.phonemonitor

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private lateinit var statusText: TextView
    private lateinit var previewText: TextView
    private lateinit var toggleBtn: Button
    private lateinit var quotaInput: EditText

    private val handler = Handler(Looper.getMainLooper())
    private val refreshRunnable = object : Runnable {
        override fun run() {
            updateUi()
            handler.postDelayed(this, 2000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0B0F17"))
        }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(42, 56, 42, 56)
        }
        root.addView(container)

        val title = TextView(this).apply {
            text = "HP Monitor (Amazfit Bip 6)"
            textSize = 22f
            setTextColor(Color.WHITE)
        }
        container.addView(title)

        statusText = TextView(this).apply {
            textSize = 14f
            setPadding(0, 12, 0, 24)
        }
        container.addView(statusText)

        toggleBtn = createButton("Aktifkan Service") {
            if (MonitorService.isRunning) {
                MonitorService.stop(this)
            } else {
                MonitorService.start(this)
            }
            handler.postDelayed({ updateUi() }, 300)
        }
        container.addView(toggleBtn)

        previewText = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.parseColor("#D7E3F4"))
            setBackgroundColor(Color.parseColor("#131B2B"))
            setPadding(32, 28, 32, 28)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = 24
            lp.bottomMargin = 24
            layoutParams = lp
        }
        container.addView(previewText)

        // Input batas kuota bulanan (opsional)
        val quotaLabel = TextView(this).apply {
            text = "Batas Kuota Bulanan (GB, opsional, 0 = nonaktif):"
            textSize = 13f
            setTextColor(Color.parseColor("#8FA3BF"))
            setPadding(0, 8, 0, 8)
        }
        container.addView(quotaLabel)

        val quotaRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        quotaInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            hint = "Contoh: 30"
            setText(PhoneStatusCollector.getQuotaLimitGb(this@MainActivity).let {
                if (it > 0f) it.toString() else ""
            })
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val saveQuotaBtn = createButton("Simpan") {
            val gb = quotaInput.text.toString().toFloatOrNull() ?: 0f
            PhoneStatusCollector.setQuotaLimitGb(this, gb)
            updateUi()
        }
        quotaRow.addView(quotaInput)
        quotaRow.addView(saveQuotaBtn)
        container.addView(quotaRow)

        container.addView(createSpacer(20))

        container.addView(createButton("1. Izin Lokasi & Telepon (WiFi/Sinyal)") {
            requestRuntimePermissions()
        })
        container.addView(createSpacer(12))
        container.addView(createButton("2. Izin Usage Access (Cek Pemakaian Kuota)") {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        })
        container.addView(createSpacer(12))
        container.addView(createButton("3. Matikan Hemat Baterai (Agar Stabil)") {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        })

        setContentView(root)

        requestRuntimePermissions()
        if (!MonitorService.isRunning) {
            MonitorService.start(this)
        }
    }

    override fun onResume() {
        super.onResume()
        handler.post(refreshRunnable)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(refreshRunnable)
    }

    private fun requestRuntimePermissions() {
        val perms = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.READ_PHONE_STATE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = perms.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 101)
        }
    }

    private fun updateUi() {
        val running = MonitorService.isRunning
        statusText.text = if (running) {
            "Status Server: AKTIF (127.0.0.1:8766)"
        } else {
            "Status Server: MATI"
        }
        statusText.setTextColor(
            Color.parseColor(if (running) "#30D158" else "#FF453A")
        )
        toggleBtn.text = if (running) "Matikan Service" else "Aktifkan Service"

        val data = PhoneStatusCollector.collectJson(this)
        val bat = data.optInt("batteryPct", -1)
        val chg = if (data.optBoolean("charging")) " (Charging)" else ""
        val wifi = data.optString("wifiSsid", "")
        val net = data.optString("netMode", "-")
        val op = data.optString("operator", "-")
        val cell = data.optString("cellType", "-")
        val mobToday = data.optDouble("mobileTodayMb", -1.0)
        val mobMonth = data.optDouble("mobileMonthMb", -1.0)
        val usageText = if (mobToday >= 0) {
            "${mobToday} MB hari ini / ${String.format("%.2f", mobMonth / 1024.0)} GB bulan ini"
        } else {
            "Belum ada izin Usage Access"
        }

        previewText.text = buildString {
            append("Baterai HP: $bat%$chg\n")
            append("Koneksi: $net\n")
            append("WiFi: ${if (wifi.isNotBlank()) wifi else "-"}\n")
            append("Seluler: $op ($cell)\n")
            append("Data Seluler: $usageText\n")
            append("Dering: ${data.optString("ringerMode")} | Sisa Memori: ${data.optDouble("storageFreeGb")} GB")
        }
    }

    private fun createButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1A73E8"))
            setPadding(24, 20, 24, 20)
            setOnClickListener { onClick() }
        }
    }

    private fun createSpacer(heightPx: Int): TextView {
        return TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                heightPx
            )
        }
    }
}
