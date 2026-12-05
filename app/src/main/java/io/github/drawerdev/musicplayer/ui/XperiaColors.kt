package io.github.drawerdev.musicplayer.ui

import android.os.Build
import androidx.compose.ui.graphics.Color

/**
 * 隠しカラー（歴代 Xperia Z3〜XZ3 の本体色）。
 *
 * - Xperia（メーカーが Sony）なら最初から出る。それ以外は、設定のいちばん下の版の表示を 10 回タップすると出る。
 * - 画面には Xperia の名前・機種名を出さない（Sony と関係があるように見せないため）。機種の型番は判定にだけ使う。
 * - 黒系（Graphite Black・Universe Black など）は、暗い背景の上でアクセントが見えなくなるので入れていない。
 * - Sony は色の値を公開していないので、値は製品写真からの推定。暗い色は文字が読めるよう少し明るくしてある。
 */
data class SecretColor(
    val name: String,
    val color: Color,
    /** この色が出ていた機種の型番（Build.MODEL）。キャリア・地域で色が違う機種は、出ていた型番だけ入れる。 */
    val models: Set<String>
)

/** この端末と隠しカラーの関係。 */
enum class SecretColorMark { NONE, THIS_MODEL, THIS_DEVICE }

private object Models {
    val Z = setOf("C6602", "C6603", "C6606", "C6616", "SO-02E")
    val Z1 = setOf("C6902", "C6903", "C6906", "C6943", "SO-01F", "SOL23")
    val Z1F = setOf("D5503", "SO-02F")
    val Z2 = setOf("D6502", "D6503", "D6543", "SO-03F")
    val Z3_GLOBAL = setOf("D6603", "D6616", "D6633", "D6643", "D6653", "D6683")
    val Z3_JP = setOf("SO-01G", "SOL26", "401SO")
    val Z3 = Z3_GLOBAL + Z3_JP
    val Z3V = setOf("D6708")
    val Z3C = setOf("D5803", "D5833", "SO-02G")
    val Z4 = setOf("E6553", "E6533", "SO-03G", "SOV31", "402SO")
    val Z4V = setOf("E6508")
    val Z5_GLOBAL = setOf("E6603", "E6633", "E6653", "E6683")
    val Z5 = Z5_GLOBAL + setOf("SO-01H", "SOV32", "501SO")
    val Z5C = setOf("E5803", "E5823", "SO-02H")
    val Z5P_GLOBAL = setOf("E6833", "E6853", "E6883")
    val Z5P = Z5P_GLOBAL + setOf("SO-03H")
    val X = setOf("F5121", "F5122")
    val XP = setOf("F8131", "F8132", "SO-04H", "SOV33", "502SO")
    val XC = setOf("F5321", "SO-02J")
    val XZ = setOf("F8331", "F8332", "SO-01J", "SOV34", "601SO")
    val XZS_JP = setOf("SO-03J", "SOV35", "602SO")
    val XZS = setOf("G8231", "G8232") + XZS_JP
    val XZP_GLOBAL = setOf("G8141", "G8142")
    val XZP = XZP_GLOBAL + setOf("SO-04J")
    val XZ1 = setOf("G8341", "G8342", "G8343", "SO-01K", "SOV36", "701SO")
    val XZ1C = setOf("G8441", "SO-02K")
    val XZ2 = setOf("H8216", "H8266", "H8276", "H8296", "SO-03K", "SOV37", "702SO")
    val XZ2C = setOf("H8314", "H8324", "SO-05K")
    val XZ2P = setOf("H8116", "H8166", "SO-04K", "SOV38")
    val XZ3 = setOf("H8416", "H9436", "H9493", "SO-01L", "SOV39", "801SO")
    val X1 = setOf("J8110", "J8170", "J9110", "SO-03L", "SOV40", "802SO")
    val X5 = setOf("J8210", "J8270", "J9210", "SO-01M", "SOV41", "901SO")
    val X1_II = setOf("XQ-AT51", "XQ-AT52", "SO-51A", "SOG01")
    val X5_II = setOf("XQ-AS52", "XQ-AS72", "SO-52A", "SOG02", "A002SO")
    val X1_III = setOf("XQ-BC52", "XQ-BC62", "XQ-BC72", "SO-51B", "SOG03", "A101SO")
    val X5_III = setOf("XQ-BQ52", "XQ-BQ62", "XQ-BQ72", "SO-53B", "SOG05", "A103SO")
    val X1_IV = setOf("XQ-CT54", "XQ-CT72", "SO-51C", "SOG06", "A201SO")
    val X5_IV = setOf("XQ-CQ54", "XQ-CQ72", "SO-54C", "SOG09", "A204SO")
    val X1_V = setOf("XQ-DQ54", "XQ-DQ72", "SO-51D", "SOG10", "A301SO")
    val X5_V = setOf("XQ-DE54", "XQ-DE72", "SO-53D", "SOG12")
    val X1_VI = setOf("XQ-EC54", "XQ-EC72", "SO-51E", "SOG13", "A401SO")
}

