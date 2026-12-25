package io.github.drawerdev.musicplayer.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import io.github.drawerdev.musicplayer.ui.screen.MINI_DISC_STANDARD_STEP
import io.github.drawerdev.musicplayer.core.player.controller.MusicController
import io.github.drawerdev.musicplayer.core.player.repository.LocalMediaRepository
import io.github.drawerdev.musicplayer.core.player.data.SettingsRepository
import io.github.drawerdev.musicplayer.core.player.data.ThemeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject
import android.media.audiofx.Equalizer
import android.net.Uri
import android.util.Log
import io.github.drawerdev.musicplayer.device.MusicHome
import io.github.drawerdev.musicplayer.device.QuietMode
import android.content.Intent
import android.graphics.drawable.Drawable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** apps ページに並べる、起動できるアプリ。 */
data class AppEntry(
    val label: String,
    val packageName: String,
    val className: String,
    val icon: Drawable?
) {
    /** 隠したアプリの記録に使うキー。 */
    val key: String get() = "$packageName/$className"
}

data class ArtistItem(
    val name: String,
    val songCount: Int,
    val albumCount: Int,
    val representativeArtworkUri: Uri?
)

/**
 * 画面に出すプレイリスト。アプリ内で作ったもの（isUser）と、`.m3u` / `.m3u8` から読み込んだもの。
 * id は画面の行き先に使う。アプリ内のものは "user:<番号>"、m3u は "m3u:<名前>"。
 */
data class PlaylistItem(
    val name: String,
    val songs: List<MediaItem>,
    val id: String = "m3u:$name",
    val isUser: Boolean = false
)

/** アプリ内で作ったプレイリストの保存形。曲はファイルパス（無い曲は "id:<MediaStore の ID>"）で持つ。 */
data class UserPlaylist(
    val id: String,
    val name: String,
    val songKeys: List<String>
)

/** プレイリストに入れるときの曲のキー。ライブラリを読み直しても同じ曲を指せるよう、ファイルパスを使う。 */
fun playlistKeyOf(song: MediaItem): String =
    song.mediaMetadata.extras?.getString("file_path") ?: "id:${song.mediaId}"

/** 曲が 0 曲のときに画面の雰囲気を見せる架空のデモライブラリ。 */
object DemoLibrary {
    val items: List<MediaItem> by lazy {
        val raw = listOf(
            Triple("天音みらい", "星屑ハートビート", listOf("星屑ハートビート", "放課後テレパシー", "星屑ハートビート (TV size)")),
            Triple("天音みらい", "夢色ステーション", listOf("夢色ステーション", "君と見た流れ星")),
            Triple("Velvet Cathedral", "黒薔薇のレクイエム", listOf("Overture -Requiem-", "黒薔薇のレクイエム", "月蝕のロザリオ", "Silent Cathedral")),
            Triple("Parasol Cafe", "Bonjour, Tokyo", listOf("Bonjour, Tokyo", "日曜日のパルフェ", "Vespa Blue", "恋するメトロ")),
            Triple("白石ユウ", "永遠のプロローグ", listOf("永遠のプロローグ", "冬の約束")),
            Triple("Sugar Drops", "ときめき☆ミラクルデイズ", listOf("ときめき☆ミラクルデイズ", "はじめてのキャンディ")),
            Triple("ミルクティー・パンクス", "放課後スプリンター", listOf("放課後スプリンター", "夏色フェンス", "ラムネと自転車", "屋上ダイアリー")),
            Triple("藍沢エマ", "この想い、届けたくて", listOf("この想い、届けたくて", "電池が切れるまで")),
            Triple("Pixel Wind Sound Team", "Crystal Frontier OST", listOf("Prologue ~Crystal Frontier~", "風の街ルーメン", "決戦 -Battle for the Crystal-", "Ending ~夜明けの空~"))
        )
        var idCounter = 1
        raw.flatMapIndexed { albumIdx, (artist, album, tracks) ->
            tracks.mapIndexed { trackIdx, title ->
                val id = "demo_${idCounter++}"
                val meta = androidx.media3.common.MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .setTrackNumber(trackIdx + 1)
                    .setExtras(androidx.core.os.bundleOf("date_added" to (1_700_000_000L + (raw.size - albumIdx) * 100L - trackIdx)))
                    .build()
                MediaItem.Builder()
                    .setMediaId(id)
                    .setMediaMetadata(meta)
                    .build()
            }
        }
    }

    fun isDemoItem(item: MediaItem): Boolean = item.mediaId.startsWith("demo_")
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val musicController = MusicController(application, viewModelScope)
    private val localMediaRepository = LocalMediaRepository(application)
    private val themeRepository = ThemeRepository(application)
    val settingsRepository = SettingsRepository(application)

    private val _songsState = MutableStateFlow<List<MediaItem>>(emptyList())
    val songsState: StateFlow<List<MediaItem>> = _songsState.asStateFlow()

