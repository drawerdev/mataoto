package io.github.drawerdev.musicplayer.device

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

/**
 * 「music home」（このアプリをホーム画面にする）の切り替え。
 *
 * HOME の intent-filter は manifest の activity-alias `.MusicHomeAlias` にだけ持たせ、初期状態は無効にしてある。
 * 使わない人のホーム候補には出ない。有効にしたあと、既定のホームは OS の画面でユーザーが選ぶ。
 */
object MusicHome {

    private fun alias(context: Context) =
        ComponentName(context.packageName, "io.github.drawerdev.musicplayer.MusicHomeAlias")

    /** alias（ホームの候補になる入口）が有効か。 */
    fun isEnabled(context: Context): Boolean =
        context.packageManager.getComponentEnabledSetting(alias(context)) ==
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED

    fun setEnabled(context: Context, enabled: Boolean) {
        context.packageManager.setComponentEnabledSetting(
            alias(context),
            if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP
        )
    }

    /** いま既定のホームアプリがこのアプリか。 */
    fun isDefaultHome(context: Context): Boolean {
        if (!isEnabled(context)) return false
        // Android 10 以降はロールが正。resolveActivity は既定が決まっていても別の候補を返すことがある
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == context.packageName
    }

    /**
     * 既定のホームを選んでもらう画面。
     * Android 10 以降で、まだホームになっていなければロール要求のダイアログ、それ以外は OS のホーム設定。
     */
    fun chooseHomeIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return homeSettingsIntent()
    }

    /** OS の「ホームアプリ」設定（端末によって無いので、無ければ設定のトップ）。 */
    fun homeSettingsIntent(): Intent = Intent(Settings.ACTION_HOME_SETTINGS)

    fun fallbackSettingsIntent(): Intent = Intent(Settings.ACTION_SETTINGS)
}
