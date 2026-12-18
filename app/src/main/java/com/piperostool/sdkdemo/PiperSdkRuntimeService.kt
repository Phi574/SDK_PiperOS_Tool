package com.piperostool.sdkdemo

import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Binder
import android.os.Bundle
import android.os.IBinder
import com.piperos.services.sdk.IPiperSdkRuntime
import java.util.UUID

/** Separate runtime endpoint consumed by PiperOS Services. It intentionally has no launcher UI. */
class PiperSdkRuntimeService : Service() {
    override fun onCreate() {
        super.onCreate()
        SdkHealthAuditWork.schedule(this)
    }

    private val binder = object : IPiperSdkRuntime.Stub() {
        override fun health(): Bundle {
            if (!RuntimeIdentity.verified(this@PiperSdkRuntimeService)) return denial("SDK signing identity is invalid")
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
                putString("runtime_mode", "binder_on_demand")
                putInt("background_contract_revision", 1)
                putStringArrayList("capabilities", arrayListOf("component_identity", "service_health", "secure_ipc", "per_request_feature_authorization", "turbo_sound_authorization"))
            }
        }

        override fun authorizeOperation(feature: String?, operation: String?, requestId: String?): Bundle {
            if (!RuntimeIdentity.verified(this@PiperSdkRuntimeService)) return denial("SDK signing identity is invalid")
            val callerPackages = packageManager.getPackagesForUid(Binder.getCallingUid()).orEmpty()
            if (SERVICES_PACKAGE !in callerPackages || !isTrustedPackage(SERVICES_PACKAGE, SERVICES_ROOT_CERT_SHA256)) {
                RuntimeLog.add(this@PiperSdkRuntimeService, "feature_request · denied caller")
                return denial("Only the signed PiperOS Services runtime may request feature authorization")
            }
            if (!isTrustedPackage(PIPEROS_TOOL_PACKAGE, PIPEROS_TOOL_ROOT_CERT_SHA256)) {
                RuntimeLog.add(this@PiperSdkRuntimeService, "feature_request · denied Tool identity")
                return denial("The installed PiperOS Tool signing identity is not trusted")
            }
            val featureKey = feature.orEmpty()
            val operationKey = operation.orEmpty()
            val validRequestId = runCatching { UUID.fromString(requestId.orEmpty()).toString() == requestId }.getOrDefault(false)
            if (!validRequestId || !ALLOWED_OPERATIONS[featureKey].orEmpty().contains(operationKey)) {
                RuntimeLog.add(this@PiperSdkRuntimeService, "feature_request · denied $featureKey.$operationKey")
                return denial("Unsupported PiperOS feature operation")
            }
            RuntimeLog.add(this@PiperSdkRuntimeService, "feature_request · $featureKey.$operationKey · authorized")
            return Bundle().apply {
                putBoolean("ok", true)
                putBoolean("authorized", true)
                putString("request_id", requestId)
                putString("feature", featureKey)
                putString("operation", operationKey)
                putInt("sdk_api_version", SDK_API_VERSION)
                putString("sdk_version", SDK_VERSION)
                putLong("authorized_at", android.os.SystemClock.elapsedRealtime())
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

    private fun isTrustedPackage(packageName: String, certificateSha256: String): Boolean {
        if (certificateSha256.length != 64) return false
        val digest = runCatching { certificateSha256.chunked(2).map { it.toInt(16).toByte() }.toByteArray() }.getOrNull()
            ?: return false
        return runCatching {
            packageManager.hasSigningCertificate(packageName, digest, PackageManager.CERT_INPUT_SHA256)
        }.getOrDefault(false)
    }

    private fun denial(reason: String) = Bundle().apply {
        putBoolean("ok", false)
        putBoolean("authorized", false)
        putString("error", reason)
    }

    companion object {
        const val ACTION_BIND = "com.piper.os.sdk.action.BIND_RUNTIME"
        const val SDK_VERSION = "1.0.6.PRE"
        const val SDK_API_VERSION = 2
        private const val SERVICES_PACKAGE = "com.piperostool.services"
        private const val SERVICES_ROOT_CERT_SHA256 = "7524F93E859F83B87F68C1E42A25B5D8B9EAE81F130E28728A0DB658D756E473"
        private const val PIPEROS_TOOL_PACKAGE = "com.piper.os.tool"
        private const val PIPEROS_TOOL_ROOT_CERT_SHA256 = "2146EE0C106ED02C127BCFFF4187C433D9FBDC310B8CE1FE0ED0184B33556B36"
        private val ALLOWED_OPERATIONS = mapOf(
            "authentication" to setOf("health", "open", "status", "lookup_email", "sign_in", "sign_up", "password_reset", "change_password", "update_profile", "sign_out", "link", "unlink", "refresh"),
            "browser" to setOf("health", "open", "navigate", "download", "cancel", "sync", "passkey", "profile"),
            "qr" to setOf("health", "open", "scan", "generate", "decode"),
            "media" to setOf("health", "open", "play", "pause", "stop", "seek", "cast", "configure"),
            "two_factor" to setOf("health", "open", "read", "add", "edit", "delete", "verify", "backup"),
            "fake_map_gps" to setOf("health", "open", "start", "stop", "configure", "set_location", "start_route", "stop_route"),
            "view_remote" to setOf("health", "open", "start", "stop", "connect", "disconnect", "configure", "capture", "control"),
            "adb" to setOf("health", "open", "status", "pair", "connect", "disconnect", "configure", "command", "file_read", "file_write"),
            "files" to setOf("health", "open", "read", "write", "delete", "copy", "move", "backup", "restore", "compress", "extract", "cancel"),
            "phone_assistant" to setOf("health", "open", "status", "refresh", "configure", "enable", "disable", "remind", "sync", "capture_notification", "remove_notification"),
            "turbo_sound" to setOf("health", "open", "status", "configure", "enable", "preset", "reset"),
            "app_updates" to setOf("check", "download", "cancel", "install", "retry")
        )
    }
}
