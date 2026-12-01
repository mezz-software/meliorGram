package com.exteragram.messenger.preferences.appearance
import com.exteragram.messenger.appicons.AppIconController
import com.exteragram.messenger.meliorChatBlurStrength
import com.exteragram.messenger.meliorChatOpacity
import com.exteragram.messenger.meliorComposerSize
import com.exteragram.messenger.meliorCounterStyle
import com.exteragram.messenger.meliorDesignPreset
import com.exteragram.messenger.meliorFolderNamesOnly
import com.exteragram.messenger.meliorGlassStrength
import com.exteragram.messenger.meliorLegacyInterface
import com.exteragram.messenger.meliorSendMotion
import com.exteragram.messenger.meliorSettingsDensity
import com.exteragram.messenger.meliorSettingsMotion
import com.exteragram.messenger.meliorMaterialExtras
import com.exteragram.messenger.meliorMotionBlur
import com.exteragram.messenger.meliorMotionBlurAxis
import com.exteragram.messenger.meliorMotionBlurLevel
import com.exteragram.messenger.meliorMotionBlurDecay
import com.exteragram.messenger.meliorTypingEffects
import com.exteragram.messenger.meliorTypingSendPulse
import com.exteragram.messenger.meliorTypingLift
import com.exteragram.messenger.meliorTypingDuration
import com.exteragram.messenger.meliorScrollEntrance
import com.exteragram.messenger.meliorSavedGlyph
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream
internal object MeliorAppearanceBackup {
    private const val FORMAT = "meliorgram-appearance"
    private const val VERSION = 3
    private const val MAX_LENGTH = 16_384
    fun export(output: OutputStream) {
        val data = JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("launcherIcon", AppIconController.getSelectedIcon().id)
            .put("chatBlurStrength", meliorChatBlurStrength)
            .put("chatOpacity", meliorChatOpacity)
            .put("legacyInterface", meliorLegacyInterface)
            .put("designPreset", meliorDesignPreset.takeIf { it == "MATERIAL_YOU" }.orEmpty())
            .put("materialExtras", meliorMaterialExtras)
            .put("materialSeed", com.exteragram.messenger.meliorMaterialSeed)
            .put("themeAccentSeed", com.exteragram.messenger.meliorThemeAccentSeed)
            .put("winterSplash", com.exteragram.messenger.meliorWinterSplash)
            .put("kernelGlass", com.exteragram.messenger.meliorKernelGlass)
            .put("cardInset", com.exteragram.messenger.meliorCardInset)
            .put("cardRadius", com.exteragram.messenger.meliorCardRadius)
            .put("badgeSparkles", com.exteragram.messenger.meliorBadgeSparkles)
            .put("motionBlur", meliorMotionBlur)
            .put("motionBlurAxis", meliorMotionBlurAxis)
            .put("motionBlurLevel", meliorMotionBlurLevel)
            .put("motionBlurDecay", meliorMotionBlurDecay)
            .put("typingEffects", meliorTypingEffects)
            .put("typingSendPulse", meliorTypingSendPulse)
            .put("typingLift", meliorTypingLift)
            .put("typingDuration", meliorTypingDuration)
            .put("scrollEntrance", meliorScrollEntrance)
            .put("savedGlyph", meliorSavedGlyph)
            .put("folderNamesOnly", meliorFolderNamesOnly)
            .put("settingsDensity", meliorSettingsDensity)
            .put("settingsMotion", meliorSettingsMotion)
            .put("composerSize", meliorComposerSize)
            .put("sendMotion", meliorSendMotion)
            .put("counterStyle", meliorCounterStyle)
            .put("glassStrength", meliorGlassStrength)
        output.write(data.toString(2).toByteArray(Charsets.UTF_8))
    }
    fun import(input: InputStream) {
        val bytes = ByteArray(MAX_LENGTH + 1)
        var length = 0
        while (length < bytes.size) {
            val count = input.read(bytes, length, bytes.size - length)
            if (count <= 0) break
            length += count
        }
        require(length in 1..MAX_LENGTH)
        val data = JSONObject(String(bytes, 0, length, Charsets.UTF_8))
        require(data.getString("format") == FORMAT && data.getInt("version") in 1..VERSION)
        val icon = AppIconController.findById(data.getString("launcherIcon"))
        val strength = data.getInt("chatBlurStrength").also { require(it in 25..150) }
        val opacity = data.getInt("chatOpacity").also { require(it in -1..100) }
        val legacy = data.optBoolean("legacyInterface", false)
        val folders = data.optBoolean("folderNamesOnly", meliorFolderNamesOnly)
        val design = data.optString("designPreset", meliorDesignPreset).takeIf { it == "MATERIAL_YOU" }.orEmpty()
        val density = data.choice("settingsDensity", meliorSettingsDensity, "DEFAULT", "COMPACT", "COMFORTABLE")
        val motion = data.choice("settingsMotion", meliorSettingsMotion, "DEFAULT", "SOFT", "SPRING", "NONE")
        val send = data.choice("sendMotion", meliorSendMotion, "DEFAULT", "CLASSIC", "SPRING")
        val counter = data.choice("counterStyle", meliorCounterStyle, "DEFAULT", "RING", "TEXT")
        val composer = data.optInt("composerSize", meliorComposerSize).also { require(it == 0 || it in 44..60) }
        val glass = data.optInt("glassStrength", meliorGlassStrength).also { require(it in 75..150) }
        meliorChatBlurStrength = strength
        meliorChatOpacity = opacity
        meliorLegacyInterface = legacy
        meliorDesignPreset = design
        com.exteragram.messenger.meliorMaterialSeed = data.optInt("materialSeed", com.exteragram.messenger.meliorMaterialSeed)
        com.exteragram.messenger.meliorThemeAccentSeed = data.optInt("themeAccentSeed", com.exteragram.messenger.meliorThemeAccentSeed)
        com.exteragram.messenger.meliorWinterSplash = data.optBoolean("winterSplash", com.exteragram.messenger.meliorWinterSplash)
        com.exteragram.messenger.meliorKernelGlass = design != "MATERIAL_YOU" && data.optBoolean("kernelGlass", com.exteragram.messenger.meliorKernelGlass)
        com.exteragram.messenger.meliorCardInset = data.optInt("cardInset", com.exteragram.messenger.meliorCardInset).coerceIn(0, 28)
        com.exteragram.messenger.meliorCardRadius = data.optInt("cardRadius", com.exteragram.messenger.meliorCardRadius).coerceIn(0, 36)
        com.exteragram.messenger.meliorBadgeSparkles = data.optBoolean("badgeSparkles", com.exteragram.messenger.meliorBadgeSparkles)
        meliorMaterialExtras = data.optBoolean("materialExtras", meliorMaterialExtras)
        meliorFolderNamesOnly = folders
        meliorSettingsDensity = density
        meliorSettingsMotion = motion
        meliorSendMotion = send
        meliorCounterStyle = counter
        meliorComposerSize = composer
        meliorGlassStrength = glass
        meliorMotionBlur = data.optBoolean("motionBlur", meliorMotionBlur)
        meliorMotionBlurAxis = data.optString("motionBlurAxis", meliorMotionBlurAxis)
            .takeIf { it in setOf("ALL", "VERTICAL", "HORIZONTAL") } ?: "ALL"
        meliorMotionBlurLevel = data.optInt("motionBlurLevel", meliorMotionBlurLevel).coerceIn(5, 100)
        meliorMotionBlurDecay = data.optInt("motionBlurDecay", meliorMotionBlurDecay).coerceIn(40, 300)
        meliorTypingEffects = data.optBoolean("typingEffects", meliorTypingEffects)
        meliorTypingSendPulse = data.optBoolean("typingSendPulse", meliorTypingSendPulse)
        meliorTypingLift = data.optInt("typingLift", meliorTypingLift).coerceIn(0, 8)
        meliorTypingDuration = data.optInt("typingDuration", meliorTypingDuration).coerceIn(100, 600)
        meliorScrollEntrance = data.optBoolean("scrollEntrance", meliorScrollEntrance)
        meliorSavedGlyph = data.optString("savedGlyph", meliorSavedGlyph)
            .takeIf { it in setOf("BOOKMARK", "FILLED", "TELEGRAM") } ?: "BOOKMARK"
        if (icon != null && icon.isAvailable && icon != AppIconController.getSelectedIcon()) {
            AppIconController.setIcon(icon)
        }
    }
    private fun JSONObject.choice(key: String, original: String, vararg allowed: String): String =
        optString(key, original).also { require(it in allowed) }
}
