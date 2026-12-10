package com.piperostool.sdkdemo

import android.content.Context
import android.content.pm.PackageManager
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.core.content.edit
import java.util.concurrent.TimeUnit

/** Low-cost local signer audit; it reports missing peers and never modifies or installs apps. */
internal object SdkHealthAuditWork {
    private const val PERIODIC_NAME = "piperos_sdk_local_health_audit"
    private const val INITIAL_NAME = "piperos_sdk_initial_health_audit"

    fun schedule(context: Context) {
        val manager = WorkManager.getInstance(context.applicationContext)
        manager.enqueueUniquePeriodicWork(
            PERIODIC_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<SdkHealthAuditWorker>(24, TimeUnit.HOURS).build()
        )
        val scheduleState = context.applicationContext.getSharedPreferences("sdk_runtime_health_audit_state", Context.MODE_PRIVATE)
        if (!scheduleState.getBoolean("initial_scheduled", false)) {
            manager.enqueueUniqueWork(
                INITIAL_NAME,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<SdkHealthAuditWorker>().setInitialDelay(45, TimeUnit.SECONDS).build()
            )
            scheduleState.edit(commit = true) { putBoolean("initial_scheduled", true) }
        }
    }
}

internal class SdkHealthAuditWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result = runCatching {
        val sdkOk = trusted(applicationContext, SDK_PACKAGE, SDK_CERT)
        val servicesOk = trusted(applicationContext, SERVICES_PACKAGE, SERVICES_CERT)
        val toolOk = trusted(applicationContext, TOOL_PACKAGE, TOOL_CERT)
        RuntimeLog.add(applicationContext, "WorkManager health · SDK signer ${state(sdkOk)} · Services ${state(servicesOk)} · Tool ${state(toolOk)}")
        Result.success()
    }.getOrElse {
        RuntimeLog.add(applicationContext, "WorkManager health · lỗi tạm thời · ${it.javaClass.simpleName}")
        if (runAttemptCount < 2) Result.retry() else Result.failure()
    }

    private fun state(ok: Boolean) = if (ok) "ok" else "thiếu/không tin cậy"
    private fun trusted(context: Context, pkg: String, hex: String): Boolean = runCatching {
        val digest = hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        context.packageManager.hasSigningCertificate(pkg, digest, PackageManager.CERT_INPUT_SHA256)
    }.getOrDefault(false)

    private companion object {
        const val SDK_PACKAGE = "com.piperostool.sdk"
        const val SERVICES_PACKAGE = "com.piperostool.services"
        const val TOOL_PACKAGE = "com.piper.os.tool"
        const val SDK_CERT = "3D2A1FDB37E6A8207D411529556928948B68A767D3D7119FF1E03BAA4916B3C4"
        const val SERVICES_CERT = "7524F93E859F83B87F68C1E42A25B5D8B9EAE81F130E28728A0DB658D756E473"
        const val TOOL_CERT = "2146EE0C106ED02C127BCFFF4187C433D9FBDC310B8CE1FE0ED0184B33556B36"
    }
}
