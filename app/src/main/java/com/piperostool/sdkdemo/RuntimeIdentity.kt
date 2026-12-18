package com.piperostool.sdkdemo

import android.content.Context
import android.content.pm.PackageManager

/** Local identity check for this runtime before serving Binder requests. */
internal object RuntimeIdentity {
    private const val PACKAGE = "com.piperostool.sdk"
    private const val ROOT = "3D2A1FDB37E6A8207D411529556928948B68A767D3D7119FF1E03BAA4916B3C4"
    fun verified(context: Context): Boolean = runCatching {
        if (context.packageName != PACKAGE) return@runCatching false
        val digest = ROOT.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        context.packageManager.hasSigningCertificate(PACKAGE, digest, PackageManager.CERT_INPUT_SHA256)
    }.getOrDefault(false)
}
