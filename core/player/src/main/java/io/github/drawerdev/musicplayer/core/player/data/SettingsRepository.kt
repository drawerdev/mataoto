package io.github.drawerdev.musicplayer.core.player.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.themeDataStore by preferencesDataStore(name = "theme_settings")

/**
 * 設定の永続化を担当するRepository。
 */
class SettingsRepository(private val context: Context) {

    companion object {
        val HIDE_SHORT_AUDIO_KEY = booleanPreferencesKey("hide_short_audio")
        val SELECTED_SCAN_FOLDERS_KEY = stringSetPreferencesKey("selected_scan_folders")
        val SONGS_SORT_CRITERIA_KEY = androidx.datastore.preferences.core.stringPreferencesKey("songs_sort_criteria")
        val SONGS_SORT_ASCENDING_KEY = androidx.datastore.preferences.core.booleanPreferencesKey("songs_sort_ascending")
        
        // Equalizer settings
        val IS_EQ_ENABLED_KEY = booleanPreferencesKey("is_eq_enabled")
        val EQ_PRESET_KEY = androidx.datastore.preferences.core.intPreferencesKey("eq_preset")
        val EQ_CUSTOM_BAND_LEVELS_KEY = androidx.datastore.preferences.core.stringPreferencesKey("eq_custom_band_levels")

        // 表示言語
        val LANGUAGE_KEY = androidx.datastore.preferences.core.stringPreferencesKey("app_language")

        // 背景のアルバムアート表示
        val BACKGROUND_ART_KEY = booleanPreferencesKey("background_album_art")
        val BACKGROUND_ART_INTERVAL_KEY = androidx.datastore.preferences.core.intPreferencesKey("background_art_interval_sec")
        val BACKGROUND_ART_BLUR_KEY = androidx.datastore.preferences.core.intPreferencesKey("background_art_blur")
        val BACKGROUND_ART_BRIGHTNESS_KEY = androidx.datastore.preferences.core.intPreferencesKey("background_art_brightness")

        // アニメーション
        val ANIMATIONS_KEY = booleanPreferencesKey("animations_enabled")
        val DISC_ROTATION_KEY = booleanPreferencesKey("disc_rotation_enabled")

        // アルバムタブの列数
        val ALBUM_GRID_COLUMNS_KEY = androidx.datastore.preferences.core.intPreferencesKey("album_grid_columns")

        // アーティストタブの列数
        val ARTIST_GRID_COLUMNS_KEY = androidx.datastore.preferences.core.intPreferencesKey("artist_grid_columns")

        // 前回の続きから再生
        val RESUME_ENABLED_KEY = booleanPreferencesKey("resume_enabled")
        val RESUME_QUEUE_IDS_KEY = androidx.datastore.preferences.core.stringPreferencesKey("resume_queue_ids")
        val RESUME_INDEX_KEY = androidx.datastore.preferences.core.intPreferencesKey("resume_index")
        val RESUME_POSITION_KEY = androidx.datastore.preferences.core.longPreferencesKey("resume_position_ms")

        // スリープタイマー（終了時刻のエポックミリ秒。0 = 無効）
        val SLEEP_TIMER_END_AT_KEY = androidx.datastore.preferences.core.longPreferencesKey("sleep_timer_end_at")
        val SLEEP_TIMER_END_OF_TRACK_KEY = booleanPreferencesKey("sleep_timer_end_of_track")

        // 専用機向けの振る舞い
        val KEEP_SCREEN_ON_KEY = booleanPreferencesKey("keep_screen_on")
        val LOCK_SCREEN_PLAYER_KEY = booleanPreferencesKey("lock_screen_player")
        val QUIET_MODE_ENABLED_KEY = booleanPreferencesKey("quiet_mode_enabled")
        val QUIET_MODE_SAVED_VOLUMES_KEY = androidx.datastore.preferences.core.stringPreferencesKey("quiet_mode_saved_volumes")
        val HEADPHONES_ONLY_KEY = booleanPreferencesKey("headphones_only")

        // start ページにピン留めした項目（"album:<タイトル>" / "artist:<名前>"）
        val PINNED_ITEMS_KEY = stringSetPreferencesKey("pinned_items")
        // 上の項目の並び順（改行区切り）。Set は順番を持たないので別に持つ
        val PINNED_ORDER_KEY = androidx.datastore.preferences.core.stringPreferencesKey("pinned_order")

        // apps ページで隠したアプリ（"<パッケージ名>/<クラス名>"）
        val HIDDEN_APPS_KEY = stringSetPreferencesKey("hidden_apps")

        // 隠しカラーを版の表示の 10 回タップで出したか（Xperia では最初から出るので使わない）
        val SECRET_COLORS_UNLOCKED_KEY = booleanPreferencesKey("secret_colors_unlocked")

        // start ページに機種名と Android の版を出すか
        val SHOW_DEVICE_INFO_KEY = booleanPreferencesKey("show_device_info")

        // 曲が 0 曲のときにデモの画面を表示しているか
        val DEMO_MODE_KEY = booleanPreferencesKey("demo_mode_enabled")

        // ミニプレーヤーの CD の大きさ（段の番号 0=小 1=標準 2=大 3=特大）
        val MINI_PLAYER_DISC_SIZE_KEY = androidx.datastore.preferences.core.intPreferencesKey("mini_player_disc_size")

        // 卓上画面を夜の表示にしているか
        val DESK_CLOCK_NIGHT_KEY = booleanPreferencesKey("desk_clock_night")

        // アプリ内で作ったプレイリスト（JSON）
        val USER_PLAYLISTS_KEY = androidx.datastore.preferences.core.stringPreferencesKey("user_playlists")

        // アーティスト画像を Web（Deezer）から取得するか
        val ARTIST_IMAGES_ONLINE_KEY = booleanPreferencesKey("artist_images_online")
    }

