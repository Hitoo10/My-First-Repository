package com.routerboost

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.graphics.Color
import android.graphics.Typeface
import android.location.LocationManager
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.max

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var output: TextView
    private lateinit var runButton: Button
    private val bg = Color.rgb(7, 13, 29)
    private val panel = Color.rgb(17, 28, 52)
    private val accent = Color.rgb(82, 167, 255)
    private val fineLocationRequest = 410

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), fineLocationRequest)
        } else {
            showWifiInfo()
        }
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 20)
            setBackgroundColor(bg)
        }
        val title = TextView(this).apply {
            text = "RouterBoost"
            textSize = 28f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }
        val subtitle = TextView(this).apply {
            text = "تشخيص اتصال Wi-Fi وقياس الأداء"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(0, 4, 0, 18)
        }
        runButton = Button(this).apply {
            text = "تحديث المعلومات وبدء الاختبار"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(28, 105, 185))
            setOnClickListener { runDiagnostics() }
        }
        val wifiSettingsButton = Button(this).apply {
            text = "فتح إعدادات Wi-Fi"
            setOnClickListener {
                startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS))
            }
        }
        output = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.rgb(225, 235, 250))
            setLineSpacing(7f, 1f)
            setPadding(16, 16, 16, 16)
            setBackgroundColor(panel)
            typeface = Typeface.MONOSPACE
        }
        val scroll = ScrollView(this).apply { addView(output) }
        root.addView(title)
        root.addView(subtitle)
        root.addView(runButton)
        root.addView(wifiSettingsButton)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = 18 })
        setContentView(root)
        showWifiInfo()
    }

    private fun hasLocationPermission() =
        checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun showWifiInfo() {
        val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val info = wifi.connectionInfo
        val ssid = if (hasLocationPermission() && locationEnabled()) info.ssid?.removeSurrounding("\"", "\"") ?: "غير متاح" else "محجوب بواسطة Android (تحقق من إذن الموقع وتشغيله)"
        val ip = intToIp(info.ipAddress)
        val gateway = runCatching { intToIp(wifi.dhcpInfo.gateway) }.getOrDefault("غير متاح")
        val freq = if (info.frequency > 0) "${info.frequency} MHz" else "غير متاح"
        val speed = if (info.linkSpeed > 0) "${info.linkSpeed} Mbps" else "غير متاح"
        output.text = """
            معلومات الشبكة
            ━━━━━━━━━━━━━━━━━━━━━
            الشبكة: $ssid
            التردد: $freq
            سرعة ارتباط Wi-Fi: $speed
            قوة الإشارة RSSI: ${info.rssi} dBm
            عنوان الهاتف: $ip
            البوابة: $gateway

            ملاحظة: سرعة الارتباط ليست سرعة الإنترنت.
            اضغط زر الاختبار لقياس الوصول والتنزيل.
        """.trimIndent()
    }

    private fun locationEnabled(): Boolean {
        val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return runCatching {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
    }

    private fun intToIp(value: Int): String =
        String.format(Locale.US, "%d.%d.%d.%d", value and 255, value shr 8 and 255, value shr 16 and 255, value shr 24 and 255)

    private fun runDiagnostics() {
        runButton.isEnabled = false
        runButton.text = "جارٍ الاختبار..."
        output.text = "جارٍ فحص البوابة والإنترنت وقياس التنزيل. قد يستغرق ذلك بعض الوقت..."
        executor.execute {
            val report = StringBuilder()
            val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val gateway = runCatching { intToIp(wifi.dhcpInfo.gateway) }.getOrDefault("")
            val gatewayMs = timedConnect(gateway, 80)
            val internetMs = timedHttps()
            val download = downloadMbps()
            val info = wifi.connectionInfo
            report.appendLine("نتيجة التشخيص")
            report.appendLine("━━━━━━━━━━━━━━━━━━━━━")
            report.appendLine("البوابة: ${if (gateway.isBlank()) "غير معروفة" else gateway}")
            report.appendLine("اتصال البوابة: ${gatewayMs?.let { "$it ms" } ?: "فشل/لم تستجب"}")
            report.appendLine("HTTPS إلى الإنترنت: ${internetMs?.let { "$it ms" } ?: "فشل"}")
            report.appendLine("سرعة التنزيل المقاسة: ${download?.let { String.format(Locale.US, "%.2f Mbps", it) } ?: "تعذر القياس"}")
            report.appendLine("RSSI: ${info.rssi} dBm | ارتباط Wi-Fi: ${info.linkSpeed} Mbps")
            report.appendLine()
            report.appendLine("التحليل")
            when {
                gatewayMs == null && internetMs == null -> report.appendLine("تعذر الوصول إلى البوابة والإنترنت. افحص اتصال Wi-Fi أو بوابة تسجيل الدخول.")
                gatewayMs != null && internetMs == null -> report.appendLine("البوابة تستجيب لكن اختبار الإنترنت فشل. قد توجد بوابة دخول أو مشكلة DNS/خروج للإنترنت.")
                download != null && download < 5.0 -> report.appendLine("التنزيل منخفض في هذا الاختبار. السبب قد يكون ازدحاماً أو تحديد سرعة أو اختناقاً خارج الهاتف؛ لا يمكن الجزم من اختبار واحد.")
                download != null -> report.appendLine("الاتصال يعمل. قارن النتائج في أوقات مختلفة لتحديد أثر الازدحام.")
                else -> report.appendLine("الاتصال متاح، لكن قياس التنزيل لم يكتمل.")
            }
            report.appendLine()
            report.appendLine("RouterBoost لا يستطيع إزالة حد سرعة يفرضه راوتر الفندق أو تجاوز سياسات الشبكة.")
            runOnUiThread {
                output.text = report.toString()
                runButton.isEnabled = true
                runButton.text = "إعادة الاختبار"
            }
        }
    }

    private fun timedConnect(host: String, timeout: Int): Long? {
        if (host.isBlank()) return null
        val start = System.currentTimeMillis()
        return try {
            val socket = java.net.Socket()
            socket.connect(java.net.InetSocketAddress(host, 80), timeout)
            socket.close()
            System.currentTimeMillis() - start
        } catch (_: Exception) { null }
    }

    private fun timedHttps(): Long? {
        val start = System.currentTimeMillis()
        return try {
            val c = (URL("https://www.google.com/generate_204").openConnection() as HttpURLConnection)
            c.connectTimeout = 5000
            c.readTimeout = 5000
            c.requestMethod = "GET"
            c.connect()
            val code = c.responseCode
            c.disconnect()
            if (code in 200..399) System.currentTimeMillis() - start else null
        } catch (_: Exception) { null }
    }

    private fun downloadMbps(): Double? {
        var c: HttpURLConnection? = null
        return try {
            val bytesTarget = 5_000_000
            c = (URL("https://speed.cloudflare.com/__down?bytes=$bytesTarget").openConnection() as HttpURLConnection)
            c.connectTimeout = 8000
            c.readTimeout = 15000
            c.setRequestProperty("Cache-Control", "no-cache")
            val start = System.nanoTime()
            var total = 0L
            c.inputStream.use { input ->
                val buffer = ByteArray(32 * 1024)
                while (total < bytesTarget) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    total += n
                }
            }
            val seconds = (System.nanoTime() - start) / 1_000_000_000.0
            if (total < 100_000 || seconds <= 0.0) null else (total * 8.0 / seconds / 1_000_000.0)
        } catch (_: Exception) { null }
        finally { c?.disconnect() }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == fineLocationRequest) showWifiInfo()
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdownNow()
    }
}
