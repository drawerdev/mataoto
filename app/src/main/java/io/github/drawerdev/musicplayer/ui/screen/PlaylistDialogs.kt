package io.github.drawerdev.musicplayer.ui.screen

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import io.github.drawerdev.musicplayer.core.designsystem.theme.MetroSpacing
import io.github.drawerdev.musicplayer.core.designsystem.theme.MoriginalTheme
import io.github.drawerdev.musicplayer.ui.DemoLibrary
import io.github.drawerdev.musicplayer.ui.LocalStrings
import io.github.drawerdev.musicplayer.ui.MainViewModel

/** ポップアップの中の行の上下。一覧の行（rowPadding）より詰める */
private val POPUP_ROW_PADDING = 9.dp

/**
 * 画面の幅いっぱいの、暗い板の小さな画面（Windows Phone の長押しのメニューのような形）。
 * 外側を押すか戻るで閉じる。長くなったら中を縦に送れる。
 */
@Composable
private fun MetroDialog(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .background(Color(0xFF1C1C1C))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MetroSpacing.pageMargin, vertical = 16.dp),
            content = content
        )
    }
}

@Composable
private fun DialogTitle(text: String) {
    Text(
        text = text,
        color = MoriginalTheme.colors.accent,
        style = MoriginalTheme.typography.sectionTitle,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

/** ポップアップの中の小見出し（「プレイリストに追加」など）。 */
@Composable
private fun DialogLabel(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = MetroSpacing.secondaryAlpha),
        style = MoriginalTheme.typography.itemSubtitle,
        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp)
    )
}

/** ポップアップの中の、押せる 1 行。 */
@Composable
private fun DialogRow(
    label: String,
    color: Color = Color.White,
    trailing: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = POPUP_ROW_PADDING),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = color,
            style = MoriginalTheme.typography.itemTitle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Text(
                text = trailing,
                color = Color.White.copy(alpha = MetroSpacing.secondaryAlpha),
                style = MoriginalTheme.typography.itemSubtitle,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}

/** 画面の下に並ぶ「作る」「やめる」などの文字リンク。最初のものはアクセント色。 */
@Composable
private fun DialogActions(vararg actions: Pair<String, () -> Unit>) {
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp), modifier = Modifier.padding(top = 4.dp)) {
        actions.forEachIndexed { i, (label, onClick) ->
            TextLink(
                label = label,
                color = if (i == 0) MoriginalTheme.colors.accent else Color.White.copy(alpha = 0.85f),
                onClick = onClick
            )
        }
    }
}

/** 1 行の文字入力。枠だけの、飾りの少ない形。 */
@Composable
private fun NameField(value: String, onValueChange: (String) -> Unit, hint: String, onDone: () -> Unit) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .border(width = 1.dp, color = Color.White.copy(alpha = MetroSpacing.tertiaryAlpha))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (value.isEmpty()) {
            Text(text = hint, color = Color.White.copy(alpha = MetroSpacing.tertiaryAlpha), style = MoriginalTheme.typography.itemTitle)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MoriginalTheme.typography.itemTitle.copy(color = Color.White),
            cursorBrush = SolidColor(MoriginalTheme.colors.accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester)
        )
    }
}

/**
 * 長押しで出す共通のポップアップ。曲・アルバム・アーティスト・プレイリスト・アプリのどれを長押ししても、この形で出す。
 *
 * - 見出しは長押しした物の名前
 * - [actions] はその物の操作（start にピン留め、名前を変える、削除、上へ…）。押すと閉じる
 * - [addSongs] を渡すと、その下に「プレイリストに追加」の一覧（+ 新しいプレイリスト、作ったプレイリスト）を出す。
 *   アルバムやアーティストなら、その全曲を渡す。1 回押せば入る
 */
