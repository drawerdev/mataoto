package io.github.drawerdev.musicplayer.ui.screen

import android.graphics.Bitmap
import coil.size.Size
import coil.transform.Transformation
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 画像を小さく縮めてからぼかす Coil の変換。
 *
 * Modifier.blur は Android 12 以降でしか働かないので、どの版でも同じ見た目になるよう
 * ぼかしは CPU で自前にかける。縮めた画像にかけるので、古い端末でも重くない。
 * 変換を付けた画像は別のキーでメモリに置かれるため、ほかの画面で大きく読み込んだ
 * 鮮明な画像が使い回されることもない。
 *
 * @param radius 縮めた画像の上でのぼかし半径（px）
 * @param side 縮めたあとの長い辺（px）
 */
class BlurTransformation(
    private val radius: Int,
    private val side: Int = 96
) : Transformation {

    override val cacheKey: String = "${BlurTransformation::class.java.name}-$radius-$side"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val scale = side.toFloat() / max(input.width, input.height)
        val width = (input.width * scale).roundToInt().coerceAtLeast(1)
        val height = (input.height * scale).roundToInt().coerceAtLeast(1)
        val small = Bitmap.createScaledBitmap(input, width, height, true)

        val pixels = IntArray(width * height)
        small.getPixels(pixels, 0, width, 0, 0, width, height)
        // 箱型のぼかしを 3 回重ねると、ガウスぼかしに近い滑らかさになる
        val buffer = IntArray(pixels.size)
        repeat(3) {
            boxBlur(pixels, buffer, width, height, radius, horizontal = true)
            boxBlur(buffer, pixels, width, height, radius, horizontal = false)
        }

        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        output.setPixels(pixels, 0, width, 0, 0, width, height)
        if (small !== input) small.recycle()
        return output
    }

    /** 1 方向の箱型ぼかし。端の外側は端の画素が続くものとして扱う。 */
    private fun boxBlur(src: IntArray, dst: IntArray, width: Int, height: Int, radius: Int, horizontal: Boolean) {
        val length = if (horizontal) width else height
        val lines = if (horizontal) height else width
        val window = radius * 2 + 1
        for (line in 0 until lines) {
            fun index(i: Int): Int {
                val clamped = i.coerceIn(0, length - 1)
                return if (horizontal) line * width + clamped else clamped * width + line
            }
            var a = 0; var r = 0; var g = 0; var b = 0
            for (i in -radius..radius) {
                val c = src[index(i)]
                a += c ushr 24; r += (c shr 16) and 0xFF; g += (c shr 8) and 0xFF; b += c and 0xFF
            }
            for (i in 0 until length) {
                dst[index(i)] = ((a / window) shl 24) or ((r / window) shl 16) or ((g / window) shl 8) or (b / window)
                val out = src[index(i - radius)]
                val inc = src[index(i + radius + 1)]
                a += (inc ushr 24) - (out ushr 24)
                r += ((inc shr 16) and 0xFF) - ((out shr 16) and 0xFF)
                g += ((inc shr 8) and 0xFF) - ((out shr 8) and 0xFF)
                b += (inc and 0xFF) - (out and 0xFF)
            }
        }
    }
}
