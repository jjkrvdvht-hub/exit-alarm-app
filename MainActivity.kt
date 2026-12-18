package com.example.exitalarm

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.exitalarm.alarm.AlarmEventBus
import com.example.exitalarm.alarm.AlarmPlayer
import com.example.exitalarm.bridge.ExitBridge
import com.example.exitalarm.geofence.GeofenceHelper
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var webView: WebView
    private var lastStatus = "جاهز — اضغط الصلاحيات ثم تثبيت البيت (100م)"

    private val foregroundAndNotifLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val fineOk = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (fineOk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            backgroundLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        } else {
            lastStatus = "تم تحديث الصلاحيات (قد يبقى النطاق محدوداً)"
            pushStateToJs()
        }
    }

    private val backgroundLocationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        lastStatus = if (granted) {
            "الصلاحيات كاملة — جاهز لتثبيت البيت (100م)"
        } else {
            "الموقع بالخلفية مرفوض — يعمل كقائمة + اختبار يدوي"
        }
        pushStateToJs()
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    pushStateToJs()
                }
            }
            addJavascriptInterface(
                ExitBridge(
                    onRequestPermissions = { runOnUiThread { requestAllPermissions() } },
                    onArmHome = { runOnUiThread { armHomeAtCurrentLocation() } },
                    onTestAlarm = {
                        runOnUiThread {
                            lastStatus = "المنبه يدك (اختبار)"
                            AlarmPlayer.start(this@MainActivity)
                        }
                    },
                    onStopAlarm = {
                        runOnUiThread {
                            lastStatus = "تم إيقاف المنبه"
                            AlarmPlayer.stop(this@MainActivity)
                        }
                    }
                ),
                "AndroidBridge"
            )
            loadUrl("file:///android_asset/index.html")
        }

        setContentView(webView)

        lifecycleScope.launch {
            AlarmEventBus.ringing.collect { ringing ->
                if (ringing) lastStatus = "المنبه يدك الآن!"
                pushStateToJs(ringing)
            }
        }
    }

    private fun pushStateToJs(ringing: Boolean = AlarmEventBus.ringing.value) {
        if (!::webView.isInitialized) return
        val safeStatus = lastStatus.replace("\\", "\\\\").replace("'", "\\'")
        val js = "window.onNativeState && window.onNativeState('$safeStatus', $ringing);"
        webView.post { webView.evaluateJavascript(js, null) }
    }

    private fun requestAllPermissions() {
        val perms = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
        foregroundAndNotifLauncher.launch(perms)
    }

    @SuppressLint("MissingPermission")
    private fun armHomeAtCurrentLocation() {
        val fineGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted) {
            lastStatus = "امنح صلاحية الموقع أولاً"
            pushStateToJs()
            return
        }

        val fused = LocationServices.getFusedLocationProviderClient(this)
        fused.lastLocation.addOnSuccessListener { loc ->
            if (loc == null) {
                lastStatus = "تعذر تحديد الموقع — جرّب مرة ثانية"
                pushStateToJs()
                return@addOnSuccessListener
            }
            GeofenceHelper.registerHomeZone(
                context = this,
                lat = loc.latitude,
                lng = loc.longitude,
                radiusMeters = 100f
            ) { ok, msg ->
                lastStatus = msg
                pushStateToJs()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) AlarmPlayer.stop(this)
    }
}
