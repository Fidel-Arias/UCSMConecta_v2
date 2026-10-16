package org.ucsmconecta.mod.core.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import org.ucsmconecta.mod.MyApplication

actual fun openAppSettings() {
    val context: Context = MyApplication.instance.applicationContext
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}