/** 発売順。既に選ばれている色が変わらないよう、値は一度出したら変えない。 */
val SecretColors: List<SecretColor> = with(Models) {
    listOf(
        SecretColor("White", Color(0xFFF2F2EF), Z + Z1 + Z1F + Z2 + Z3 + Z3V + Z3C + Z4 + Z4V + Z5 + Z5C + X + XP + XC + X1),
        SecretColor("Purple", Color(0xFF6E4F8E), Z + Z1 + Z2 + Z3_GLOBAL + X1 + X1_II),
        SecretColor("Lime", Color(0xFFD4DC50), Z1F),
        SecretColor("Pink", Color(0xFFEDB8C0), Z1F + Z5_GLOBAL + setOf("SO-01H", "SOV32") + Z5P_GLOBAL + X5_II + X5_III),
        SecretColor("Copper", Color(0xFFB87B5B), Z3 + Z4),
        SecretColor("Silver Green", Color(0xFFA9B8AE), Z3),
        SecretColor("Orange", Color(0xFFEC6B2D), Z3C),
        SecretColor("Green", Color(0xFF9CCDA6), Z3C),
        SecretColor("Aqua Green", Color(0xFF8ECDBE), Z4),
        SecretColor("Gold", Color(0xFFD9C39A), Z5 + Z5P_GLOBAL),
        SecretColor("Green", Color(0xFFB4C9AE), Z5 + X5_III),
        SecretColor("Yellow", Color(0xFFF3D547), Z5C),
        SecretColor("Coral", Color(0xFFF08A75), Z5C),
        SecretColor("Chrome", Color(0xFFBFC6CC), Z5P),
        SecretColor("Rose Gold", Color(0xFFE6C3B3), X + XP),
        SecretColor("Lime Gold", Color(0xFFD8D3A0), X + XP),
        SecretColor("Mist Blue", Color(0xFF9FB4C7), XC),
        SecretColor("Soft Pink", Color(0xFFF1C6C8), setOf("SO-02J")),
        SecretColor("Platinum", Color(0xFFB9BCC0), XZ),
        SecretColor("Forest Blue", Color(0xFF3A6680), XZ),
        SecretColor("Deep Pink", Color(0xFFC8406F), XZ),
        SecretColor("Warm Silver", Color(0xFFD6CFC4), XZS + XZ1),
        SecretColor("Ice Blue", Color(0xFFA9C9DE), XZS),
        SecretColor("Citrus", Color(0xFFD7D96A), XZS_JP),
        SecretColor("Luminous Chrome", Color(0xFFCDD3DA), XZP),
        SecretColor("Rosso", Color(0xFFB0182A), setOf("SO-04J")),
        SecretColor("Bronze Pink", Color(0xFFC9958A), XZP_GLOBAL),
        SecretColor("Moonlit Blue", Color(0xFF3E5A8A), XZ1),
        SecretColor("Venus Pink", Color(0xFFE8B9AE), XZ1),
        SecretColor("White Silver", Color(0xFFD0D3D6), XZ1C + XZ2C + XZ3),
        SecretColor("Horizon Blue", Color(0xFF7FA8C9), XZ1C),
        SecretColor("Twilight Pink", Color(0xFFE7B2B4), XZ1C),
        SecretColor("Liquid Silver", Color(0xFFC3C6C9), XZ2),
        SecretColor("Deep Green", Color(0xFF3F6E64), XZ2),
        SecretColor("Ash Pink", Color(0xFFD7AFB0), XZ2),
        SecretColor("Moss Green", Color(0xFF5F7F62), XZ2C),
        SecretColor("Coral Pink", Color(0xFFF2A496), XZ2C),
        SecretColor("Chrome Silver", Color(0xFFB8BEC4), XZ2P),
        SecretColor("Forest Green", Color(0xFF3E6E5A), XZ3),
        SecretColor("Bordeaux Red", Color(0xFF8E2A3A), XZ3 + X5),
        SecretColor("Grey", Color(0xFF8E9298), X1 + X5 + X5_II),
        SecretColor("Blue", Color(0xFF3B5B8C), X5 + X5_II + X5_V),
        SecretColor("Frosted Purple", Color(0xFF6B587E), X1_III + X1_IV),
        SecretColor("Frosted Gray", Color(0xFF9BA0A6), X1_III),
        SecretColor("Frosted Silver", Color(0xFFC8CDD2), X5_III),
        SecretColor("Ice White", Color(0xFFECEFF1), X1_IV),
        SecretColor("Ecru White", Color(0xFFEAE5DC), X5_IV),
        SecretColor("Green", Color(0xFF4A6B5D), X5_IV),
        SecretColor("Khaki Green", Color(0xFF5A6B5C), X1_V + X1_VI),
        SecretColor("Platinum Silver", Color(0xFFC2C6CA), X1_V + X5_V + X1_VI),
        SecretColor("Scarlet", Color(0xFFC83238), X1_VI),
    )
}

