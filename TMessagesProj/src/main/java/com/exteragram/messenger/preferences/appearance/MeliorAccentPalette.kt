package com.exteragram.messenger.preferences.appearance

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.widget.*
import androidx.core.graphics.ColorUtils
import com.google.android.material.color.MaterialColors
import com.google.android.material.color.ColorRoles
import com.exteragram.messenger.meliorMaterialEnabled
import com.exteragram.messenger.meliorMaterialSeed
import com.exteragram.messenger.meliorThemeAccentSeed
import org.telegram.messenger.AndroidUtilities.dp
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import java.util.Locale

object MeliorAccentPalette {
    private val presets = linkedMapOf("Iris" to 0x6750A4, "Space" to 0x48569D, "Blue" to 0x3961B0,
        "Ocean" to 0x00658D, "Sky" to 0x0085BD, "Ice" to 0x448598, "Lagoon" to 0x008481,
        "Mint" to 0x00876A, "Forest" to 0x3E6742, "Olive" to 0x727C36, "Lime" to 0x81982A,
        "Honey" to 0x987100, "Amber" to 0xC37B18, "Peach" to 0xE47E59, "Clay" to 0xAC533C,
        "Coral" to 0xCB515D, "Rose" to 0xAB4876, "Berry" to 0x983E80, "Orchid" to 0x9E62BE,
        "Lavender" to 0x9779D4, "Plum" to 0x79517D, "Graphite" to 0x596372)
    private fun hex(c: Int) = String.format(Locale.ROOT, "#%06X", c and 0xFFFFFF)
    private const val SYSTEM_ACCENT = 1

    private fun selectedSeed(material: Boolean) = if (material) meliorMaterialSeed else meliorThemeAccentSeed

    fun label(): String {
        val material = meliorMaterialEnabled()
        return when (val seed = selectedSeed(material)) {
            0 -> getString(if (material) R.string.MeliorSystemAccent else R.string.Default)
            SYSTEM_ACCENT -> getString(R.string.MeliorSystemAccent)
            else -> hex(seed)
        }
    }

    private fun seedColor(seed: Int, dark: Boolean): Int {
        if (seed != 0) return seed or Color.BLACK
        if (Build.VERSION.SDK_INT >= 31) return ApplicationLoader.applicationContext.getColor(
            if (dark) android.R.color.system_accent1_200 else android.R.color.system_accent1_600)
        return 0xFF6750A4.toInt()
    }

    private var cachedSeed = 0
    private var cachedDark = false
    private var cachedRoles: ColorRoles? = null

    @Synchronized private fun roles(seed: Int, dark: Boolean): ColorRoles {
        cachedRoles?.let { if (seed == cachedSeed && dark == cachedDark) return it }
        return MaterialColors.getColorRoles(seed, !dark).also {
            cachedSeed = seed
            cachedDark = dark
            cachedRoles = it
        }
    }

    @JvmStatic fun resolve(key: Int, original: Int): Int {
        val surface = key == Theme.key_windowBackgroundWhite || key == Theme.key_windowBackgroundGray ||
            key == Theme.key_dialogBackground || key == Theme.key_chat_messagePanelBackground
        val fill = key == Theme.key_checkbox || key == Theme.key_checkboxSquareBackground ||
            key == Theme.key_chats_unreadCounter || key == Theme.key_chats_actionBackground ||
            key == Theme.key_featuredStickers_addButton || key == Theme.key_chats_tabUnreadActiveBackground
        val ink = key == Theme.key_radioBackgroundChecked || key == Theme.key_windowBackgroundWhiteBlueIcon ||
            key == Theme.key_actionBarDefaultIcon || key == Theme.key_glass_defaultIcon || key == Theme.key_windowBackgroundWhiteValueText ||
            key in Theme.key_windowBackgroundWhiteBlueText..Theme.key_windowBackgroundWhiteBlueText7 ||
            key == Theme.key_dialogButton || key == Theme.key_switchTrackChecked || key == Theme.key_chat_messagePanelSend ||
            key == Theme.key_glass_tabSelected || key == Theme.key_glass_tabSelectedText || key == Theme.key_progressCircle ||
            key == Theme.key_actionBarTabLine || key == Theme.key_actionBarTabActiveText ||
            key == Theme.key_profile_tabSelectedLine || key == Theme.key_profile_tabSelectedText
        val tabContainer = key == Theme.key_chats_tabUnreadUnactiveBackground
        val tabSelector = key == Theme.key_actionBarTabSelector || key == Theme.key_profile_tabSelector
        val onFill = key == Theme.key_checkboxCheck || key == Theme.key_checkboxSquareCheck || key == Theme.key_chats_unreadCounterText || key == Theme.key_featuredStickers_buttonText || key == Theme.key_chats_actionIcon
        if (!(surface || fill || ink || onFill || tabContainer || tabSelector)) return original
        val material = meliorMaterialEnabled()
        val selected = selectedSeed(material)
        if (!material && (selected == 0 || surface || key == Theme.key_actionBarDefaultIcon ||
                key == Theme.key_glass_defaultIcon)) return original
        val dark = Theme.isCurrentThemeDark()
        val seed = seedColor(if (selected == SYSTEM_ACCENT) 0 else selected, dark)
        val palette = roles(seed, dark)
        if (surface) return ColorUtils.blendARGB(original, palette.accentContainer, if (dark) .27f else .28f)
        if (tabContainer) return palette.accentContainer
        if (tabSelector) return ColorUtils.setAlphaComponent(palette.accent, Color.alpha(original))
        return if (onFill) palette.onAccent else palette.accent
    }

