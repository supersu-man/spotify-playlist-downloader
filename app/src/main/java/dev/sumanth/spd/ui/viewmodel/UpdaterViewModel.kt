package dev.sumanth.spd.ui.viewmodel

import android.app.Activity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.sumanth.spd.BuildConfig
import dev.sumanth.spd.utils.AppUpdaterManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class UpdaterViewModel : ViewModel() {
    var updateFound by mutableStateOf(false)
    private var updaterManager: AppUpdaterManager? = null

    fun checkForUpdate(context: Activity) {
        if (!BuildConfig.ENABLE_UPDATE_CHECK) return

        viewModelScope.launch(Dispatchers.IO) {
            val manager = AppUpdaterManager(context)
            updaterManager = manager
            if (manager.checkForUpdate()) {
                updateFound = true
            }
        }
    }

    fun downloadUpdate() {
        viewModelScope.launch(Dispatchers.IO) {
            updaterManager?.requestDownload()
        }
    }
}
