package io.github.drawerdev.musicplayer

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import io.github.drawerdev.musicplayer.device.MusicHome
import io.github.drawerdev.musicplayer.ui.MainViewModel
import io.github.drawerdev.musicplayer.ui.MoriginalApp

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    // 画面が消えた瞬間にこのアプリが前面にいたか（onStop と SCREEN_OFF はほぼ同時に来る）
    private var isStarted = false
    private var lastStoppedAt = 0L

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val wasForeground = isStarted || SystemClock.elapsedRealtime() - lastStoppedAt < 3_000L
            val hasTrack = viewModel.musicController.currentMediaItem.value != null
            if (wasForeground && hasTrack && viewModel.lockScreenPlayer.value) {
                // 再生画面に切り替える。ロック画面の上に出るのは再生画面だけ（PlayerScreen 側で設定する）
                viewModel.requestOpenPlayer()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ホーム画面になっているときにアイコンから起動されたら、ホームのほうへ回す。
        // そのままだとホームのタスクとは別に、もう一つ画面ができてしまう。
        if (savedInstanceState == null && intent.hasCategory(Intent.CATEGORY_LAUNCHER) &&
            MusicHome.isDefaultHome(this)
        ) {
            startActivity(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            finish()
            return
        }

        WindowCompat.setDecorFitsSystemWindows(window, false)

        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT

        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.isAppearanceLightStatusBars = false
        windowInsetsController.isAppearanceLightNavigationBars = false

        ContextCompat.registerReceiver(
            this,
            screenOffReceiver,
            IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiverRegistered = true

        setContent {
            MoriginalApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // music home: ホームキーで呼ばれたら start ページへ戻る
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.requestGoHome()
        }
    }

    override fun onStart() {
        super.onStart()
        isStarted = true
    }

    override fun onResume() {
        super.onResume()
        // ホームの設定は OS の画面で変わるので、戻ってくるたびに取り直す
        viewModel.refreshSystemState()
    }

    override fun onStop() {
        super.onStop()
        isStarted = false
        lastStoppedAt = SystemClock.elapsedRealtime()
    }

    private var receiverRegistered = false

    override fun onDestroy() {
        if (receiverRegistered) unregisterReceiver(screenOffReceiver)
        super.onDestroy()
    }
}

/** ロック画面の上にこの Activity を出すか。再生画面を表示している間だけ true にする。 */
fun Activity.setShowOverLockScreen(enabled: Boolean) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        setShowWhenLocked(enabled)
    } else {
        @Suppress("DEPRECATION")
        if (enabled) window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
    }
}

/** 画面をつけたままにするか。 */
fun Activity.setKeepScreenOn(enabled: Boolean) {
    if (enabled) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
}
