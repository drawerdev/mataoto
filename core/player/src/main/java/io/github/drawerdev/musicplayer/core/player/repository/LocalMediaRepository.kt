package io.github.drawerdev.musicplayer.core.player.repository

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository to fetch audio files from the device's local storage (MediaStore).
 * It supports extensibility to filter by specific folders in the future.
 */
class LocalMediaRepository(private val context: Context) {

    companion object {
        /** 短い音声ファイルを除外する閾値（ミリ秒） */
        const val MIN_DURATION_MS = 60_000L
    }

    /**
     * Scans the MediaStore for audio files.
     * @param selectedFolderPaths List of absolute parent directory paths to restrict scanning.
     *                            Pass emptyList() to scan all folders (filtered by minDuration).
     * @param minDurationMs Minimum duration in milliseconds. Files shorter than this are excluded.
     * @return List of Media3 MediaItems.
     */
    suspend fun getAudioFiles(
        selectedFolderPaths: List<String> = emptyList(),
        minDurationMs: Long = MIN_DURATION_MS
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val mediaItems = mutableListOf<MediaItem>()

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.DATE_ADDED
        )

        // 基本条件: 音楽ファイルのみ + 最低再生時間
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
        val selectionArgs = arrayOf(minDurationMs.toString())

        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            sortOrder
        ).use { cursor ->
            if (cursor != null) {
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val trackColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val dateAddedColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)

                val albumArtBaseUri = android.net.Uri.parse("content://media/external/audio/albumart")
                // アルバムごとに決めたアートの URI（同じアルバムの曲で何度も調べない）
                val artworkByAlbum = HashMap<Long, android.net.Uri>()
                val folderCovers = HashMap<String, java.io.File?>()

                while (cursor.moveToNext()) {
                    val path = cursor.getString(dataColumn) ?: continue
                    
                    // 厳密なパス判定: 親ディレクトリが選択リストに含まれているか
                    // selectedFolderPathsが空の場合は全フォルダ許可
                    if (selectedFolderPaths.isNotEmpty()) {
                        val parentPath = java.io.File(path).parent ?: ""
                        if (!selectedFolderPaths.contains(parentPath)) {
                            continue
                        }
                    }

                    val id = cursor.getLong(idColumn)
                    val title = cursor.getString(titleColumn) ?: "Unknown Title"
                    val artist = cursor.getString(artistColumn) ?: "Unknown Artist"
                    val album = cursor.getString(albumColumn) ?: "Unknown Album"
                    val albumId = cursor.getLong(albumIdColumn)
                    val trackRaw = cursor.getInt(trackColumn)
                    val dateAdded = cursor.getLong(dateAddedColumn)

                    // MediaStore TRACK field: sometimes encoded as 1000*disc+track (e.g. 1001 = disc 1 track 1)
                    val trackNumber = if (trackRaw > 1000) trackRaw % 1000 else trackRaw
                    
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id
                    )
                    
                    val albumArtUri = artworkByAlbum.getOrPut(albumId) {
                        val embedded = ContentUris.withAppendedId(albumArtBaseUri, albumId)
                        val parent = java.io.File(path).parent
                        val cover = parent?.let { dir ->
                            // 見つからなかった（null）ことも覚えておく。getOrPut は null を「まだ無い」と見なして毎回探し直すため
                            if (dir in folderCovers) folderCovers[dir] else findFolderCover(dir).also { folderCovers[dir] = it }
                        }
                        // フォルダにカバー画像があり、埋め込みのアートが無いときだけフォルダの画像を使う
                        if (cover != null && !hasEmbeddedArt(embedded)) android.net.Uri.fromFile(cover) else embedded
                    }

                    val metadata = MediaMetadata.Builder()
                        .setTitle(title)
                        .setArtist(artist)
                        .setAlbumTitle(album)
                        .setArtworkUri(albumArtUri)
                        .setTrackNumber(trackNumber)
                        .setExtras(androidx.core.os.bundleOf("date_added" to dateAdded, "file_path" to path))
                        .build()
 
                    val mediaItem = MediaItem.Builder()
                        .setMediaId(id.toString())
                        .setUri(contentUri)
                        .setMediaMetadata(metadata)
                        .build()
 
                    mediaItems.add(mediaItem)
                }
            }
        }
        
        return@withContext mediaItems
    }

    /**
     * 指定した MediaStore の ID の曲を、ID の並び順のまま返す（見つからない ID は飛ばす）。
     * 前回の再生キューの復元に使う。フォルダや長さの絞り込みはかけない。
     */
    suspend fun getAudioFilesByIds(ids: List<String>): List<MediaItem> {
        if (ids.isEmpty()) return emptyList()
        val byId = getAudioFiles(emptyList(), 0L).associateBy { it.mediaId }
        return ids.mapNotNull { byId[it] }
    }

    /** フォルダ内のカバー画像（cover/folder/front/albumart の jpg・png）を探す。 */
    private fun findFolderCover(dirPath: String): java.io.File? {
        // Android 13 以降は READ_MEDIA_AUDIO で画像を読めず、何も見つからない。
        // しかも曲の多いフォルダの一覧は 1 秒以上かかるので、探さない
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) return null
        return try {
            val files = java.io.File(dirPath).listFiles() ?: return null
            val wanted = listOf("cover", "folder", "front", "albumart")
            wanted.firstNotNullOfOrNull { name ->
                files.firstOrNull { file ->
                    file.isFile && file.canRead() &&
                        file.nameWithoutExtension.equals(name, ignoreCase = true) &&
                        file.extension.lowercase() in setOf("jpg", "jpeg", "png")
                }
            }
        } catch (e: SecurityException) {
            null
        }
    }

    /** MediaStore にアルバムの埋め込みアートがあるか。 */
    private fun hasEmbeddedArt(albumArtUri: android.net.Uri): Boolean {
        return try {
            context.contentResolver.openFileDescriptor(albumArtUri, "r")?.use { true } ?: false
        } catch (e: Exception) {
            false
        }
    }

    /**
     * デバイス内で音声ファイルが1つ以上存在するフォルダの絶対パスリストを返す。
     */
    suspend fun getAvailableAudioFolders(): List<String> = withContext(Dispatchers.IO) {
        val folders = mutableSetOf<String>()

        val projection = arrayOf(MediaStore.Audio.Media.DATA)
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"

        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            null
        ).use { cursor ->
            if (cursor != null) {
                val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                while (cursor.moveToNext()) {
                    val path = cursor.getString(dataColumn) ?: continue
                    val parentPath = java.io.File(path).parent ?: continue
                    folders.add(parentPath)
                }
            }
        }

        return@withContext folders.sorted()
    }

    /**
     * 端末内の `.m3u` / `.m3u8` プレイリストを読み込み、プレイリスト名と曲一覧の組を返す。
     * `songs` にはすでに読み込んだ MediaItem の一覧を渡す。
     */
    suspend fun getM3uPlaylists(songs: List<MediaItem>): List<Pair<String, List<MediaItem>>> = withContext(Dispatchers.IO) {
        if (songs.isEmpty()) return@withContext emptyList()
        val byPath = HashMap<String, MediaItem>(songs.size)
        val byFileName = HashMap<String, MutableList<MediaItem>>()
        for (song in songs) {
            val path = song.mediaMetadata.extras?.getString("file_path") ?: continue
            byPath[path] = song
            val name = java.io.File(path).name.lowercase()
            byFileName.getOrPut(name) { mutableListOf() }.add(song)
        }

        val m3uFiles = mutableSetOf<java.io.File>()
        // 1. 曲があるフォルダの親ディレクトリと、その1つ上のディレクトリから探す
        val searchDirs = byPath.keys.mapNotNull { java.io.File(it).parentFile }.toSet()
        for (dir in searchDirs) {
            runCatching {
                dir.listFiles()?.forEach { f ->
                    if (f.isFile && f.extension.lowercase() in setOf("m3u", "m3u8")) m3uFiles.add(f)
                }
                dir.parentFile?.listFiles()?.forEach { f ->
                    if (f.isFile && f.extension.lowercase() in setOf("m3u", "m3u8")) m3uFiles.add(f)
                }
            }
        }
        // 2. MediaStore.Audio.Playlists からもパスを拾う（古い Android 対応）
        @Suppress("DEPRECATION")
        runCatching {
            val uri = MediaStore.Audio.Playlists.EXTERNAL_CONTENT_URI
            val proj = arrayOf(MediaStore.Audio.Playlists.DATA)
            context.contentResolver.query(uri, proj, null, null, null)?.use { c ->
                val col = c.getColumnIndex(MediaStore.Audio.Playlists.DATA)
                if (col >= 0) {
                    while (c.moveToNext()) {
                        val p = c.getString(col) ?: continue
                        val f = java.io.File(p)
                        if (f.isFile && f.canRead()) m3uFiles.add(f)
                    }
                }
            }
        }

        val result = mutableListOf<Pair<String, List<MediaItem>>>()
        for (file in m3uFiles.sortedBy { it.name.lowercase() }) {
            val matched = parseM3uFile(file, byPath, byFileName)
            if (matched.isNotEmpty()) {
                result.add(file.nameWithoutExtension to matched)
            }
        }
        return@withContext result
    }

    private fun parseM3uFile(
        file: java.io.File,
        byPath: Map<String, MediaItem>,
        byFileName: Map<String, List<MediaItem>>
    ): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        val parent = file.parentFile
        runCatching {
            file.readLines(Charsets.UTF_8).forEach { raw ->
                val line = raw.trim().removePrefix("\uFEFF")
                if (line.isEmpty() || line.startsWith("#")) return@forEach
                val normalized = line.replace('\\', '/')
                // 絶対パス一致 → 相対パス一致 → ファイル名一致の順で探す
                val direct = byPath[normalized]
                if (direct != null) {
                    items.add(direct)
                    return@forEach
                }
                if (parent != null) {
                    val resolved = runCatching { java.io.File(parent, normalized).canonicalPath }.getOrNull()
                    if (resolved != null) {
                        byPath[resolved]?.let {
                            items.add(it)
                            return@forEach
                        }
                    }
                }
                val fileName = java.io.File(normalized).name.lowercase()
                byFileName[fileName]?.firstOrNull()?.let { items.add(it) }
            }
        }
        return items
    }
}