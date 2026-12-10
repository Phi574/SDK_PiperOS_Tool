package com.piperostool.sdkdemo

import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Binder
import android.os.Bundle
import android.os.IBinder
import com.piperos.services.sdk.IPiperSdkRuntime

/** Separate runtime endpoint consumed by PiperOS Services. It intentionally has no launcher UI. */
class PiperSdkRuntimeService : Service() {
    override fun onCreate() {
        super.onCreate()
        SdkHealthAuditWork.schedule(this)
    }

    private val binder = object : IPiperSdkRuntime.Stub() {
        override fun health(): Bundle {
            val caller = packageManager.getPackagesForUid(Binder.getCallingUid()).orEmpty()
                .firstOrNull { it == SERVICES_PACKAGE || it == PIPEROS_TOOL_PACKAGE } ?: "untrusted"
            if (!isTrustedHealthCaller()) {
                RuntimeLog.add(this@PiperSdkRuntimeService, "health · $caller · denied")
                return Bundle().apply {
                    putBoolean("ok", false)
                    putString("error", "Untrusted PiperOS Tool or Services caller")
                }
            }
            RuntimeLog.add(this@PiperSdkRuntimeService, "health · $caller · ok")
            return Bundle().apply {
                putBoolean("ok", true)
                putInt("sdk_api_version", SDK_API_VERSION)
                putString("sdk_version", SDK_VERSION)
                putLong("checked_at", android.os.SystemClock.elapsedRealtime())
                putStringArrayList("capabilities", arrayListOf("component_identity", "service_health", "secure_ipc"))
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? =
        if (intent?.action == ACTION_BIND) binder else null

    private fun isTrustedHealthCaller(): Boolean {
        val packages = packageManager.getPackagesForUid(Binder.getCallingUid()).orEmpty()
        return packages.any { callerPackage ->
            val rootCertificate = when (callerPackage) {
                SERVICES_PACKAGE -> SERVICES_ROOT_CERT_SHA256
                PIPEROS_TOOL_PACKAGE -> PIPEROS_TOOL_ROOT_CERT_SHA256
                else -> return@any false
            }
            val digest = rootCertificate.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
            runCatching {
                packageManager.hasSigningCertificate(callerPackage, digest, PackageManager.CERT_INPUT_SHA256)
            }.getOrDefault(false)
        }
    }

    companion object {
        const val ACTION_BIND = "com.piper.os.sdk.action.BIND_RUNTIME"
        const val SDK_VERSION = "1.0.3"
        const val SDK_API_VERSION = 1
        private const val SERVICES_PACKAGE = "com.piperostool.services"
        private const val SERVICES_ROOT_CERT_SHA256 = "7524F93E859F83B87F68C1E42A25B5D8B9EAE81F130E28728A0DB658D756E473"
        private const val PIPEROS_TOOL_PACKAGE = "com.piper.os.tool"
        private const val PIPEROS_TOOL_ROOT_CERT_SHA256 = "2146EE0C106ED02C127BCFFF4187C433D9FBDC310B8CE1FE0ED0184B33556B36"
    }
}
