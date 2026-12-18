package com.example.exitalarm.bridge

import android.webkit.JavascriptInterface

class ExitBridge(
    private val onRequestPermissions: () -> Unit,
    private val onArmHome: () -> Unit,
    private val onTestAlarm: () -> Unit,
    private val onStopAlarm: () -> Unit
) {
    @JavascriptInterface
    fun requestPermissions() = onRequestPermissions()

    @JavascriptInterface
    fun armHome() = onArmHome()

    @JavascriptInterface
    fun testAlarm() = onTestAlarm()

    @JavascriptInterface
    fun stopAlarm() = onStopAlarm()
}