@Composable
fun ItemActionsDialog(
    title: String,
    actions: List<Pair<String, () -> Unit>>,
    viewModel: MainViewModel,
    addSongs: List<MediaItem>? = null,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val userPlaylists by viewModel.userPlaylists.collectAsState()
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }

    // デモの曲はプレイリストに入れられない
    val realSongs = remember(addSongs) { addSongs?.filterNot { DemoLibrary.isDemoItem(it) }.orEmpty() }
    val canAdd = realSongs.isNotEmpty()
    if (actions.isEmpty() && !canAdd) {
        LaunchedEffect(Unit) {
            Toast.makeText(context, strings.demoTrackNotPlayable, Toast.LENGTH_SHORT).show()
            onDismiss()
        }
        return
    }

    fun create() {
        if (name.isBlank()) return
        viewModel.createPlaylist(name, realSongs)
        Toast.makeText(context, strings.addedToPlaylist.format(name.trim()), Toast.LENGTH_SHORT).show()
        onDismiss()
    }

    MetroDialog(onDismiss) {
        DialogTitle(title)

        if (creating) {
            DialogLabel(strings.newPlaylist)
            NameField(value = name, onValueChange = { name = it }, hint = strings.playlistNameHint, onDone = ::create)
            DialogActions(strings.create to ::create, strings.cancel to { creating = false })
            return@MetroDialog
        }

        actions.forEach { (label, onClick) ->
            DialogRow(label = label) { onClick(); onDismiss() }
        }

        if (canAdd) {
            DialogLabel(strings.addToPlaylist)
            DialogRow(label = "+ ${strings.newPlaylist}", color = MoriginalTheme.colors.accent) { creating = true }
            userPlaylists.forEach { playlist ->
                DialogRow(label = playlist.name, trailing = "${playlist.songKeys.size} ${strings.songsCount}") {
                    val added = viewModel.addToPlaylist("user:${playlist.id}", realSongs)
                    val message = if (added > 0) strings.addedToPlaylist else strings.alreadyInPlaylist
                    Toast.makeText(context, message.format(playlist.name), Toast.LENGTH_SHORT).show()
                    onDismiss()
                }
            }
        }
    }
}

/** 空のプレイリストを名前だけ付けて作る画面（playlists のページの「+ 新しいプレイリスト」）。 */
@Composable
fun CreatePlaylistDialog(onCreate: (String) -> Unit, onDismiss: () -> Unit) {
    val strings = LocalStrings.current
    var name by remember { mutableStateOf("") }
    fun create() {
        if (name.isBlank()) return
        onDismiss()
        onCreate(name)
    }
    MetroDialog(onDismiss) {
        DialogTitle(strings.newPlaylist)
        NameField(value = name, onValueChange = { name = it }, hint = strings.playlistNameHint, onDone = ::create)
        DialogActions(strings.create to ::create, strings.cancel to onDismiss)
    }
}

/** プレイリストの名前を変える画面。 */
@Composable
fun RenamePlaylistDialog(currentName: String, onRename: (String) -> Unit, onDismiss: () -> Unit) {
    val strings = LocalStrings.current
    var name by remember { mutableStateOf(currentName) }
    fun save() {
        if (name.isBlank()) return
        onRename(name)
        onDismiss()
    }
    MetroDialog(onDismiss) {
        DialogTitle(strings.renamePlaylist)
        NameField(value = name, onValueChange = { name = it }, hint = strings.playlistNameHint, onDone = ::save)
        DialogActions(strings.save to ::save, strings.cancel to onDismiss)
    }
}

/** 取り消せない操作の前の確認。 */
@Composable
fun ConfirmDialog(message: String, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val strings = LocalStrings.current
    MetroDialog(onDismiss) {
        Text(text = message, color = Color.White, style = MoriginalTheme.typography.itemTitle, modifier = Modifier.padding(vertical = 4.dp))
        DialogActions(confirmLabel to { onConfirm(); onDismiss() }, strings.cancel to onDismiss)
    }
}