    private val _accentColor = MutableStateFlow(Color(0xFF81D8D0.toInt()))
    val accentColor: StateFlow<Color> = _accentColor.asStateFlow()

    // 表示言語（未設定なら端末のロケールから決まる）
    private val _language = MutableStateFlow(AppLanguage.resolve(""))
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    // 背景のアルバムアート表示
    private val _backgroundArtEnabled = MutableStateFlow(false)
    val backgroundArtEnabled: StateFlow<Boolean> = _backgroundArtEnabled.asStateFlow()

    private val _backgroundArtIntervalSec = MutableStateFlow(6)
    val backgroundArtIntervalSec: StateFlow<Int> = _backgroundArtIntervalSec.asStateFlow()

    private val _backgroundArtBlur = MutableStateFlow(60)
    val backgroundArtBlur: StateFlow<Int> = _backgroundArtBlur.asStateFlow()

    private val _backgroundArtBrightness = MutableStateFlow(50)
    val backgroundArtBrightness: StateFlow<Int> = _backgroundArtBrightness.asStateFlow()

    // アニメーション
    private val _animationsEnabled = MutableStateFlow(true)
    val animationsEnabled: StateFlow<Boolean> = _animationsEnabled.asStateFlow()

    private val _discRotationEnabled = MutableStateFlow(true)
    val discRotationEnabled: StateFlow<Boolean> = _discRotationEnabled.asStateFlow()

    // アルバムタブの列数
    private val _albumGridColumns = MutableStateFlow(3)
    val albumGridColumns: StateFlow<Int> = _albumGridColumns.asStateFlow()

    // アーティストタブの列数
    private val _artistGridColumns = MutableStateFlow(4)
    val artistGridColumns: StateFlow<Int> = _artistGridColumns.asStateFlow()


    // 専用機向けの設定
    private val _resumeEnabled = MutableStateFlow(true)
    val resumeEnabled: StateFlow<Boolean> = _resumeEnabled.asStateFlow()

    private val _keepScreenOn = MutableStateFlow(false)
    val keepScreenOn: StateFlow<Boolean> = _keepScreenOn.asStateFlow()

    private val _lockScreenPlayer = MutableStateFlow(false)
    val lockScreenPlayer: StateFlow<Boolean> = _lockScreenPlayer.asStateFlow()

    private val _quietModeEnabled = MutableStateFlow(false)
    val quietModeEnabled: StateFlow<Boolean> = _quietModeEnabled.asStateFlow()

    private val _headphonesOnly = MutableStateFlow(false)
    val headphonesOnly: StateFlow<Boolean> = _headphonesOnly.asStateFlow()

    // スリープタイマー（終了時刻 0 = なし）
    private val _sleepTimerEndAt = MutableStateFlow(0L)
    val sleepTimerEndAt: StateFlow<Long> = _sleepTimerEndAt.asStateFlow()

    private val _sleepTimerEndOfTrack = MutableStateFlow(false)
    val sleepTimerEndOfTrack: StateFlow<Boolean> = _sleepTimerEndOfTrack.asStateFlow()

    // start ページのピン留め（"album:<タイトル>" / "artist:<名前>"）
    private val _pinnedItems = MutableStateFlow<List<String>>(emptyList())
    val pinnedItems: StateFlow<List<String>> = _pinnedItems.asStateFlow()

    // music home の状態（alias が有効か、既定のホームか）。OS 側で変わるので画面に戻るたびに取り直す
    private val _homeModeEnabled = MutableStateFlow(false)
    val homeModeEnabled: StateFlow<Boolean> = _homeModeEnabled.asStateFlow()

    private val _isDefaultHome = MutableStateFlow(false)
    val isDefaultHome: StateFlow<Boolean> = _isDefaultHome.asStateFlow()

    // apps ページ
    private val _launchableApps = MutableStateFlow<List<AppEntry>>(emptyList())
    val launchableApps: StateFlow<List<AppEntry>> = _launchableApps.asStateFlow()

    // apps ページで隠したアプリのキー（AppEntry.key）
    private val _hiddenApps = MutableStateFlow<Set<String>>(emptySet())
    val hiddenApps: StateFlow<Set<String>> = _hiddenApps.asStateFlow()

    // 隠しカラー（Xperia では最初から、それ以外は版の表示を 10 回タップで出る）
    private val _secretColorsUnlocked = MutableStateFlow(false)
    val secretColorsUnlocked: StateFlow<Boolean> = _secretColorsUnlocked.asStateFlow()

    // start ページに機種名と Android の版を出すか
    private val _showDeviceInfo = MutableStateFlow(false)
    val showDeviceInfo: StateFlow<Boolean> = _showDeviceInfo.asStateFlow()

