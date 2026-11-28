package com.watchtogether.ui.library

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.watchtogether.data.model.VideoItem
import com.watchtogether.data.repository.VideoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class VideoLibraryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = VideoRepository(application)

    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    private var allVideos: List<VideoItem> = emptyList()
    private var videoFolders: Map<String, List<VideoItem>> = emptyMap()
    private var loadJob: Job? = null

    fun loadVideos() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                allVideos = repository.loadVideos()
                videoFolders = allVideos.groupBy { it.folderName }
                val currentFilter = _uiState.value.filter
                val filter = if (currentFilter is Filter.Folder && currentFilter.name !in videoFolders) {
                    Filter.All
                } else {
                    currentFilter
                }
                _uiState.value = LibraryUiState(
                    videos = videosFor(filter),
                    folders = videoFolders.keys.toList(),
                    filter = filter
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                allVideos = emptyList()
                videoFolders = emptyMap()
                _uiState.value = LibraryUiState(error = e.message)
            }
        }
    }

    fun selectFilter(filter: Filter) {
        _uiState.value = _uiState.value.copy(videos = videosFor(filter), filter = filter)
    }

    private fun videosFor(filter: Filter): List<VideoItem> = when (filter) {
        Filter.All -> allVideos
        Filter.Recent -> allVideos.sortedByDescending { it.dateAdded }.take(20)
        is Filter.Folder -> videoFolders[filter.name].orEmpty()
    }

    sealed interface Filter {
        data object All : Filter
        data object Recent : Filter
        data class Folder(val name: String) : Filter
    }

    data class LibraryUiState(
        val videos: List<VideoItem> = emptyList(),
        val folders: List<String> = emptyList(),
        val filter: Filter = Filter.All,
        val isLoading: Boolean = false,
        val error: String? = null
    )
}
