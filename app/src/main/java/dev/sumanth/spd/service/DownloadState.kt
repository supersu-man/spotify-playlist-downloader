package dev.sumanth.spd.service

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.sumanth.spd.model.AppStatus
import dev.sumanth.spd.model.Track
import dev.sumanth.spd.utils.SpotifyScraper

object DownloadState {
    var appStatus by mutableStateOf(AppStatus.IDLE)
    var currentTrackIndex by mutableIntStateOf(-1)
    var playlistName by mutableStateOf("")
    var playlistMetadata by mutableStateOf<SpotifyScraper.PlaylistMetadata?>(null)
    val tracks = mutableStateListOf<Track>()
}
