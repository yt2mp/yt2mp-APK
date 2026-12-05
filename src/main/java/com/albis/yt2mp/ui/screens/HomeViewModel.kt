package com.albis.yt2mp.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.albis.yt2mp.ai.AiSearchClient
import com.albis.yt2mp.data.HistoryEntry
import com.albis.yt2mp.data.HistoryStore
import com.albis.yt2mp.data.SettingsStore
import com.albis.yt2mp.download.DownloadCoordinator
import com.albis.yt2mp.download.Engine
import com.albis.yt2mp.download.FormatOptions
import com.albis.yt2mp.download.Converter
import com.albis.yt2mp.download.Scan
import com.albis.yt2mp.download.Spotify
import com.albis.yt2mp.model.PlaylistEntry
import com.albis.yt2mp.download.Updater
import com.albis.yt2mp.model.Format
import com.albis.yt2mp.model.Media
import com.albis.yt2mp.model.Playlist
import com.albis.yt2mp.model.Progress
import com.albis.yt2mp.model.Source
import com.albis.yt2mp.model.VideoCodec
import com.albis.yt2mp.model.tabForUrl
import com.albis.yt2mp.ui.theme.ThemePref
import com.albis.yt2mp.update.AppUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeState(
    val source: Source = Source.YouTube,
    val url: String = "",
    val theme: ThemePref = ThemePref.Dark,
    val fetching: Boolean = false,
    val media: Media? = null,
    val playlist: Playlist? = null,
    /** What the Find tab dug out of a page; null before any scan. */
    val found: List<Scan.Found>? = null,
    val convertFiles: List<ConvertItem> = emptyList(),
    val convertTarget: String? = null,
    /** Ids of the playlist entries that are ticked. */
    val picked: Set<String> = emptySet(),
    val error: String? = null,
    val aiConfigured: Boolean = false,
    val engineProblem: String? = null,
    val defaultAudio: String = "m4a",
    val saveLocation: String = com.albis.yt2mp.data.SaveLocation.MUSIC_AND_FILES,
    val aiEndpoint: String = "",
    val videoCodec: VideoCodec = VideoCodec.H264,
    val keepHistory: Boolean = true,
    val checkOnStart: Boolean = true,
    val groqKey: String = "",
    /** Searches left today on the shared service. */
    val aiLeft: Int = AI_PER_DAY,
    val showSettings: Boolean = false,
    val downloaderVersion: String? = null,
    val updating: Boolean = false,
    val updateMessage: String? = null,
    val appVersion: String = "",
    val appUpdate: AppUpdater.Result.Available? = null,
    val appUpdateBusy: Boolean = false,
    val appUpdateMessage: String? = null,
    /** 0..1 while the new release downloads; null when nothing is running. */
    val appUpdateProgress: Float? = null,
)

/** One file waiting in, or finished by, the converter. */
data class ConvertItem(
    val id: Int,
    val file: Converter.Picked,
    val progress: Progress = Progress.Idle,
)