    fun show(fragment: BaseFragment, changed: () -> Unit) {
        val ctx = fragment.parentActivity ?: return
        val material = meliorMaterialEnabled()
        val body = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20f), 0, dp(20f), 0) }
        val search = EditText(ctx).apply {
            setSingleLine()
            hint = getString(R.string.MeliorAccentSearch)
            setTextColor(fragment.getThemedColor(Theme.key_dialogTextBlack))
            setHintTextColor(fragment.getThemedColor(Theme.key_windowBackgroundWhiteGrayText))
        }
        body.addView(search)
        val scroll = ScrollView(ctx)
        val rows = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(rows)
        body.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val dialog = AlertDialog.Builder(ctx, fragment.resourceProvider).setTitle(getString(R.string.MeliorAccentPalette))
            .setView(body, 330).setNegativeButton(getString(R.string.Cancel), null).create()
        fun row(title: String, seed: Int) {
            val text = TextView(ctx).apply {
                gravity = Gravity.CENTER_VERTICAL
                setTextColor(fragment.getThemedColor(Theme.key_dialogTextBlack))
                this.text = (if (seed == selectedSeed(material)) "✓  " else "") + title
                textSize = 16f
                compoundDrawablePadding = dp(12f)
                val dot = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    val dark = Theme.isCurrentThemeDark()
                    setColor(if (!material && seed == 0) fragment.getThemedColor(Theme.key_windowBackgroundWhiteBlueText)
                        else roles(seedColor(if (seed == SYSTEM_ACCENT) 0 else seed, dark), dark).accent)
                    setStroke(dp(1f), fragment.getThemedColor(Theme.key_windowBackgroundWhiteGrayText))
                    setBounds(0, 0, dp(26f), dp(26f))
                }
                setCompoundDrawablesRelative(dot, null, null, null)
                setOnClickListener {
                    if (material) meliorMaterialSeed = seed else meliorThemeAccentSeed = seed
                    dialog.dismiss()
                    changed()
                }
            }
            rows.addView(text, -1, dp(46f))
        }
        fun filter(query: String) {
            rows.removeAllViews()
            val q = query.trim()
            val system = getString(R.string.MeliorSystemAccent)
            val default = getString(R.string.Default)
            if (!material && default.contains(q, true)) row(default, 0)
            if (system.contains(q, true)) row(system, if (material) 0 else SYSTEM_ACCENT)
            val custom = q.removePrefix("#")
            if (custom.matches(Regex("[0-9a-fA-F]{6}"))) row("#" + custom.uppercase(Locale.ROOT), custom.toInt(16) or Color.BLACK)
            presets.forEach { (name, rgb) ->
                val title = "$name   ${hex(rgb)}"
                if (title.contains(q, true)) row(title, rgb or Color.BLACK)
            }
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = filter(s.toString())
            override fun afterTextChanged(s: Editable?) {}
        })
        filter("")
        fragment.showDialog(dialog)
    }
}
