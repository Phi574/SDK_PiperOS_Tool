package com.piperostool.sdkdemo

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.piperos.services.sdk.PiperServicesSdk

class MainActivity : Activity() {
    private lateinit var serviceStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val padding = (24 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(padding, padding, padding, padding)
        }
        root.addView(ImageView(this).apply {
            setImageResource(R.mipmap.ic_launcher)
            contentDescription = getString(R.string.app_name)
        }, LinearLayout.LayoutParams((104 * resources.displayMetrics.density).toInt(), (104 * resources.displayMetrics.density).toInt()))
        root.addView(TextView(this).apply {
            text = getString(R.string.app_name)
            textSize = 24f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = padding / 2 })
        root.addView(TextView(this).apply {
            text = getString(R.string.app_version)
            textSize = 14f
            gravity = Gravity.CENTER
        })
        serviceStatus = TextView(this).apply {
            text = getString(R.string.services_not_checked)
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, padding, 0, padding)
        }
        root.addView(serviceStatus)
        root.addView(Button(this).apply {
            text = getString(R.string.check_services)
            setOnClickListener { checkServices() }
        })
        setContentView(root)
        checkServices()
    }

    private fun checkServices() {
        serviceStatus.text = getString(R.string.services_checking)
        PiperServicesSdk.request(this, PiperServicesSdk.OP_HEALTH) { result ->
            serviceStatus.text = if (result.ok) {
                getString(R.string.services_available, result.values.getString("service_version") ?: "?")
            } else {
                getString(R.string.services_unavailable, result.error ?: getString(R.string.unknown_error))
            }
        }
    }
}