const val AI_PER_DAY = 5
private const val DAY_MS = 24L * 60 * 60 * 1000

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val settings = SettingsStore(app)
    private val ai = AiSearchClient(
        endpointProvider = { endpoint },
        installId = { settings.installId() },
        ownKey = { _state.value.groqKey },
        firstResult = { Engine.firstSearchResult(app, it) },
    )

    @Volatile
    private var endpoint: String = ""

    private val _state = MutableStateFlow(HomeState(appVersion = AppUpdater.currentVersion()))
    val state: StateFlow<HomeState> = _state.asStateFlow()

    val downloads: StateFlow<Map<String, DownloadCoordinator.Job>> = DownloadCoordinator.state

    val history: StateFlow<List<HistoryEntry>> = HistoryStore.entries

    init {
        HistoryStore.load(app)
        viewModelScope.launch {
            settings.settings.collect { saved ->
                endpoint = saved.aiEndpoint
                HistoryStore.enabled = saved.keepHistory
                _state.update {
                    it.copy(
                        theme = saved.theme,
                        defaultAudio = saved.defaultAudio,
                        saveLocation = saved.saveLocation,
                        aiEndpoint = saved.aiEndpoint,
                        videoCodec = VideoCodec.parse(saved.videoCodec),
                        keepHistory = saved.keepHistory,
                        checkOnStart = saved.checkOnStart,
                        groqKey = saved.groqKey,
                        aiLeft = AI_PER_DAY - saved.aiUses.count { t -> System.currentTimeMillis() - t < DAY_MS },
                        aiConfigured = saved.aiEndpoint.isNotBlank(),
                    )
                }
            }
        }

        viewModelScope.launch {
            if (settings.settings.first().checkOnStart) {
                val found = AppUpdater.check()
                if (found is AppUpdater.Result.Available) {
                    _state.update { it.copy(appUpdate = found) }
                }
            }
        }

        // Unpacking python and ffmpeg takes a moment on first launch; doing it
        // now means the first download doesn't pay for it.
        viewModelScope.launch {
            when (val ready = Engine.ensureReady(getApplication())) {
                is Engine.Ready.No -> _state.update { it.copy(engineProblem = ready.message) }
                else -> {
                    _state.update {
                        it.copy(
                            engineProblem = null,
                            downloaderVersion = Updater.currentVersion(getApplication()),
                        )
                    }
                    // The version shipped in the APK gets refused by YouTube
                    // within months, so replace it once before the user hits a
                    // download that would only fail.
                    Updater.updateOnFirstRunIfNeeded(getApplication())
                    _state.update {
                        it.copy(downloaderVersion = Updater.currentVersion(getApplication()))
                    }
                }
            }
        }
    }

    fun onUrlChange(value: String) = _state.update {
        // A link pasted into the wrong tab moves to the tab it belongs to.
        val tab = tabForUrl(value)
        val moves = tab != null && tab != it.source && !it.source.isAi && !it.source.isPage &&
            it.source != Source.Find
        it.copy(url = value, error = null, source = if (moves) tab!! else it.source, media = if (moves) null else it.media)
    }

    fun onHistoryAgain(entry: HistoryEntry) {
        _state.update { it.copy(source = tabForUrl(entry.url) ?: Source.Link, url = entry.url, media = null, error = null) }
        onSubmit()
    }

    fun onPlaylistToggle(id: String) = _state.update {
        it.copy(picked = if (id in it.picked) it.picked - id else it.picked + id)
    }

    fun onPlaylistAll(all: Boolean) = _state.update {
        it.copy(picked = if (all) it.playlist?.entries.orEmpty().map { e -> e.id }.toSet() else emptySet())
    }

    /** Starts every ticked entry; the coordinator runs two at a time. */
    fun onPlaylistDownload(audio: Boolean) {
        val current = _state.value
        val list = current.playlist ?: return
        val format = if (audio) {
            val mp3 = current.defaultAudio == FormatOptions.MP3
            Format(
                id = if (mp3) FormatOptions.MP3 else FormatOptions.M4A,
                label = if (mp3) "MP3" else "M4A",
                kind = Format.Kind.Audio,
                bytes = null,
            )
        } else {
            // No height: the best H.264 up to 1080p, so every file plays everywhere.
            Format(id = "best", label = "Video", kind = Format.Kind.Video, bytes = null)
        }
        list.entries.filter { it.id in current.picked }.forEach { entry ->
            DownloadCoordinator.start(
                getApplication(), entry.url, entry.title, format, current.saveLocation,
                VideoCodec.H264, key = entry.id,
            )
        }
    }

    /** A result from the Find tab goes to the tab it belongs to and is fetched there. */
    fun onFoundOpen(item: Scan.Found) {
        _state.update {
            it.copy(source = tabForUrl(item.url) ?: Source.Link, url = item.url, found = null, media = null, error = null)
        }
        onSubmit()
    }

    private var convertIds = 0
    private val convertJobs = mutableMapOf<Int, kotlinx.coroutines.Job>()

    fun onConvertPicked(uris: List<android.net.Uri>) {
        val added = uris.mapNotNull { Converter.describe(getApplication(), it) }
            .map { ConvertItem(++convertIds, it) }
        if (added.isEmpty()) {
            _state.update { it.copy(error = "Pick a video, a song or a picture.") }
            return
        }
        _state.update { s ->
            val files = s.convertFiles + added
            // The format a list starts on: the first one every file can become.
            val target = s.convertTarget?.takeIf { id ->
                Converter.target(id)?.let { t -> files.all { Converter.accepts(t, it.file.kind) } } == true
            } ?: Converter.TARGETS.firstOrNull { t -> files.all { Converter.natural(t, it.file.kind) } }?.id
            s.copy(convertFiles = files, convertTarget = target, error = null)
        }
    }

    fun onConvertTarget(id: String) = _state.update { it.copy(convertTarget = id) }

    fun onConvertRemove(id: Int) {
        convertJobs.remove(id)?.cancel()
        _state.update { it.copy(convertFiles = it.convertFiles.filterNot { f -> f.id == id }) }
    }

    fun onConvertClear() {
        convertJobs.values.forEach { it.cancel() }
        convertJobs.clear()
        _state.update { it.copy(convertFiles = emptyList(), convertTarget = null) }
    }

    fun onConvertStart() {
        val s = _state.value
        val target = s.convertTarget?.let(Converter::target) ?: return
        s.convertFiles.filter { it.progress is Progress.Idle || it.progress is Progress.Failed || it.progress is Progress.Stopped }
            .filter { Converter.accepts(target, it.file.kind) }
            .forEach { item -> startConvert(item, target) }
    }

    private fun startConvert(item: ConvertItem, target: Converter.Target) {
        fun set(p: Progress) = _state.update { s ->
            s.copy(convertFiles = s.convertFiles.map { if (it.id == item.id) it.copy(progress = p) else it })
        }
        set(Progress.Running(0f, null))
        DownloadCoordinator.convertingChanged(getApplication(), +1)
        convertJobs[item.id] = viewModelScope.launch {
            val result = try {
                Converter.convert(getApplication(), item.file, target, _state.value.saveLocation) {
                    set(Progress.Running(it, null))
                }
            } finally {
                DownloadCoordinator.convertingChanged(getApplication(), -1)
            }
            set(
                result.fold(
                    onSuccess = { Progress.Done(it.displayName) },
                    onFailure = {
                        if (it is kotlinx.coroutines.CancellationException) Progress.Stopped
                        else Progress.Failed(
                            (it as? Converter.Failure)?.message ?: "That didn't convert. Try another format.",
                        )
                    },
                ),
            )
            convertJobs.remove(item.id)
        }
    }

    fun onConvertStop(id: Int) {
        convertJobs.remove(id)?.cancel()
    }

    fun onHistoryRemove(entry: HistoryEntry) = HistoryStore.remove(getApplication(), entry)

    fun onHistoryClear() = HistoryStore.clear(getApplication())

    fun onSourceChange(source: Source) = _state.update {
        it.copy(source = source, media = null, error = null)
    }

    fun onThemeToggle() {
        val next = if (_state.value.theme == ThemePref.Dark) ThemePref.Light else ThemePref.Dark
        _state.update { it.copy(theme = next) }
        viewModelScope.launch { settings.setTheme(next) }
    }

    fun onSubmit() {
        val current = _state.value
        val input = current.url.trim()
        if (input.isEmpty() || current.fetching) return

        _state.update { it.copy(fetching = true, error = null, media = null, playlist = null, found = null) }

        viewModelScope.launch {
            val link = if (current.source.isAi) {
                when (val result = ai.search(input)) {
                    is AiSearchClient.Result.Found -> {
                        if (_state.value.groqKey.isBlank()) countAiUse(spent = false)
                        result.url
                    }
                    is AiSearchClient.Result.Unconfigured -> {
                        _state.update {
                            it.copy(fetching = false, error = "AI search isn't switched on yet.")
                        }
                        return@launch
                    }
                    is AiSearchClient.Result.Error -> {
                        if (result.message.startsWith("That's today's")) countAiUse(spent = true)
                        _state.update { it.copy(fetching = false, error = result.message) }
                        return@launch
                    }
                }
            } else {
                input
            }

            if (current.source == Source.Find) {
                try {
                    val results = Scan.scan(getApplication(), link)
                    _state.update {
                        it.copy(
                            fetching = false,
                            found = results,
                            error = if (results.isEmpty()) "Nothing downloadable was found on that page." else null,
                        )
                    }
                } catch (e: Scan.Failure) {
                    _state.update { it.copy(fetching = false, error = e.message) }
                } catch (e: Exception) {
                    _state.update { it.copy(fetching = false, error = "The scan didn't work. Try again in a moment.") }
                }
                return@launch
            }

            if (current.source == Source.Spotify) {
                try {
                    val spotifyLink = Spotify.resolve(link)
                    if (spotifyLink.kind == Spotify.Kind.Track) {
                        val track = Spotify.track(spotifyLink.id)
                        val mp3 = FormatOptions.MP3
                        val media = Media(
                            title = track.title,
                            uploader = track.artists.joinToString(", "),
                            durationSeconds = track.seconds.toInt(),
                            thumbnailUrl = track.cover,
                            source = Source.Spotify,
                            audio = listOf(
                                Format(FormatOptions.M4A, "M4A", Format.Kind.Audio, null, note = "fastest"),
                                Format(mp3, "MP3", Format.Kind.Audio, null, note = "converts first"),
                            ),
                            video = emptyList(),
                        )
                        _state.update { it.copy(fetching = false, media = media, url = track.url) }
                    } else {
                        val list = Spotify.collection(spotifyLink)
                        val playlist = Playlist(
                            title = list.title,
                            uploader = "Spotify",
                            entries = list.tracks.map {
                                PlaylistEntry(it.id, it.fileTitle, it.url, it.seconds.toInt())
                            },
                        )
                        _state.update {
                            it.copy(
                                fetching = false, playlist = playlist,
                                picked = playlist.entries.map { e -> e.id }.toSet(),
                            )
                        }
                    }
                } catch (e: Spotify.Failure) {
                    _state.update { it.copy(fetching = false, error = e.message) }
                }
                return@launch
            }

            if (current.source == Source.YouTube && Engine.isPlaylistLink(link)) {
                Engine.fetchPlaylist(getApplication(), link)
                    .onSuccess { list ->
                        _state.update {
                            it.copy(
                                fetching = false, playlist = list, url = link,
                                picked = list.entries.map { e -> e.id }.toSet(),
                            )
                        }
                    }
                    .onFailure { error ->
                        _state.update {
                            it.copy(fetching = false, error = error.message ?: "That didn't work.")
                        }
                    }
                return@launch
            }

            Engine.fetch(getApplication(), link, current.source)
                .onSuccess { media ->
                    _state.update { it.copy(fetching = false, media = media, url = link) }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(fetching = false, error = error.message ?: "That didn't work.")
                    }
                }
        }
    }

    fun onDownload(format: Format) {
        val current = _state.value
        val media = current.media ?: return
        DownloadCoordinator.start(
            getApplication(), current.url, media.title, format, current.saveLocation,
            current.videoCodec,
        )
    }

    fun onKeepHistoryChange(on: Boolean) {
        _state.update { it.copy(keepHistory = on) }
        viewModelScope.launch { settings.setKeepHistory(on) }
    }

    fun onCheckOnStartChange(on: Boolean) {
        _state.update { it.copy(checkOnStart = on) }
        viewModelScope.launch { settings.setCheckOnStart(on) }
    }

    fun onGroqKeyChange(key: String) {
        _state.update { it.copy(groqKey = key.trim()) }
        viewModelScope.launch { settings.setGroqKey(key) }
    }

    /** One search on the shared service used, counted over a rolling day. */
    private suspend fun countAiUse(spent: Boolean) {
        val now = System.currentTimeMillis()
        val recent = settings.settings.first().aiUses.filter { now - it < DAY_MS }
        val next = if (spent) List(AI_PER_DAY) { now } else recent + now
        settings.setAiUses(next)
    }

    fun onCodecChange(codec: VideoCodec) {
        _state.update { it.copy(videoCodec = codec) }
        viewModelScope.launch { settings.setVideoCodec(codec.id) }
    }

    fun onStop(format: Format) = DownloadCoordinator.stop(getApplication(), format.id)

    fun onRetry(format: Format) = DownloadCoordinator.retry(getApplication(), format.id)

    fun progressOf(format: Format): Progress = DownloadCoordinator.progressOf(format.id)

    fun onOpenSettings() = _state.update { it.copy(showSettings = true) }

    fun onCloseSettings() = _state.update { it.copy(showSettings = false) }

    fun onThemeChange(pref: ThemePref) {
        _state.update { it.copy(theme = pref) }
        viewModelScope.launch { settings.setTheme(pref) }
    }

    fun onDefaultAudioChange(id: String) {
        _state.update { it.copy(defaultAudio = id) }
        viewModelScope.launch { settings.setDefaultAudio(id) }
    }

    fun onSaveLocationChange(id: String) {
        _state.update { it.copy(saveLocation = id) }
        viewModelScope.launch { settings.setSaveLocation(id) }
    }

    /**
     * Looks for a newer yt2mp. Mirrors the desktop build: the check only
     * reports, and nothing installs until the user presses Update.
     */
    fun onCheckForAppUpdate() {
        if (_state.value.appUpdateBusy) return
        _state.update { it.copy(appUpdateBusy = true, appUpdateMessage = null) }

        viewModelScope.launch {
            when (val result = AppUpdater.check()) {
                is AppUpdater.Result.Available -> _state.update {
                    it.copy(appUpdateBusy = false, appUpdate = result)
                }
                is AppUpdater.Result.UpToDate -> _state.update {
                    it.copy(appUpdateBusy = false, appUpdateMessage = "yt2mp is up to date.")
                }
                is AppUpdater.Result.Failed -> _state.update {
                    it.copy(appUpdateBusy = false, appUpdateMessage = result.message)
                }
            }
        }
    }

    fun onInstallAppUpdate() {
        val update = _state.value.appUpdate ?: return
        if (_state.value.appUpdateBusy) return
        _state.update { it.copy(appUpdateBusy = true, appUpdateProgress = 0f, appUpdateMessage = null) }

        viewModelScope.launch {
            val error = AppUpdater.downloadAndInstall(getApplication(), update) { fraction ->
                _state.update { it.copy(appUpdateProgress = fraction) }
            }
            // Android asks for permission the first time an app opens an
            // installer. Saying so beats a screen that looks like it stalled.
            val note = error ?: if (!AppUpdater.canRequestInstall(getApplication())) {
                "Allow yt2mp to install apps, then press Update again."
            } else {
                null
            }
            _state.update {
                it.copy(
                    appUpdateBusy = false,
                    appUpdateProgress = null,
                    appUpdateMessage = note,
                )
            }
        }
    }

    fun onCheckForUpdate() {
        if (_state.value.updating) return
        _state.update { it.copy(updating = true, updateMessage = null) }

        viewModelScope.launch {
            val message = when (val result = Updater.update(getApplication())) {
                is Updater.Result.Updated -> "Updated."
                is Updater.Result.AlreadyCurrent -> "Already up to date."
                is Updater.Result.Failed -> result.message
            }
            _state.update {
                it.copy(
                    updating = false,
                    updateMessage = message,
                    downloaderVersion = Updater.currentVersion(getApplication()),
                )
            }
        }
    }

    fun onAiEndpointChange(url: String) {
        endpoint = url
        _state.update { it.copy(aiEndpoint = url, aiConfigured = url.isNotBlank()) }
        viewModelScope.launch { settings.setAiEndpoint(url) }
    }
}
