package com.exteragram.messenger.preferences

import android.animation.ValueAnimator
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.annotation.RequiresApi
import com.exteragram.messenger.meliorMotionBlur
import com.exteragram.messenger.meliorMotionBlurAxis
import com.exteragram.messenger.meliorMotionBlurDecay
import com.exteragram.messenger.meliorMotionBlurLevel
import org.telegram.messenger.AndroidUtilities.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

// Follow scroll deltas directly, including flings and horizontal lists.
@RequiresApi(31)
class MeliorScrollBlur(private val view: View) {
    private var x = 0
    private var y = 0
    private var shownX = 0
    private var shownY = 0
    private val fade = ValueAnimator.ofFloat(1f, 0f).apply {
        interpolator = DecelerateInterpolator()
        addUpdateListener {
            val factor = it.animatedValue as Float
            draw((x * factor).roundToInt(), (y * factor).roundToInt())
        }
    }

    fun scroll(dx: Int, dy: Int) {
        if (!meliorMotionBlur || !MeliorMotion.enabled(view)) {
            clear()
            return
        }
        val gain = meliorMotionBlurLevel.coerceIn(5, 100) / 170f
        val maxRadius = dp(24f)
        val axis = meliorMotionBlurAxis
        fade.cancel()
        x = if (axis == "VERTICAL") 0 else max((shownX * .7f).roundToInt(), (abs(dx) * gain).roundToInt()).coerceAtMost(maxRadius)
        y = if (axis == "HORIZONTAL") 0 else max((shownY * .7f).roundToInt(), (abs(dy) * gain).roundToInt()).coerceAtMost(maxRadius)
        draw(x, y)
        if (x != 0 || y != 0) {
            fade.duration = meliorMotionBlurDecay.coerceIn(40, 300).toLong()
            fade.start()
        }
    }

    fun clear() {
        fade.cancel()
        draw(0, 0)
    }

    private fun draw(horizontal: Int, vertical: Int) {
        if (horizontal == shownX && vertical == shownY) return
        shownX = horizontal
        shownY = vertical
        view.setRenderEffect(if (horizontal == 0 && vertical == 0) null else RenderEffect.createBlurEffect(
            horizontal.toFloat().coerceAtLeast(.01f), vertical.toFloat().coerceAtLeast(.01f), Shader.TileMode.CLAMP,
        ))
    }

    companion object {
        @JvmStatic
        fun create(view: View): MeliorScrollBlur? = if (Build.VERSION.SDK_INT >= 31 && meliorMotionBlur) MeliorScrollBlur(view) else null
    }
}
