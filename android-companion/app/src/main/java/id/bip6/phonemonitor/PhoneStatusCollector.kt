package id.bip6.phonemonitor

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.util.Calendar

object PhoneStatusCollector {
    private const val PREFS_NAME = "bip6_phone_monitor"
    private const val KEY_QUOTA_GB = "quota_gb"

    fun getQuotaLimitGb(context: Context): Float {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getFloat(KEY_QUOTA_GB, 0f)
    }

    fun setQuotaLimitGb(context: Context, gb: Float) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_QUOTA_GB, gb.coerceAtLeast(0f))
            .apply()
    }

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun collectJson(context: Context): JSONObject {
        val root = JSONObject()

        // 1. Baterai HP
        val batIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val status = batIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val plugged = batIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val plugText = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> ""
        }
        val tempTenths = batIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = (tempTenths / 10.0)

        root.put("batteryPct", pct)
        root.put("charging", charging)
        root.put("plugType", plugText)
        root.put("batteryTempC", tempC)

        // 2. Koneksi & WiFi
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNet = cm.activeNetwork
        val caps = if (activeNet != null) cm.getNetworkCapabilities(activeNet) else null

        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isCell = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val netMode = when {
            isWifi -> "WiFi"
            isCell -> "Seluler"
            else -> "Offline"
        }
        root.put("netMode", netMode)

        val wifiMgr = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val wifiEnabled = wifiMgr.isWifiEnabled
        root.put("wifiEnabled", wifiEnabled)

        var wifiSsid = ""
        var wifiRssi = -127
        var wifiBars = 0
        var wifiSpeedMbps = 0
        if (isWifi) {
            @Suppress("DEPRECATION")
            val info = wifiMgr.connectionInfo
            if (info != null) {
                val rawSsid = info.ssid ?: ""
                wifiSsid = rawSsid.removePrefix("\"").removeSuffix("\"")
                if (wifiSsid == "<unknown ssid>") {
                    wifiSsid = "WiFi Terhubung (butuh izin Lokasi)"
                }
                wifiRssi = info.rssi
                @Suppress("DEPRECATION")
                wifiBars = WifiManager.calculateSignalLevel(wifiRssi, 5)
                wifiSpeedMbps = info.linkSpeed
            }
        }
        root.put("wifiSsid", wifiSsid)
        root.put("wifiRssi", wifiRssi)
        root.put("wifiBars", wifiBars)
        root.put("wifiSpeedMbps", wifiSpeedMbps)

        // 3. Operator & Sinyal Seluler
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        val operator = tm.networkOperatorName?.takeIf { it.isNotBlank() } ?: "-"
        val cellGen = readCellularGen(context, tm)
        val cellBars = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            tm.signalStrength?.level ?: -1
        } else {
            -1
        }
        root.put("operator", operator)
        root.put("cellType", cellGen)
        root.put("cellBars", cellBars)

        // 4. Pemakaian Data (Hari Ini & Bulan Ini)
        val usageGranted = hasUsageAccess(context)
        root.put("usageGranted", usageGranted)
        if (usageGranted) {
            val stats = readDataUsageMb(context)
            root.put("mobileTodayMb", stats.mobileTodayMb)
            root.put("mobileMonthMb", stats.mobileMonthMb)
            root.put("wifiTodayMb", stats.wifiTodayMb)
        } else {
            root.put("mobileTodayMb", -1.0)
            root.put("mobileMonthMb", -1.0)
            root.put("wifiTodayMb", -1.0)
        }
        root.put("quotaLimitGb", getQuotaLimitGb(context).toDouble())

        // 5. Info Tambahan (Mode Dering & Storage Tersisa)
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val ringerText = when (audio.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> "Senyap"
            AudioManager.RINGER_MODE_VIBRATE -> "Getar"
            else -> "Normal"
        }
        root.put("ringerMode", ringerText)

        val statFs = StatFs(Environment.getDataDirectory().path)
        val freeBytes = statFs.availableBytes
        val freeGb = (freeBytes.toDouble() / (1024.0 * 1024.0 * 1024.0))
        root.put("storageFreeGb", Math.round(freeGb * 10.0) / 10.0)
        root.put("timestamp", System.currentTimeMillis())

        return root
    }

    private fun readCellularGen(context: Context, tm: TelephonyManager): String {
        val hasPhonePerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPhonePerm) return "-"

        return try {
            @Suppress("DEPRECATION")
            when (tm.dataNetworkType) {
                TelephonyManager.NETWORK_TYPE_NR -> "5G"
                TelephonyManager.NETWORK_TYPE_LTE -> "4G"
                TelephonyManager.NETWORK_TYPE_HSPAP,
                TelephonyManager.NETWORK_TYPE_HSPA,
                TelephonyManager.NETWORK_TYPE_HSDPA,
                TelephonyManager.NETWORK_TYPE_HSUPA,
                TelephonyManager.NETWORK_TYPE_UMTS -> "3G"
                TelephonyManager.NETWORK_TYPE_EDGE,
                TelephonyManager.NETWORK_TYPE_GPRS -> "2G"
                else -> "-"
            }
        } catch (_: SecurityException) {
            "-"
        }
    }

    private data class UsageResult(
        val mobileTodayMb: Double,
        val mobileMonthMb: Double,
        val wifiTodayMb: Double
    )

    private fun readDataUsageMb(context: Context): UsageResult {
        return try {
            val nsm = context.getSystemService(Context.NETWORK_STATS_SERVICE) as NetworkStatsManager
            val now = System.currentTimeMillis()

            val calDay = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startOfDay = calDay.timeInMillis

            val calMonth = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startOfMonth = calMonth.timeInMillis

            @Suppress("DEPRECATION")
            val mobileToday = queryBytes(nsm, ConnectivityManager.TYPE_MOBILE, startOfDay, now)
            @Suppress("DEPRECATION")
            val mobileMonth = queryBytes(nsm, ConnectivityManager.TYPE_MOBILE, startOfMonth, now)
            @Suppress("DEPRECATION")
            val wifiToday = queryBytes(nsm, ConnectivityManager.TYPE_WIFI, startOfDay, now)

            UsageResult(
                mobileTodayMb = Math.round((mobileToday / (1024.0 * 1024.0)) * 10.0) / 10.0,
                mobileMonthMb = Math.round((mobileMonth / (1024.0 * 1024.0)) * 10.0) / 10.0,
                wifiTodayMb = Math.round((wifiToday / (1024.0 * 1024.0)) * 10.0) / 10.0
            )
        } catch (_: Exception) {
            UsageResult(-1.0, -1.0, -1.0)
        }
    }

    private fun queryBytes(
        nsm: NetworkStatsManager,
        networkType: Int,
        startMs: Long,
        endMs: Long
    ): Long {
        var total = 0L
        val bucket = NetworkStats.Bucket()
        val stats = nsm.querySummary(networkType, null, startMs, endMs)
        stats.use {
            while (it.hasNextBucket()) {
                it.getNextBucket(bucket)
                total += bucket.rxBytes + bucket.txBytes
            }
        }
        return total
    }
}