    private fun <T> read(key: androidx.datastore.preferences.core.Preferences.Key<T>, default: T): Flow<T> =
        context.themeDataStore.data.map { prefs -> prefs[key] ?: default }

    private suspend fun <T> write(key: androidx.datastore.preferences.core.Preferences.Key<T>, value: T) {
        context.themeDataStore.edit { prefs -> prefs[key] = value }
    }

    /**
     * アプリ内で作ったプレイリスト。JSON の配列で、1 つが {"id","name","songs":[曲のファイルパス…]}。
     * 中身の読み書きは :app の側で行う（ここは文字列を出し入れするだけ）。
     */
    fun getUserPlaylistsJson(): Flow<String> = read(USER_PLAYLISTS_KEY, "")
    suspend fun saveUserPlaylistsJson(json: String) = write(USER_PLAYLISTS_KEY, json)

    /** 前回の続きから再生するか（デフォルト: true） */
    fun getResumeEnabled(): Flow<Boolean> = read(RESUME_ENABLED_KEY, true)
    suspend fun saveResumeEnabled(enabled: Boolean) = write(RESUME_ENABLED_KEY, enabled)

    /** 保存済みの再生キュー（MediaStore の ID をカンマ区切り） */
    fun getResumeQueueIds(): Flow<String> = read(RESUME_QUEUE_IDS_KEY, "")
    suspend fun saveResumeQueueIds(ids: String) = write(RESUME_QUEUE_IDS_KEY, ids)

    fun getResumeIndex(): Flow<Int> = read(RESUME_INDEX_KEY, 0)
    fun getResumePositionMs(): Flow<Long> = read(RESUME_POSITION_KEY, 0L)

    suspend fun saveResumePoint(index: Int, positionMs: Long) {
        context.themeDataStore.edit { prefs ->
            prefs[RESUME_INDEX_KEY] = index
            prefs[RESUME_POSITION_KEY] = positionMs
        }
    }

    /** スリープタイマーの終了時刻（0 = 無効） */
    fun getSleepTimerEndAt(): Flow<Long> = read(SLEEP_TIMER_END_AT_KEY, 0L)
    fun getSleepTimerEndOfTrack(): Flow<Boolean> = read(SLEEP_TIMER_END_OF_TRACK_KEY, false)

    /** タイマーを設定する。endAt と「曲の終わり」は同時には使わない。 */
    suspend fun saveSleepTimer(endAt: Long, endOfTrack: Boolean) {
        context.themeDataStore.edit { prefs ->
            prefs[SLEEP_TIMER_END_AT_KEY] = endAt
            prefs[SLEEP_TIMER_END_OF_TRACK_KEY] = endOfTrack
        }
    }