/**
 * `ro.sony.color_id`（工場で書かれる本体色の番号らしい）と色の対応。Sony は表を公開していないので、実機で確かめた分だけ。
 * 型番 → (番号 → 色の名前)。
 */
private val SonyColorIds: Map<String, Map<Int, String>> = mapOf(
    "SO-02J" to mapOf(15 to "White"),
    "SO-02H" to mapOf(10 to "Coral"),
)

/** この端末について、隠しカラーを判定する。 */
object XperiaDevice {
    val isXperia: Boolean = Build.MANUFACTURER.equals("Sony", ignoreCase = true)

    private val model: String = Build.MODEL.orEmpty().trim().uppercase()

    /** Sony 独自のシステムプロパティ。読めない端末・OS では null。 */
    private val colorId: Int? by lazy {
        if (!isXperia) return@lazy null
        runCatching {
            val cls = Class.forName("android.os.SystemProperties")
            val get = cls.getMethod("get", String::class.java)
            (get.invoke(null, "ro.sony.color_id") as? String)?.trim()?.toIntOrNull()
        }.getOrNull()
    }

    /** この端末の本体色（番号の対応がわかっているときだけ）。 */
    private val deviceColorName: String? by lazy {
        val id = colorId ?: return@lazy null
        SonyColorIds[model]?.get(id)
    }

    fun markOf(color: SecretColor): SecretColorMark = when {
        model !in color.models -> SecretColorMark.NONE
        deviceColorName == color.name -> SecretColorMark.THIS_DEVICE
        else -> SecretColorMark.THIS_MODEL
    }

    /** この端末の色 → この機種の色 → 残り（発売順）の順に並べる。 */
    val orderedColors: List<SecretColor> by lazy {
        SecretColors.sortedBy {
            when (markOf(it)) {
                SecretColorMark.THIS_DEVICE -> 0
                SecretColorMark.THIS_MODEL -> 1
                SecretColorMark.NONE -> 2
            }
        }
    }
}
