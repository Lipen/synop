package dev.sapphiron.weather.core.ui

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

fun appVersion(context: Context): String =
    runCatching {
        val packageInfo =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
        packageInfo.versionName ?: "0.1.0"
    }.getOrDefault("0.1.0")