    /** 再生画面で画面をつけたままにするか（デフォルト: false） */
    fun getKeepScreenOn(): Flow<Boolean> = read(KEEP_SCREEN_ON_KEY, false)
    suspend fun saveKeepScreenOn(enabled: Boolean) = write(KEEP_SCREEN_ON_KEY, enabled)

    /** ロック画面の上に再生画面を出すか（デフォルト: false） */
    fun getLockScreenPlayer(): Flow<Boolean> = read(LOCK_SCREEN_PLAYER_KEY, false)
    suspend fun saveLockScreenPlayer(enabled: Boolean) = write(LOCK_SCREEN_PLAYER_KEY, enabled)

    /** quiet mode の状態と、オンにする前の音量（復元用） */
    fun getQuietModeEnabled(): Flow<Boolean> = read(QUIET_MODE_ENABLED_KEY, false)
    fun getQuietModeSavedVolumes(): Flow<String> = read(QUIET_MODE_SAVED_VOLUMES_KEY, "")

    suspend fun saveQuietMode(enabled: Boolean, savedVolumes: String) {
        context.themeDataStore.edit { prefs ->
            prefs[QUIET_MODE_ENABLED_KEY] = enabled
            prefs[QUIET_MODE_SAVED_VOLUMES_KEY] = savedVolumes
        }
    }

    /** 外部出力が無いときは再生しないか（デフォルト: false） */
    fun getHeadphonesOnly(): Flow<Boolean> = read(HEADPHONES_ONLY_KEY, false)
    suspend fun saveHeadphonesOnly(enabled: Boolean) = write(HEADPHONES_ONLY_KEY, enabled)

    /**
     * start ページにピン留めした項目を、並び順どおりに返す。
     * 並び順を持つ前に留めた項目（順番の記録に無いもの）は、名前順で末尾に付ける。
     */
    fun getPinnedItems(): Flow<List<String>> = context.themeDataStore.data.map { prefs ->
        val items = prefs[PINNED_ITEMS_KEY] ?: emptySet()
        val order = prefs[PINNED_ORDER_KEY].orEmpty().split('\n').filter { it in items }.distinct()
        order + (items - order.toSet()).sorted()
    }

    fun getSecretColorsUnlocked(): Flow<Boolean> = read(SECRET_COLORS_UNLOCKED_KEY, false)
    suspend fun saveSecretColorsUnlocked(unlocked: Boolean) = write(SECRET_COLORS_UNLOCKED_KEY, unlocked)

    /** start ページに機種名と Android の版を出すか（デフォルト: false） */
    fun getShowDeviceInfo(): Flow<Boolean> = read(SHOW_DEVICE_INFO_KEY, false)
    suspend fun saveShowDeviceInfo(enabled: Boolean) = write(SHOW_DEVICE_INFO_KEY, enabled)

    /** ミニプレーヤーの CD の大きさ。段の番号 0=小 1=標準 2=大（デフォルト: 1）。3 以上（以前の特大）は大にする */
    fun getMiniPlayerDiscSize(): Flow<Int> = read(MINI_PLAYER_DISC_SIZE_KEY, 1).map { it.coerceAtMost(2) }
    suspend fun saveMiniPlayerDiscSize(step: Int) = write(MINI_PLAYER_DISC_SIZE_KEY, step)

    /** 卓上画面の夜の表示（デフォルト: false） */
    fun getDeskClockNight(): Flow<Boolean> = read(DESK_CLOCK_NIGHT_KEY, false)
    suspend fun saveDeskClockNight(night: Boolean) = write(DESK_CLOCK_NIGHT_KEY, night)

    /** 曲が 0 曲のときにデモ表示にするか（デフォルト: false） */
    fun getDemoModeEnabled(): Flow<Boolean> = read(DEMO_MODE_KEY, false)
    suspend fun saveDemoModeEnabled(enabled: Boolean) = write(DEMO_MODE_KEY, enabled)

    /** apps ページで隠したアプリ（"<パッケージ名>/<クラス名>"）。 */
    fun getHiddenApps(): Flow<Set<String>> = context.themeDataStore.data.map { prefs ->
        prefs[HIDDEN_APPS_KEY] ?: emptySet()
    }

