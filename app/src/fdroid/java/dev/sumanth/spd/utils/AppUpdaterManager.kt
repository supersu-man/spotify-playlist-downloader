package dev.sumanth.spd.utils

import android.app.Activity

@Suppress("UNUSED_PARAMETER")
class AppUpdaterManager(context: Activity) {
    suspend fun checkForUpdate(): Boolean = false
    suspend fun requestDownload() {}
}
