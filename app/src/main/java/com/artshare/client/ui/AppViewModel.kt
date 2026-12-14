package com.okyaa.client.ui

import android.app.Application
import com.okyaa.client.BuildConfig
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.okyaa.client.data.Api
import com.okyaa.client.data.Creation
import com.okyaa.client.data.Prefs
import com.okyaa.client.data.Query
import com.okyaa.client.data.TorrentInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ListState(
    val query: Query = Query(),
    val items: List<Creation> = emptyList(),
    val page: Int = 0,
    val loading: Boolean = false,
    val endReached: Boolean = false,
    val error: String? = null,
)

sealed interface FilesState {
    data object None : FilesState
    data object Loading : FilesState
    data class Ready(val info: TorrentInfo) : FilesState
    data class Failed(val message: String) : FilesState
}

sealed interface DetailState {
    data object Loading : DetailState
    data class Ready(val creation: Creation, val enriching: Boolean = false) : DetailState
    data class Failed(val message: String) : DetailState
}

class AppViewModel(app: Application) : AndroidViewModel(app) {

    val prefs = Prefs(app)
    private val api = Api(BuildConfig.SERVER_URL)

    private val _list = MutableStateFlow(ListState())
    val list: StateFlow<ListState> = _list.asStateFlow()

    private val _detail = MutableStateFlow<DetailState>(DetailState.Loading)
    val detail: StateFlow<DetailState> = _detail.asStateFlow()

    private var loadJob: Job? = null

    init {
        refresh()
    }

    fun setQuery(query: Query) {
        _list.value = ListState(query = query)
        refresh()
    }

    fun refresh() {
        loadJob?.cancel()
        _list.update { it.copy(items = emptyList(), page = 0, endReached = false, error = null) }
        loadMore()
    }

    fun loadMore() {
        val s = _list.value
        if (s.loading || s.endReached) return
        _list.update { it.copy(loading = true, error = null) }
        loadJob = viewModelScope.launch {
            val nextPage = s.page + 1
            runCatching { api.search(s.query, nextPage) }
                .onSuccess { page ->
                    _list.update {
                        it.copy(
                            items = (it.items + page.data).distinctBy { c -> c.id },
                            page = nextPage,
                            loading = false,
                            endReached = page.data.isEmpty(),
                        )
                    }
                }
                .onFailure { e ->
                    _list.update { it.copy(loading = false, error = e.message ?: "Erreur inconnue.") }
                }
        }
    }

    private var detailJob: Job? = null

    private val _files = MutableStateFlow<FilesState>(FilesState.None)
    val files: StateFlow<FilesState> = _files.asStateFlow()
    private var filesJob: Job? = null
    private var filesFor: String? = null

    /** Reads the file list from the creation's .torrent, once per link. */
    fun loadFiles(torrentUrl: String?, force: Boolean = false) {
        if (torrentUrl == null) { _files.value = FilesState.None; filesFor = null; return }
        if (!force && torrentUrl == filesFor && _files.value !is FilesState.Failed) return
        filesFor = torrentUrl
        filesJob?.cancel()
        _files.value = FilesState.Loading
        filesJob = viewModelScope.launch {
            _files.value = runCatching { api.torrentInfo(torrentUrl) }
                .fold({ FilesState.Ready(it) }, { FilesState.Failed(it.message ?: "Erreur inconnue.") })
        }
    }

    /** Shows what the list already knows at once, then fills in uploader and details from the server. */
    fun openDetail(id: String) {
        detailJob?.cancel()
        val cached = _list.value.items.firstOrNull { it.id == id }
        _detail.value = cached?.let { DetailState.Ready(it, enriching = true) } ?: DetailState.Loading
        detailJob = viewModelScope.launch {
            runCatching { api.creation(id) }
                .onSuccess { full ->
                    // Keep list values the detail route may leave out.
                    _detail.value = DetailState.Ready(
                        full.copy(
                            link = full.link ?: cached?.link,
                            magnet = full.magnet ?: cached?.magnet,
                            torrent = full.torrent ?: cached?.torrent,
                            category = full.category ?: cached?.category,
                        ),
                    )
                }
                .onFailure { e ->
                    _detail.value = if (cached != null) DetailState.Ready(cached)
                    else DetailState.Failed(e.message ?: "Erreur inconnue.")
                }
        }
    }

    fun filterByUser(user: String?) = setQuery(Query(user = user))

}