    suspend fun saveHiddenApps(keys: Set<String>) {
        context.themeDataStore.edit { prefs -> prefs[HIDDEN_APPS_KEY] = keys }
    }

    suspend fun savePinnedItems(items: List<String>) {
        context.themeDataStore.edit { prefs ->
            prefs[PINNED_ITEMS_KEY] = items.toSet()
            prefs[PINNED_ORDER_KEY] = items.joinToString("\n")
        }
    }

    /** アーティスト画像を Web から取得するか（デフォルト: false = 通信しない） */
    fun getArtistImagesOnline(): Flow<Boolean> = read(ARTIST_IMAGES_ONLINE_KEY, false)
    suspend fun saveArtistImagesOnline(enabled: Boolean) = write(ARTIST_IMAGES_ONLINE_KEY, enabled)

    /** 60秒未満の音声を除外するかどうか（デフォルト: true） */
    fun getHideShortAudio(): Flow<Boolean> {
        return context.themeDataStore.data.map { prefs ->
            prefs[HIDE_SHORT_AUDIO_KEY] ?: true
        }
    }

    suspend fun saveHideShortAudio(enabled: Boolean) {
        context.themeDataStore.edit { prefs ->
            prefs[HIDE_SHORT_AUDIO_KEY] = enabled
        }
    }

    /** スキャン対象フォルダのSet（デフォルト: null = 初回起動時は全フォルダON） */
    fun getSelectedScanFolders(): Flow<Set<String>?> {
        return context.themeDataStore.data.map { prefs ->
            prefs[SELECTED_SCAN_FOLDERS_KEY]
        }
    }

    suspend fun saveSelectedScanFolders(folders: Set<String>) {
        context.themeDataStore.edit { prefs ->
            prefs[SELECTED_SCAN_FOLDERS_KEY] = folders
        }
    }

    /** Songsタブのソート基準（デフォルト: "TITLE"） */
    fun getSongsSortCriteria(): Flow<String> {
        return context.themeDataStore.data.map { prefs ->
            prefs[SONGS_SORT_CRITERIA_KEY] ?: "TITLE"
        }
    }

    suspend fun saveSongsSortCriteria(criteria: String) {
        context.themeDataStore.edit { prefs ->
            prefs[SONGS_SORT_CRITERIA_KEY] = criteria
        }
    }

    /** Songsタブの昇順/降順（デフォルト: true = 昇順） */
    fun getSongsSortAscending(): Flow<Boolean> {
        return context.themeDataStore.data.map { prefs ->
            prefs[SONGS_SORT_ASCENDING_KEY] ?: true
        }
    }

    suspend fun saveSongsSortAscending(ascending: Boolean) {
        context.themeDataStore.edit { prefs ->
            prefs[SONGS_SORT_ASCENDING_KEY] = ascending
        }
    }

    /** イコライザーの有効/無効 */
    fun isEqEnabled(): Flow<Boolean> {
        return context.themeDataStore.data.map { prefs ->
            prefs[IS_EQ_ENABLED_KEY] ?: false
        }
    }

    suspend fun saveEqEnabled(enabled: Boolean) {
        context.themeDataStore.edit { prefs ->
            prefs[IS_EQ_ENABLED_KEY] = enabled
        }
    }

    /** 選択中のプリセット番号（-1: Custom, 0以上: プリセットインデックス） */
    fun getEqPreset(): Flow<Int> {
        return context.themeDataStore.data.map { prefs ->
            prefs[EQ_PRESET_KEY] ?: 0 // デフォルトは0 (Normal想定)
        }
    }

    suspend fun saveEqPreset(preset: Int) {
        context.themeDataStore.edit { prefs ->
            prefs[EQ_PRESET_KEY] = preset
        }
    }

    /** カスタム各バンドのレベル値（JSON形式等） */
    fun getEqCustomBandLevels(): Flow<String> {
        return context.themeDataStore.data.map { prefs ->
            prefs[EQ_CUSTOM_BAND_LEVELS_KEY] ?: ""
        }
    }

    suspend fun saveEqCustomBandLevels(levelsJson: String) {
        context.themeDataStore.edit { prefs ->
            prefs[EQ_CUSTOM_BAND_LEVELS_KEY] = levelsJson
        }
    }

