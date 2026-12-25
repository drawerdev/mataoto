package io.github.drawerdev.musicplayer.ui.screen

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import io.github.drawerdev.musicplayer.core.designsystem.component.LocalMetroEnterClock
import io.github.drawerdev.musicplayer.core.designsystem.component.rememberMetroEnterClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.abs

/** 持ち続けるページの、左右それぞれの最大数 */
internal const val MAX_KEPT_PAGES = 6

/** 起動直後の描画とぶつからないよう、ほかのページを作り始めるまで待つ時間 */
private const val KEEP_START_DELAY_MS = 400L

/** ページを作る間隔。まとめて作ると、その間 指に反応しなくなる */
private const val KEEP_STEP_DELAY_MS = 120L

/** このページが少しでも画面に見えているか。ページの外では常に true。 */
internal val LocalPageVisible = staticCompositionLocalOf<() -> Boolean> { { true } }

/** ページが見え始めた・見えなくなったときに呼ぶ。ページは捨てずに持ち続けるので、開き直すたびの処理はここで行う。 */
@Composable
internal fun OnPageVisibility(onChange: (Boolean) -> Unit) {
    val visible = LocalPageVisible.current
    val currentOnChange by rememberUpdatedState(onChange)
    LaunchedEffect(visible) {
        snapshotFlow { visible() }.collect { currentOnChange(it) }
    }
}

/**
 * 画面いっぱいのページ（[PageSize.Fill] と同じ）。
 * Compose 1.6 の pager は、途中で beyondBoundsPageCount を変えても前の値を使い続ける。
 * ページの大きさの指定が変わると新しい値を読むので、残すページ数ごとに別の値にする。
 */
@OptIn(ExperimentalFoundationApi::class)
private data class FullPage(val keptPages: Int) : PageSize {
    override fun Density.calculateMainAxisPageSize(availableSpace: Int, pageSpacing: Int): Int = availableSpace
}

/** HorizontalPager の包み。最初は見えているページだけを作り、手が空いたら左右のページを 1 つずつ作って持ち続ける。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PanoramaPager(state: PagerState, modifier: Modifier = Modifier, content: @Composable (page: Int) -> Unit) {
    // ここだけで読む。呼び出し側で読むと、増やすたびにホーム全体が組み直される
    var keptPages by remember { mutableIntStateOf(0) }
    LaunchedEffect(state.pageCount) {
        delay(KEEP_START_DELAY_MS)
        while (keptPages < minOf(MAX_KEPT_PAGES, state.pageCount - 1)) {
            // 送っている最中に作ると引っかかるので、止まるのを待つ
            snapshotFlow { state.isScrollInProgress }.first { !it }
            keptPages++
            delay(KEEP_STEP_DELAY_MS)
        }
    }

    // ページが止まりきるまでは、次の指を pager が先に取るので、縦のスクロールが効かない。
    // 既定ではゆっくり離したときの寄せが 500ms・バネも柔らかく長いので、どちらも短くする
    HorizontalPager(
        state = state,
        modifier = modifier,
        pageSize = FullPage(keptPages),
        beyondBoundsPageCount = keptPages,
        flingBehavior = PagerDefaults.flingBehavior(
            state = state,
            lowVelocityAnimationSpec = tween(durationMillis = 220, easing = LinearOutSlowInEasing),
            snapAnimationSpec = spring(stiffness = Spring.StiffnessMedium, visibilityThreshold = 1f)
        )
    ) { page ->
        // 止まったときの 1px 未満のずれを「見えている」と数えないよう、1 より少し小さくする
        val visible = remember(state, page) {
            { abs((state.currentPage - page) + state.currentPageOffsetFraction) < 0.998f }
        }
        CompositionLocalProvider(
            LocalPageVisible provides visible,
            LocalMetroEnterClock provides rememberMetroEnterClock(visible)
        ) {
            content(page)
        }
    }
}