    // ミニプレーヤーの CD の大きさ（段の番号）
    private val _miniPlayerDiscSize = MutableStateFlow(MINI_DISC_STANDARD_STEP)
    val miniPlayerDiscSize: StateFlow<Int> = _miniPlayerDiscSize.asStateFlow()

    // 卓上画面の夜の表示
    private val _deskClockNight = MutableStateFlow(false)
    val deskClockNight: StateFlow<Boolean> = _deskClockNight.asStateFlow()

    // 曲が 0 曲のときのデモ表示
    private val _demoModeEnabled = MutableStateFlow(false)
    val demoModeEnabled: StateFlow<Boolean> = _demoModeEnabled.asStateFlow()

    // m3u プレイリスト一覧
    private val _playlists = MutableStateFlow<List<PlaylistItem>>(emptyList())

    // アプリ内で作ったプレイリスト（保存形）
    private val _userPlaylists = MutableStateFlow<List<UserPlaylist>>(emptyList())

    /** 画面に出すプレイリスト。アプリ内で作ったものを先に、m3u を後に並べる。 */
    val playlists: StateFlow<List<PlaylistItem>> = combine(_userPlaylists, _playlists, _songsState) { user, m3u, songs ->
        val byKey = songs.associateBy { playlistKeyOf(it) }
        user.map { p ->
            PlaylistItem(
                name = p.name,
                songs = p.songKeys.mapNotNull { byKey[it] },
                id = "user:${p.id}",
                isUser = true
            )
        } + m3u
    }.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.Eagerly, emptyList())

    /** アプリ内で作ったプレイリストだけ（「プレイリストに追加」の選択肢） */
    val userPlaylists: StateFlow<List<UserPlaylist>> = _userPlaylists.asStateFlow()

    /** 実ファイルが 0 曲で、かつデモ表示がオンなら true */
    val isShowingDemo: StateFlow<Boolean> = combine(_songsState, _demoModeEnabled) { songs, demo ->
        songs.isEmpty() && demo
    }.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.Eagerly, false)

    private val effectiveSongs: StateFlow<List<MediaItem>> = combine(_songsState, _demoModeEnabled) { songs, demo ->
        if (songs.isEmpty() && demo) DemoLibrary.items else songs
    }.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.Eagerly, emptyList())

    // 画面への合図（値が変わるたびに 1 回動く）
    private val _goHomeRequests = MutableStateFlow(0)
    val goHomeRequests: StateFlow<Int> = _goHomeRequests.asStateFlow()

    private val _openPlayerRequests = MutableStateFlow(0)
    val openPlayerRequests: StateFlow<Int> = _openPlayerRequests.asStateFlow()

    // ソート設定の公開State
    private val _songsSortCriteria = MutableStateFlow("TITLE")
    val songsSortCriteria: StateFlow<String> = _songsSortCriteria.asStateFlow()

    private val _songsSortAscending = MutableStateFlow(true)
    val songsSortAscending: StateFlow<Boolean> = _songsSortAscending.asStateFlow()

    // スキャン設定の公開State
    private val _hideShortAudio = MutableStateFlow(true)
    val hideShortAudio: StateFlow<Boolean> = _hideShortAudio.asStateFlow()

    private val _selectedScanFolders = MutableStateFlow<Set<String>?>(null)
    val selectedScanFolders: StateFlow<Set<String>?> = _selectedScanFolders.asStateFlow()

    // 利用可能なフォルダ一覧（デバイスから自動検出された絶対パス）
    private val _availableFolders = MutableStateFlow<List<String>>(emptyList())
    val availableFolders: StateFlow<List<String>> = _availableFolders.asStateFlow()

    // Equalizer State
    private val _isEqEnabled = MutableStateFlow(false)
    val isEqEnabled: StateFlow<Boolean> = _isEqEnabled.asStateFlow()

    private val _eqPreset = MutableStateFlow(0)
    val eqPreset: StateFlow<Int> = _eqPreset.asStateFlow()

    private val _eqCustomBandLevels = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val eqCustomBandLevels: StateFlow<Map<Int, Int>> = _eqCustomBandLevels.asStateFlow()

    private val _eqBandCount = MutableStateFlow(0)
    val eqBandCount: StateFlow<Int> = _eqBandCount.asStateFlow()

    private val _eqCenterFreqs = MutableStateFlow<List<Int>>(emptyList())
    val eqCenterFreqs: StateFlow<List<Int>> = _eqCenterFreqs.asStateFlow()

    // ソート済みの楽曲リストを公開
    val sortedSongs: StateFlow<List<MediaItem>> = combine(
        effectiveSongs,
        _songsSortCriteria,
        _songsSortAscending
    ) { songs, criteria, ascending ->
        val sorted = when (criteria) {
            "DATE_ADDED" -> {
                songs.sortedBy { it.mediaMetadata.extras?.getLong("date_added") ?: 0L }
            }
            else -> {
                songs.sortedBy { it.mediaMetadata.title?.toString()?.lowercase() ?: "" }
            }
        }
        if (ascending) sorted else sorted.reversed()
    }.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyList())

    // アーティスト一覧。写真は端末内のアルバムアートを使う（Web からは取らない）
    val artists: StateFlow<List<ArtistItem>> = effectiveSongs.map { songs ->
        val grouped = songs.groupBy {
            it.mediaMetadata.artist?.toString()?.takeIf { s -> s.isNotBlank() } ?: "Unknown Artist"
        }
        val list = grouped.map { (artistName, artistSongs) ->
            val albumCount = artistSongs.mapNotNull { it.mediaMetadata.albumTitle?.toString()?.takeIf { s -> s.isNotBlank() } }.distinct().size.coerceAtLeast(1)
            val repArtwork = artistSongs.firstNotNullOfOrNull { it.mediaMetadata.artworkUri }
            ArtistItem(
                name = artistName,
                songCount = artistSongs.size,
                albumCount = albumCount,
                representativeArtworkUri = repArtwork
            )
        }.sortedBy { it.name.lowercase() }

        list
    }.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.Eagerly, emptyList())

    // 権限と再読み込みの状態。init の中の collect から読むので、init より前に置く。
    // 後ろに置いていたときは、設定が init の途中で届くと null を読んで起動時に落ちた（VFD 200、2026-11-12）
    private val _permissionGranted = MutableStateFlow(false)
    val permissionGranted: StateFlow<Boolean> = _permissionGranted.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    init {
        // イコライザーのバンド情報（本数・中心周波数）を先に用意する。
        // これが無いと EqualizerScreen のスライダーが一本も描画されない。
        loadEqMetadata()

        viewModelScope.launch {
            themeRepository.getAccentColorHex().collect { hex ->
                _accentColor.value = Color(android.graphics.Color.parseColor(hex))
            }
        }

        // 表示言語の読み込み
        viewModelScope.launch {
            settingsRepository.getLanguage().collect { _language.value = AppLanguage.resolve(it) }
        }

        // 背景アート設定の読み込み
        viewModelScope.launch {
            settingsRepository.getBackgroundArtEnabled().collect { _backgroundArtEnabled.value = it }
        }
        viewModelScope.launch {
            settingsRepository.getBackgroundArtIntervalSec().collect { _backgroundArtIntervalSec.value = it }
        }
        viewModelScope.launch {
            settingsRepository.getBackgroundArtBlur().collect { _backgroundArtBlur.value = it }
        }
        viewModelScope.launch {
            settingsRepository.getBackgroundArtBrightness().collect { _backgroundArtBrightness.value = it }
        }
        viewModelScope.launch {
            settingsRepository.getAnimationsEnabled().collect { _animationsEnabled.value = it }
        }
        viewModelScope.launch {
            settingsRepository.getDiscRotationEnabled().collect { _discRotationEnabled.value = it }
        }
        viewModelScope.launch {
            settingsRepository.getAlbumGridColumns().collect { _albumGridColumns.value = it }
        }
        viewModelScope.launch {
            settingsRepository.getArtistGridColumns().collect { _artistGridColumns.value = it }
        }

        // 専用機向け設定の読み込み
        viewModelScope.launch { settingsRepository.getResumeEnabled().collect { _resumeEnabled.value = it } }
        viewModelScope.launch { settingsRepository.getKeepScreenOn().collect { _keepScreenOn.value = it } }
        viewModelScope.launch { settingsRepository.getLockScreenPlayer().collect { _lockScreenPlayer.value = it } }
        viewModelScope.launch { settingsRepository.getQuietModeEnabled().collect { _quietModeEnabled.value = it } }
        viewModelScope.launch { settingsRepository.getHeadphonesOnly().collect { _headphonesOnly.value = it } }
        viewModelScope.launch { settingsRepository.getSleepTimerEndAt().collect { _sleepTimerEndAt.value = it } }
        viewModelScope.launch { settingsRepository.getSleepTimerEndOfTrack().collect { _sleepTimerEndOfTrack.value = it } }
        viewModelScope.launch { settingsRepository.getPinnedItems().collect { _pinnedItems.value = it } }
        viewModelScope.launch { settingsRepository.getHiddenApps().collect { _hiddenApps.value = it } }
        viewModelScope.launch { settingsRepository.getSecretColorsUnlocked().collect { _secretColorsUnlocked.value = it } }
        viewModelScope.launch { settingsRepository.getShowDeviceInfo().collect { _showDeviceInfo.value = it } }
        viewModelScope.launch { settingsRepository.getMiniPlayerDiscSize().collect { _miniPlayerDiscSize.value = it } }
        viewModelScope.launch { settingsRepository.getDeskClockNight().collect { _deskClockNight.value = it } }
        viewModelScope.launch { settingsRepository.getDemoModeEnabled().collect { _demoModeEnabled.value = it } }
        viewModelScope.launch {
            settingsRepository.getUserPlaylistsJson().collect { _userPlaylists.value = parseUserPlaylists(it) }
        }
        refreshSystemState()

        // ソート設定の読み込み
        viewModelScope.launch {
            settingsRepository.getSongsSortCriteria().collect { _songsSortCriteria.value = it }
        }
        viewModelScope.launch {
            settingsRepository.getSongsSortAscending().collect { _songsSortAscending.value = it }
        }

        // イコライザー設定の読み込み
        viewModelScope.launch {
            settingsRepository.isEqEnabled().collect { _isEqEnabled.value = it }
        }
        viewModelScope.launch {
            settingsRepository.getEqPreset().collect { _eqPreset.value = it }
        }
        viewModelScope.launch {
            settingsRepository.getEqCustomBandLevels().collect { jsonStr ->
                _eqCustomBandLevels.value = parseBandLevelsJson(jsonStr)
            }
        }

        // スキャン設定を監視し、変更時に自動リロード
        viewModelScope.launch {
            combine(
                settingsRepository.getHideShortAudio(),
                settingsRepository.getSelectedScanFolders()
            ) { hideShort, folders ->
                _hideShortAudio.value = hideShort
                _selectedScanFolders.value = folders
                Pair(hideShort, folders)
            }.collect { (hideShort, folders) ->
                if (_permissionGranted.value) {
                    reloadSongs(hideShort, folders)
                }
            }
        }
    }

    fun saveAccentColor(color: Color) {
        viewModelScope.launch {
            val hex = "#%08X".format(color.toArgb())
            themeRepository.saveAccentColorHex(hex)
        }
    }

    fun saveBackgroundArtEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.saveBackgroundArtEnabled(enabled)
        }
    }

    fun saveBackgroundArtIntervalSec(seconds: Int) {
        viewModelScope.launch {
            settingsRepository.saveBackgroundArtIntervalSec(seconds)
        }
    }

    fun saveBackgroundArtBlur(value: Int) {
        viewModelScope.launch {
            settingsRepository.saveBackgroundArtBlur(value)
        }
    }

    fun saveBackgroundArtBrightness(value: Int) {
        viewModelScope.launch {
            settingsRepository.saveBackgroundArtBrightness(value)
        }
    }

    fun saveAlbumGridColumns(columns: Int) {
        viewModelScope.launch {
            settingsRepository.saveAlbumGridColumns(columns)
        }
    }

    fun saveArtistGridColumns(columns: Int) {
        viewModelScope.launch {
            settingsRepository.saveArtistGridColumns(columns)
        }
    }

    fun saveAnimationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.saveAnimationsEnabled(enabled)
        }
    }

    fun saveDiscRotationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.saveDiscRotationEnabled(enabled)
        }
    }

    fun saveLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.saveLanguage(language.code)
        }
    }

    fun setSongsSortCriteria(criteria: String) {
        viewModelScope.launch {
            settingsRepository.saveSongsSortCriteria(criteria)
            // スマート配慮: 追加日順が選ばれたら、最新が上に来るように降順に自動設定
            if (criteria == "DATE_ADDED") {
                settingsRepository.saveSongsSortAscending(false)
            }
        }
    }

    fun toggleSongsSortAscending() {
        viewModelScope.launch {
            settingsRepository.saveSongsSortAscending(!_songsSortAscending.value)
        }
    }

    fun saveHideShortAudio(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.saveHideShortAudio(enabled)
        }
    }

    fun toggleScanFolder(folderPath: String) {
        viewModelScope.launch {
            val current = _selectedScanFolders.value
            val next = if (current == null) {
                // 全ON状態（null）から一つ消すため、現在の検出ディレクトリから対象を除外して保存
                _availableFolders.value.toMutableSet().apply { remove(folderPath) }
            } else {
                current.toMutableSet().apply {
                    if (contains(folderPath)) remove(folderPath) else add(folderPath)
                }
            }
            settingsRepository.saveSelectedScanFolders(next)
        }
    }

    fun saveEqEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.saveEqEnabled(enabled)
        }
    }

    fun saveEqPreset(preset: Int) {
        viewModelScope.launch {
            settingsRepository.saveEqPreset(preset)
        }
    }

    fun updateEqBandLevel(band: Int, level: Int) {
        viewModelScope.launch {
            val current = _eqCustomBandLevels.value.toMutableMap()
            current[band] = level
            _eqCustomBandLevels.value = current
            // プリセットをCustom(-1)に自動変更
            settingsRepository.saveEqPreset(-1)
            settingsRepository.saveEqCustomBandLevels(serializeBandLevelsJson(current))
        }
    }

    private fun loadEqMetadata() {
        try {
            // セッションID 0 でテンポラリなEQを作成しメタデータだけ取得。
            // API 28 以降この使い方は非推奨で、端末によっては例外になるため必ずフォールバックする。
            val eq = Equalizer(0, 0)
            val bandCount = eq.numberOfBands.toInt()
            val freqs = mutableListOf<Int>()
            for (i in 0 until bandCount) {
                // getCenterFreq() はミリヘルツを返すのでヘルツに直す（UIの表示は Hz 前提）
                freqs.add(eq.getCenterFreq(i.toShort()) / 1000)
            }
            eq.release()

            if (bandCount > 0) {
                _eqBandCount.value = bandCount
                _eqCenterFreqs.value = freqs
            } else {
                applyFallbackEqMetadata()
            }
        } catch (e: Exception) {
            Log.e("MainViewModel", "Failed to load EQ metadata", e)
            applyFallbackEqMetadata()
        }
    }

    /** EQのメタデータが取れない端末向けの標準的な5バンド構成（Hz） */
    private fun applyFallbackEqMetadata() {
        val fallbackFreqs = listOf(60, 230, 910, 3600, 14000)
        _eqBandCount.value = fallbackFreqs.size
        _eqCenterFreqs.value = fallbackFreqs
    }

    private fun parseBandLevelsJson(jsonStr: String): Map<Int, Int> {
        if (jsonStr.isEmpty()) return emptyMap()
        return try {
            val json = JSONObject(jsonStr)
            val map = mutableMapOf<Int, Int>()
            json.keys().forEach { key ->
                map[key.toInt()] = json.getInt(key)
            }
            map
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun serializeBandLevelsJson(map: Map<Int, Int>): String {
        return try {
            val json = JSONObject()
            map.forEach { (k, v) -> json.put(k.toString(), v) }
            json.toString()
        } catch (e: Exception) {
            ""
        }
    }

    fun onPermissionResult(granted: Boolean) {
        _permissionGranted.value = granted
        if (granted) {
            loadSongs()
            loadAvailableFolders()
        }
    }

    private fun loadSongs() {
        viewModelScope.launch {
            reloadSongs(_hideShortAudio.value, _selectedScanFolders.value)
        }
    }

    private fun loadAvailableFolders() {
        viewModelScope.launch {
            _availableFolders.value = localMediaRepository.getAvailableAudioFolders()
        }
    }

    // --- 手動再読み込み ---

    /** 設定画面から端末内の音楽ファイルを再スキャンする。 */
    fun reloadLibrary() {
        if (!_permissionGranted.value || _isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            try {
                _availableFolders.value = localMediaRepository.getAvailableAudioFolders()
                reloadSongs(_hideShortAudio.value, _selectedScanFolders.value)
            } finally {
                _isScanning.value = false
            }
        }
    }

    // --- 専用機向けの設定 ---

    fun saveResumeEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.saveResumeEnabled(enabled) }
    }

    fun saveKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.saveKeepScreenOn(enabled) }
    }

    fun saveLockScreenPlayer(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.saveLockScreenPlayer(enabled) }
    }

    fun saveHeadphonesOnly(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.saveHeadphonesOnly(enabled) }
    }

    /**
     * quiet mode を切り替える。オンにするには通知ポリシーへのアクセス権が要る。
     * @return 権限が無くてオンにできなかったら false
     */
    fun setQuietMode(enabled: Boolean): Boolean {
        val context = getApplication<Application>()
        if (enabled) {
            if (_quietModeEnabled.value) return true
            if (!QuietMode.hasAccess(context)) return false
            val saved = QuietMode.mute(context)
            viewModelScope.launch { settingsRepository.saveQuietMode(true, saved) }
        } else {
            if (!_quietModeEnabled.value) return true
            viewModelScope.launch {
                QuietMode.restore(context, settingsRepository.getQuietModeSavedVolumes().first())
                settingsRepository.saveQuietMode(false, "")
            }
        }
        return true
    }

    /** スリープタイマー（分）。0 で解除。 */
    fun setSleepTimerMinutes(minutes: Int) {
        val endAt = if (minutes > 0) System.currentTimeMillis() + minutes * 60_000L else 0L
        viewModelScope.launch { settingsRepository.saveSleepTimer(endAt, false) }
    }

    fun setSleepTimerEndOfTrack() {
        viewModelScope.launch { settingsRepository.saveSleepTimer(0L, true) }
    }

    /** start ページへのピン留めを切り替える。@return ピン留めした結果なら true */
    fun togglePinned(key: String): Boolean {
        val pinned = key !in _pinnedItems.value
        val next = if (pinned) _pinnedItems.value + key else _pinnedItems.value - key
        savePinned(next)
        return pinned
    }

    /** ピン留めした項目を、並びの中で [delta] だけ動かす（-1 で前へ、+1 で後ろへ）。 */
    fun movePinned(key: String, delta: Int) {
        val list = _pinnedItems.value.toMutableList()
        val from = list.indexOf(key)
        val to = from + delta
        if (from < 0 || to !in list.indices) return
        list.add(to, list.removeAt(from))
        savePinned(list)
    }

    private fun savePinned(items: List<String>) {
        _pinnedItems.value = items
        viewModelScope.launch { settingsRepository.savePinnedItems(items) }
    }

    // ---- アプリ内のプレイリスト ----

    /** 新しいプレイリストを作り、[songs] を入れる。@return 作ったプレイリストの id（"user:…"） */
    fun createPlaylist(name: String, songs: List<MediaItem>): String {
        val id = System.currentTimeMillis().toString(36)
        val keys = songs.filterNot { DemoLibrary.isDemoItem(it) }.map { playlistKeyOf(it) }.distinct()
        saveUserPlaylists(_userPlaylists.value + UserPlaylist(id, name.trim(), keys))
        return "user:$id"
    }

    /** [playlistId] のプレイリストに [songs] を足す。すでに入っている曲は足さない。@return 足した曲数 */
    fun addToPlaylist(playlistId: String, songs: List<MediaItem>): Int {
        var added = 0
        updateUserPlaylist(playlistId) { p ->
            val newKeys = songs.filterNot { DemoLibrary.isDemoItem(it) }
                .map { playlistKeyOf(it) }
                .distinct()
                .filterNot { it in p.songKeys }
            added = newKeys.size
            p.copy(songKeys = p.songKeys + newKeys)
        }
        return added
    }

    /** 曲を外す。画面の並びは見つからない曲を飛ばしているので、番号ではなく曲のキーで探す（同じ曲は 2 度入らない）。 */
    fun removeFromPlaylist(playlistId: String, song: MediaItem) {
        val key = playlistKeyOf(song)
        updateUserPlaylist(playlistId) { p -> p.copy(songKeys = p.songKeys - key) }
    }

    /** 曲を並びの中で [delta] だけ動かす（-1 で前へ、+1 で後ろへ）。 */
    fun moveInPlaylist(playlistId: String, song: MediaItem, delta: Int) {
        val key = playlistKeyOf(song)
        updateUserPlaylist(playlistId) { p ->
            val list = p.songKeys.toMutableList()
            val from = list.indexOf(key)
            val to = from + delta
            if (from < 0 || to !in list.indices) return@updateUserPlaylist p
            list.add(to, list.removeAt(from))
            p.copy(songKeys = list)
        }
    }

    fun renamePlaylist(playlistId: String, name: String) {
        if (name.isBlank()) return
        updateUserPlaylist(playlistId) { it.copy(name = name.trim()) }
    }

    fun deletePlaylist(playlistId: String) {
        val id = playlistId.removePrefix("user:")
        saveUserPlaylists(_userPlaylists.value.filterNot { it.id == id })
        // start にピン留めしていたら外す
        val pinKey = "playlist:$playlistId"
        if (pinKey in _pinnedItems.value) savePinned(_pinnedItems.value - pinKey)
    }

    private fun updateUserPlaylist(playlistId: String, change: (UserPlaylist) -> UserPlaylist) {
        val id = playlistId.removePrefix("user:")
        saveUserPlaylists(_userPlaylists.value.map { if (it.id == id) change(it) else it })
    }

    private fun saveUserPlaylists(list: List<UserPlaylist>) {
        _userPlaylists.value = list
        val json = org.json.JSONArray().apply {
            list.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("songs", org.json.JSONArray(p.songKeys))
                })
            }
        }.toString()
        viewModelScope.launch { settingsRepository.saveUserPlaylistsJson(json) }
    }

    private fun parseUserPlaylists(json: String): List<UserPlaylist> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val array = org.json.JSONArray(json)
            (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                val songs = o.optJSONArray("songs")
                UserPlaylist(
                    id = o.getString("id"),
                    name = o.optString("name"),
                    songKeys = if (songs == null) emptyList() else (0 until songs.length()).map { songs.getString(it) }
                )
            }
        }.getOrElse {
            Log.w("MainViewModel", "user playlists could not be read", it)
            emptyList()
        }
    }

    /** OS 側で変わる状態（ホームの設定・quiet mode の外部解除）を取り直す。画面に戻るたびに呼ぶ。 */
    fun refreshSystemState() {
        val context = getApplication<Application>()
        _homeModeEnabled.value = MusicHome.isEnabled(context)
        _isDefaultHome.value = MusicHome.isDefaultHome(context)
        // Pixel 等で本体側の設定や音量キーで着信音が戻されていたら、quiet mode のスイッチもオフに揃える（B8 対策）
        if (_quietModeEnabled.value && (!QuietMode.hasAccess(context) || QuietMode.isExternallyUnmuted(context))) {
            _quietModeEnabled.value = false
            viewModelScope.launch { settingsRepository.saveQuietMode(false, "") }
        }
    }

    fun saveShowDeviceInfo(enabled: Boolean) {
        _showDeviceInfo.value = enabled
        viewModelScope.launch { settingsRepository.saveShowDeviceInfo(enabled) }
    }

    fun saveMiniPlayerDiscSize(step: Int) {
        _miniPlayerDiscSize.value = step
        viewModelScope.launch { settingsRepository.saveMiniPlayerDiscSize(step) }
    }

    fun saveDeskClockNight(night: Boolean) {
        _deskClockNight.value = night
        viewModelScope.launch { settingsRepository.saveDeskClockNight(night) }
    }

    fun setDemoModeEnabled(enabled: Boolean) {
        _demoModeEnabled.value = enabled
        viewModelScope.launch { settingsRepository.saveDemoModeEnabled(enabled) }
    }

    fun setHomeModeEnabled(enabled: Boolean) {
        MusicHome.setEnabled(getApplication(), enabled)
        refreshSystemState()
    }

    /** 起動できるアプリの一覧を読み込む（自分は除く）。 */
    fun loadLaunchableApps() {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val pm = context.packageManager
            val apps = withContext(Dispatchers.IO) {
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                pm.queryIntentActivities(intent, 0)
                    .filter { it.activityInfo.packageName != context.packageName }
                    .map { info ->
                        AppEntry(
                            label = info.loadLabel(pm).toString(),
                            packageName = info.activityInfo.packageName,
                            className = info.activityInfo.name,
                            icon = runCatching { info.loadIcon(pm) }.getOrNull()
                        )
                    }
                    .sortedBy { it.label.lowercase() }
            }
            _launchableApps.value = apps
        }
    }

    fun unlockSecretColors() {
        _secretColorsUnlocked.value = true
        viewModelScope.launch { settingsRepository.saveSecretColorsUnlocked(true) }
    }

    /** apps ページでアプリを隠す／戻す。 */
    fun setAppHidden(app: AppEntry, hidden: Boolean) {
        val next = if (hidden) _hiddenApps.value + app.key else _hiddenApps.value - app.key
        _hiddenApps.value = next
        viewModelScope.launch { settingsRepository.saveHiddenApps(next) }
    }

    fun requestGoHome() {
        _goHomeRequests.value++
    }

    fun requestOpenPlayer() {
        _openPlayerRequests.value++
    }

    /** イコライザーをプリセットNormal・全バンド0dBに戻す。 */
    fun resetEqualizer() {
        viewModelScope.launch {
            _eqCustomBandLevels.value = emptyMap()
            settingsRepository.saveEqCustomBandLevels("")
            settingsRepository.saveEqPreset(0)
        }
    }

    private suspend fun reloadSongs(hideShortAudio: Boolean, selectedFolders: Set<String>?) {
        val minDuration = if (hideShortAudio) LocalMediaRepository.MIN_DURATION_MS else 0L
        
        val songs = when {
            selectedFolders == null -> {
                // 初回起動時（未設定）: 全フォルダ対象
                localMediaRepository.getAudioFiles(emptyList(), minDuration)
            }
            selectedFolders.isEmpty() -> {
                // 明示的に全解除された場合
                emptyList()
            }
            else -> {
                // 選択されたフォルダのみ
                localMediaRepository.getAudioFiles(selectedFolders.toList(), minDuration)
            }
        }
        _songsState.value = songs
        if (songs.isNotEmpty() && _demoModeEnabled.value) {
            _demoModeEnabled.value = false
            settingsRepository.saveDemoModeEnabled(false)
        }
        _playlists.value = localMediaRepository.getM3uPlaylists(songs).map { (name, list) ->
            PlaylistItem(name, list)
        }
    }

    fun playSong(item: MediaItem) {
        if (DemoLibrary.isDemoItem(item)) return
        val currentSongs = _songsState.value
        val index = currentSongs.indexOf(item).takeIf { it >= 0 } ?: 0
        musicController.setMediaItemsAndPlay(currentSongs, index)
    }

    fun playSongInList(song: MediaItem, playlist: List<MediaItem>) {
        if (DemoLibrary.isDemoItem(song)) return
        val realPlaylist = playlist.filterNot { DemoLibrary.isDemoItem(it) }
        val index = realPlaylist.indexOfFirst { it.mediaId == song.mediaId }
        if (index < 0) return
        musicController.setMediaItemsAndPlay(realPlaylist, index)
    }

    fun playAll(playlist: List<MediaItem>, shuffle: Boolean = false) {
        val realPlaylist = playlist.filterNot { DemoLibrary.isDemoItem(it) }
        if (realPlaylist.isEmpty()) return
        val list = if (shuffle) realPlaylist.shuffled() else realPlaylist
        musicController.setMediaItemsAndPlay(list, 0)
    }

    override fun onCleared() {
        super.onCleared()
        musicController.release()
    }
}
