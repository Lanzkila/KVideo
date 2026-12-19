package com.lanzkila.kvideo.data.local

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

enum class LocalMediaAccess {
    FULL,
    SELECTED,
    DENIED,
}

fun getLocalMediaAccess(context: Context): LocalMediaAccess {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val fullAccess = context.checkSelfPermission(
            Manifest.permission.READ_MEDIA_VIDEO,
        ) == PackageManager.PERMISSION_GRANTED
        if (fullAccess) return LocalMediaAccess.FULL

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val selectedAccess = context.checkSelfPermission(
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            ) == PackageManager.PERMISSION_GRANTED
            if (selectedAccess) return LocalMediaAccess.SELECTED
        }

        return LocalMediaAccess.DENIED
    }

    val legacyAccess = context.checkSelfPermission(
        Manifest.permission.READ_EXTERNAL_STORAGE,
    ) == PackageManager.PERMISSION_GRANTED

    return if (legacyAccess) LocalMediaAccess.FULL else LocalMediaAccess.DENIED
}

fun localMediaPermissionRequest(): Array<String> {
    return when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )

        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
        )

        else -> arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE,
        )
    }
}
