package dev.sumanth.spd.utils

import android.app.Activity
import com.supersuman.apkupdater.ApkUpdater
import dev.sumanth.spd.R

class AppUpdaterManager(private val context: Activity) {
    private var updater: ApkUpdater? = null

    suspend fun checkForUpdate(): Boolean {
        return try {
            updater = ApkUpdater(context, context.getString(R.string.update_url)).apply {
                threeNumbers = true
            }
            updater?.isNewUpdateAvailable() == true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun requestDownload() {
        try {
            updater?.requestDownload()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
