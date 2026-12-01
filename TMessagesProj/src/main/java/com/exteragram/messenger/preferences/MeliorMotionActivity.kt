package com.exteragram.messenger.preferences

import android.os.Build
import android.view.View
import com.exteragram.messenger.*
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.R
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter

class MeliorMotionActivity : MeliorPreferencesActivity() {
    private enum class Item { ENTER, BLUR, AXIS, STRENGTH, DECAY, TYPING, PULSE, LIFT, DURATION, RESET }
    private val axes = linkedMapOf("ALL" to R.string.MeliorAxisAll, "VERTICAL" to R.string.MeliorAxisVertical,
        "HORIZONTAL" to R.string.MeliorAxisHorizontal)

    override fun getTitle() = getString(R.string.MeliorMotionTitle)

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asHeader(getString(R.string.MeliorScrollTitle)))
        items.add(uCheck(Item.ENTER, getString(R.string.MeliorScrollEntrance), meliorScrollEntrance,
            subtext = getString(R.string.MeliorScrollEntranceInfo)))
        if (Build.VERSION.SDK_INT >= 31) {
            items.add(uCheck(Item.BLUR, getString(R.string.MeliorScrollBlur), meliorMotionBlur,
                subtext = getString(R.string.MeliorScrollBlurInfo)))
            if (meliorMotionBlur) {
                items.add(uButton(Item.AXIS, getString(R.string.MeliorAxis),
                    value = getString(axes.getValue(meliorMotionBlurAxis.takeIf(axes::containsKey) ?: "ALL"))))
                slider(items, Item.STRENGTH, R.string.MeliorBlurLevel, 1, meliorMotionBlurLevel / 5, 20, "%", 5) {
                    meliorMotionBlurLevel = it.coerceAtLeast(5)
                }
                slider(items, Item.DECAY, R.string.MeliorBlurDecay, 4, meliorMotionBlurDecay / 10, 30, " ms", 10) {
                    meliorMotionBlurDecay = it
                }
            }
        } else {
            items.add(UItem.asShadow(getString(R.string.MeliorBlurRequires)))
        }
        items.add(UItem.asShadow())
        items.add(UItem.asHeader(getString(R.string.MeliorTypingTitle)))
        items.add(uCheck(Item.TYPING, getString(R.string.MeliorTypingTitle), meliorTypingEffects,
            subtext = getString(R.string.MeliorTypingEffectsInfo)))
        if (meliorTypingEffects) {
            items.add(uCheck(Item.PULSE, getString(R.string.MeliorTypingSendPulse), meliorTypingSendPulse,
                subtext = getString(R.string.MeliorTypingSendPulseInfo)))
            slider(items, Item.LIFT, R.string.MeliorTypingLift, 0, meliorTypingLift, 8, " dp", 1) { meliorTypingLift = it }
            slider(items, Item.DURATION, R.string.MeliorTypingDuration, 5, meliorTypingDuration / 20, 30, " ms", 20) { meliorTypingDuration = it }
        }
        items.add(UItem.asShadow())
        items.add(uButton(Item.RESET, getString(R.string.MeliorMotionReset), subtext = getString(R.string.MeliorMotionResetInfo)))
    }

    private fun slider(items: ArrayList<UItem>, item: Item, title: Int, min: Int, value: Int, max: Int,
                       suffix: String, step: Int, save: (Int) -> Unit) {
        items.add(UItem.asHeader(getString(title)))
        items.add(UItem.asIntSlideView(1, min, value.coerceIn(min, max), max, { "${it * step}$suffix" },
            { save(it * step) }).apply { id = item.ordinal + 1 })
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        when (Item.entries.getOrNull(item.id - 1)) {
            Item.ENTER -> toggleBooleanSettingAndRefresh(item) { meliorScrollEntrance = it }
            Item.BLUR -> toggleBooleanSettingAndRefresh(item) { meliorMotionBlur = it }
            Item.TYPING -> toggleBooleanSettingAndRefresh(item) { meliorTypingEffects = it }
            Item.PULSE -> toggleBooleanSettingAndRefresh(item) { meliorTypingSendPulse = it }
            Item.AXIS -> showListDialog(item, axes.values.map { getString(it) }.toTypedArray(), getString(R.string.MeliorAxis),
                axes.keys.indexOf(meliorMotionBlurAxis).coerceAtLeast(0)) { meliorMotionBlurAxis = axes.keys.elementAt(it) }
            Item.RESET -> {
                meliorScrollEntrance = false
                meliorMotionBlur = false
                meliorMotionBlurAxis = "ALL"
                meliorMotionBlurLevel = 35
                meliorMotionBlurDecay = 70
                meliorTypingEffects = false
                meliorTypingSendPulse = true
                meliorTypingLift = 3
                meliorTypingDuration = 280
                listView.adapter?.update(true)
            }
            else -> Unit
        }
    }
}