    /** 表示言語（"en" / "ja"、未設定なら "" = 端末のロケールに従う） */
    fun getLanguage(): Flow<String> {
        return context.themeDataStore.data.map { prefs ->
            prefs[LANGUAGE_KEY] ?: ""
        }
    }

    suspend fun saveLanguage(code: String) {
        context.themeDataStore.edit { prefs ->
            prefs[LANGUAGE_KEY] = code
        }
    }

    /** 背景にアルバムアートを表示するか（デフォルト: false） */
    fun getBackgroundArtEnabled(): Flow<Boolean> {
        return context.themeDataStore.data.map { prefs ->
            prefs[BACKGROUND_ART_KEY] ?: false
        }
    }

    suspend fun saveBackgroundArtEnabled(enabled: Boolean) {
        context.themeDataStore.edit { prefs ->
            prefs[BACKGROUND_ART_KEY] = enabled
        }
    }

    /** 背景アートの切り替え間隔（秒、デフォルト: 6） */
    fun getBackgroundArtIntervalSec(): Flow<Int> {
        return context.themeDataStore.data.map { prefs ->
            prefs[BACKGROUND_ART_INTERVAL_KEY] ?: 6
        }
    }

    suspend fun saveBackgroundArtIntervalSec(seconds: Int) {
        context.themeDataStore.edit { prefs ->
            prefs[BACKGROUND_ART_INTERVAL_KEY] = seconds
        }
    }

    /** 背景アートのぼかし強度（0-100、デフォルト: 0） */
    fun getBackgroundArtBlur(): Flow<Int> {
        return context.themeDataStore.data.map { prefs ->
            prefs[BACKGROUND_ART_BLUR_KEY] ?: 0
        }
    }

    suspend fun saveBackgroundArtBlur(value: Int) {
        context.themeDataStore.edit { prefs ->
            prefs[BACKGROUND_ART_BLUR_KEY] = value
        }
    }

    /** 背景アートの明るさ（0-100、デフォルト: 50） */
    fun getBackgroundArtBrightness(): Flow<Int> {
        return context.themeDataStore.data.map { prefs ->
            prefs[BACKGROUND_ART_BRIGHTNESS_KEY] ?: 50
        }
    }

    suspend fun saveBackgroundArtBrightness(value: Int) {
        context.themeDataStore.edit { prefs ->
            prefs[BACKGROUND_ART_BRIGHTNESS_KEY] = value
        }
    }

    /** アニメーションを有効にするか（デフォルト: true） */
    fun getAnimationsEnabled(): Flow<Boolean> {
        return context.themeDataStore.data.map { prefs ->
            prefs[ANIMATIONS_KEY] ?: true
        }
    }

    suspend fun saveAnimationsEnabled(enabled: Boolean) {
        context.themeDataStore.edit { prefs ->
            prefs[ANIMATIONS_KEY] = enabled
        }
    }

    /** 再生中に CD（アルバムアート）を回すか（デフォルト: true）。アニメーションの設定とは別に切り替える */
    fun getDiscRotationEnabled(): Flow<Boolean> {
        return context.themeDataStore.data.map { prefs ->
            prefs[DISC_ROTATION_KEY] ?: true
        }
    }

    suspend fun saveDiscRotationEnabled(enabled: Boolean) {
        context.themeDataStore.edit { prefs ->
            prefs[DISC_ROTATION_KEY] = enabled
        }
    }

    /** アルバムタブの列数（デフォルト: 3） */
    fun getAlbumGridColumns(): Flow<Int> {
        return context.themeDataStore.data.map { prefs ->
            prefs[ALBUM_GRID_COLUMNS_KEY] ?: 3
        }
    }

    suspend fun saveAlbumGridColumns(columns: Int) {
        context.themeDataStore.edit { prefs ->
            prefs[ALBUM_GRID_COLUMNS_KEY] = columns
        }
    }

    /** アーティストタブの列数（デフォルト: 4） */
    fun getArtistGridColumns(): Flow<Int> {
        return context.themeDataStore.data.map { prefs ->
            prefs[ARTIST_GRID_COLUMNS_KEY] ?: 4
        }
    }

    suspend fun saveArtistGridColumns(columns: Int) {
        context.themeDataStore.edit { prefs ->
            prefs[ARTIST_GRID_COLUMNS_KEY] = columns
        }
    }
}
