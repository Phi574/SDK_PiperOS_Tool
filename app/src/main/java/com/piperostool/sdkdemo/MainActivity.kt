package com.piperostool.sdkdemo

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.piperos.services.sdk.PiperServicesSdk

/** Explicitly opened from PiperOS Tool settings; deliberately has no app-drawer launcher entry. */
class MainActivity : Activity() {
    private lateinit var serviceStatus: TextView
    private lateinit var connectionDetails: TextView
    private lateinit var logOutput: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val logRefresh = object : Runnable {
        override fun run() {
            if (::logOutput.isInitialized) logOutput.text = RuntimeLog.read(this@MainActivity)
            handler.postDelayed(this, 1200L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 18, 32)
        window.navigationBarColor = Color.rgb(12, 18, 32)
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(24))
            setBackgroundColor(Color.rgb(12, 18, 32))
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, ViewGroup.LayoutParams(-1, -1))

        content.addView(ImageView(this).apply {
            setImageResource(R.mipmap.ic_launcher)
            contentDescription = getString(R.string.app_name)
        }, LinearLayout.LayoutParams(dp(76), dp(76)).apply { gravity = Gravity.CENTER_HORIZONTAL })
        content.addView(label(getString(R.string.app_name), 25f, true, Color.WHITE), margin(top = 10, bottom = 4))
        content.addView(label(getString(R.string.app_version), 14f, false, 0xFFB9C8DC.toInt()))
        section(content, "TRẠNG THÁI LÕI")
        serviceStatus = label(getString(R.string.services_not_checked), 16f, true, Color.WHITE)
        connectionDetails = label("SDK API 1 · Binder có xác thực chữ ký · đang chờ kiểm tra", 13f, false, 0xFFB9C8DC.toInt())
        content.addView(card(serviceStatus, connectionDetails))
        content.addView(Button(this).apply {
            text = getString(R.string.check_services)
            setOnClickListener { checkServices() }
        }, margin(top = 12))
        section(content, "QUYỀN")
        content.addView(card(label("Không yêu cầu quyền runtime để cung cấp SDK. Các Binder chỉ phản hồi PiperOS Tool và Services có chữ ký tin cậy.", 14f, false, 0xFFDBEAFE.toInt())))
        section(content, "LOG THỰC TẾ")
        logOutput = label(RuntimeLog.read(this), 12f, false, 0xFFCBDAEE.toInt()).apply { setTextIsSelectable(true) }
        val logScroll = ScrollView(this).apply {
            isFillViewport = false
            isNestedScrollingEnabled = true
            addView(logOutput, ViewGroup.LayoutParams(-1, -2))
        }
        card().apply {
            addView(logScroll, LinearLayout.LayoutParams(-1, dp(220)))
            content.addView(this)
        }
        setContentView(root)
        RuntimeLog.add(this, "Dashboard mở · SDK ${PiperSdkRuntimeService.SDK_VERSION}")
        handler.post(logRefresh)
        checkServices()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun checkServices() {
        serviceStatus.text = getString(R.string.services_checking)
        val started = android.os.SystemClock.elapsedRealtime()
        RuntimeLog.add(this, "Bắt đầu kiểm tra Services")
        PiperServicesSdk.request(this, PiperServicesSdk.OP_HEALTH) { result ->
            val latency = android.os.SystemClock.elapsedRealtime() - started
            serviceStatus.text = if (result.ok) {
                getString(R.string.services_available, result.values.getString("service_version") ?: "?")
            } else getString(R.string.services_unavailable, result.error ?: getString(R.string.unknown_error))
            connectionDetails.text = "Services ${latency} ms · SDK API ${PiperSdkRuntimeService.SDK_API_VERSION} · Binder chỉ phản hồi ứng dụng có signer/lineage tin cậy"
            RuntimeLog.add(this, "Services health · ${if (result.ok) "ok" else "failed"} · ${latency}ms")
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun section(parent: LinearLayout, title: String) {
        parent.addView(label(title, 13f, true, 0xFF72A7FF.toInt()), margin(top = 22, bottom = 8))
    }

    private fun card(vararg children: TextView): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((16 * resources.displayMetrics.density).toInt(), (14 * resources.displayMetrics.density).toInt(), (16 * resources.displayMetrics.density).toInt(), (14 * resources.displayMetrics.density).toInt())
            background = GradientDrawable().apply {
                setColor(0xFF182438.toInt())
                cornerRadius = 22f * resources.displayMetrics.density
                setStroke((1 * resources.displayMetrics.density).toInt(), 0xFF344660.toInt())
            }
        }
        children.forEachIndexed { index, child ->
            box.addView(child, if (index == 0) ViewGroup.LayoutParams(-1, -2) else margin(top = 6))
        }
        return box
    }

    private fun label(value: String, size: Float, bold: Boolean, color: Int) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER.takeIf { size >= 24f } ?: Gravity.START
    }

    private fun margin(top: Int = 0, bottom: Int = 0) = LinearLayout.LayoutParams(-1, -2).apply {
        topMargin = (top * resources.displayMetrics.density).toInt()
        bottomMargin = (bottom * resources.displayMetrics.density).toInt()
    }
}
