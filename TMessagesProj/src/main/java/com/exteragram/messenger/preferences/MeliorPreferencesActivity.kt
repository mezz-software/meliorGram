package com.exteragram.messenger.preferences

import android.animation.ValueAnimator
import android.os.Build
import android.provider.Settings
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.view.animation.PathInterpolator
import com.exteragram.messenger.meliorComposerSize
import com.exteragram.messenger.meliorMaterialEnabled
import com.exteragram.messenger.meliorMaterialExtras
import com.exteragram.messenger.meliorSettingsDensity
import com.exteragram.messenger.meliorSettingsMotion
import org.telegram.messenger.AndroidUtilities.dp
import org.telegram.messenger.SharedConfig
import org.telegram.ui.Components.UniversalRecyclerView

internal enum class MeliorDesignLayout(
    val composerHeight: Int,

    val titleSize: Int,
    val rowHeight: Int,
    val profileHeight: Int,
    val compactProfile: Boolean = false,
    val plainIcons: Boolean = false,
) {
    MATERIAL_YOU(52, 24, 56, 196);

    val sectionInset get() = com.exteragram.messenger.meliorCardInset.coerceIn(0, 28)
    val sectionRadius get() = com.exteragram.messenger.meliorCardRadius.coerceIn(0, 36)

    companion object {
        @JvmStatic
        fun current(): MeliorDesignLayout? =
            if (meliorMaterialEnabled() && meliorMaterialExtras) MATERIAL_YOU else null

        @JvmStatic
        fun chatComposerHeight(defaultHeight: Int): Int =
            meliorComposerSize.takeIf { it in 44..60 } ?: current()?.composerHeight ?: defaultHeight

        @JvmStatic
        fun settingsRowHeight(defaultHeight: Int): Int {
            val base = current()?.rowHeight ?: defaultHeight
            return when (meliorSettingsDensity) {
                "COMPACT" -> (base - 6).coerceAtLeast(48)
                "COMFORTABLE" -> base + 8
                else -> base
            }
        }


    }
}

internal object MeliorMotion {
    @JvmStatic
    fun enabled(view: View): Boolean {
        if (!SharedConfig.animationsEnabled()) return false
        return if (Build.VERSION.SDK_INT >= 26) ValueAnimator.areAnimatorsEnabled()
        else Settings.Global.getFloat(view.context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }

    fun enter(view: View) {
        val motion = meliorSettingsMotion
        if (motion == "DEFAULT" || motion == "NONE" || !enabled(view)) return
        view.alpha = .72f
        view.translationX = (if (view.layoutDirection == View.LAYOUT_DIRECTION_RTL) -1 else 1) * dp(12f).toFloat()
        view.animate().alpha(1f).translationX(0f).setDuration(180).setInterpolator(DecelerateInterpolator()).start()
    }

    @JvmStatic
    fun press(view: View, pressed: Boolean) {
        val motion = meliorSettingsMotion
        val spring = motion == "SPRING"
        if (motion == "NONE" || (!spring && motion != "SOFT") || !enabled(view)) return
        val scale = if (!pressed) 1f else if (spring) .965f else .985f
        view.animate().scaleX(scale).scaleY(scale)
            .setDuration(if (pressed) 105 else if (spring) 290 else 145)
            .setInterpolator(if (spring && !pressed) OvershootInterpolator(.8f) else PathInterpolator(.2f, 0f, 0f, 1f))
            .start()
    }
}

abstract class MeliorPreferencesActivity : BasePreferencesActivity() {
    override fun configureSections(list: UniversalRecyclerView) {
        val layout = MeliorDesignLayout.current()
        if (layout == null) {
            super.configureSections(list)
            return
        }
        list.setSections(dp(layout.sectionInset.toFloat()), dp(layout.sectionRadius.toFloat()).toFloat(), false)
        actionBar.setGlassTitleTextSize(layout.titleSize)
    }

    override fun onTransitionAnimationEnd(isOpen: Boolean, backward: Boolean) {
        super.onTransitionAnimationEnd(isOpen, backward)
        if (isOpen && !backward) MeliorMotion.enter(listView)
    }
}
