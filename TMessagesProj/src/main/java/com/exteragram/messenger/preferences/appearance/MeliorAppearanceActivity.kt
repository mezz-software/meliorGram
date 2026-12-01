package com.exteragram.messenger.preferences.appearance

import android.app.Activity
import android.content.Intent
import android.view.View
import com.exteragram.messenger.meliorWinterSplash
import com.exteragram.messenger.meliorChatBlurStrength
import com.exteragram.messenger.meliorChatOpacity
import com.exteragram.messenger.meliorComposerSize
import com.exteragram.messenger.meliorCounterStyle
import com.exteragram.messenger.meliorDesignPreset
import com.exteragram.messenger.meliorMaterialExtras
import com.exteragram.messenger.meliorFolderNamesOnly
import com.exteragram.messenger.meliorGlassStrength
import com.exteragram.messenger.meliorLegacyInterface
import com.exteragram.messenger.meliorSendMotion
import com.exteragram.messenger.meliorSettingsDensity
import com.exteragram.messenger.meliorSettingsMotion
import com.exteragram.messenger.preferences.MeliorPreferencesActivity
import org.telegram.messenger.FileLog
import org.telegram.messenger.LiteMode
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter

class MeliorAppearanceActivity : MeliorPreferencesActivity() {
    private enum class Item {
        STYLE, MATERIAL, MATERIAL_EXTRAS, DENSITY, MOTION, COMPOSER, SEND_MOTION, COUNTER, FOLDER_NAMES,
        ACCENT, SPARKLES, KERNEL_GLASS, GLASS_STRENGTH, BLUR_STRENGTH, OPACITY, EXPORT, IMPORT, WINTER_SPLASH,
    }

    private val density get() = linkedMapOf("DEFAULT" to R.string.Default,
        "COMPACT" to R.string.MeliorCompact, "COMFORTABLE" to R.string.MeliorComfortable)
    private val motion get() = linkedMapOf("DEFAULT" to R.string.Default,
        "SOFT" to R.string.MeliorMotionSoft, "SPRING" to R.string.MeliorMotionSpring, "NONE" to R.string.MeliorMotionNone)
    private val sendMotion get() = linkedMapOf("DEFAULT" to R.string.Default,
        "CLASSIC" to R.string.MeliorLegacyStyle, "SPRING" to R.string.MeliorMotionSpring)
    private val counter get() = linkedMapOf("DEFAULT" to R.string.Default,
        "RING" to R.string.MeliorCounterRing, "TEXT" to R.string.MeliorCounterText)
    private val composerSizes = listOf(0, 44, 48, 52, 56, 60)

    override fun getTitle(): String = getString(R.string.MeliorInterface)

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asHeader(getString(R.string.Appearance)))
        items.add(uButton(Item.STYLE, getString(R.string.MeliorInterfaceStyle),
            value = getString(if (meliorLegacyInterface) R.string.MeliorLegacyStyle else R.string.MeliorDefaultStyle),
            subtext = getString(R.string.MeliorLayoutModeInfo)))
        items.add(uCheck(Item.MATERIAL, getString(R.string.MeliorPresetMaterial),
            meliorDesignPreset == "MATERIAL_YOU", subtext = getString(R.string.MeliorMaterialInfo)))
        items.add(uButton(Item.ACCENT, getString(R.string.MeliorAccentPalette),
            value = MeliorAccentPalette.label(), subtext = getString(R.string.MeliorAccentHint)))
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            items.add(uCheck(Item.WINTER_SPLASH, getString(R.string.MeliorWinterSplash), meliorWinterSplash,
                subtext = getString(R.string.MeliorWinterSplashInfo)))
        }
        if (meliorDesignPreset == "MATERIAL_YOU") {
            items.add(uCheck(Item.MATERIAL_EXTRAS, getString(R.string.MeliorMaterialExtras), meliorMaterialExtras,
                subtext = getString(R.string.MeliorMaterialExtrasInfo)))
            if (meliorMaterialExtras) {
                items.add(UItem.asHeader(getString(R.string.MeliorCardRadius)))
                items.add(UItem.asIntSlideView(1, 0, com.exteragram.messenger.meliorCardRadius, 36,
                    { "$it dp" }, { com.exteragram.messenger.meliorCardRadius = it; configureSections(listView) }))
                items.add(UItem.asHeader(getString(R.string.MeliorCardInset)))
                items.add(UItem.asIntSlideView(1, 0, com.exteragram.messenger.meliorCardInset, 28,
                    { "$it dp" }, { com.exteragram.messenger.meliorCardInset = it; configureSections(listView) }))
            }
        }
        if (!meliorLegacyInterface && android.os.Build.VERSION.SDK_INT >= 33) {
            items.add(uCheck(Item.KERNEL_GLASS, "Liquid Glass Dock", com.exteragram.messenger.meliorDockEnabled(),
                subtext = getString(R.string.MeliorLensInfo)))
        }
        items.add(UItem.asShadow())

        items.add(UItem.asHeader(getString(R.string.Settings)))
        items.add(option(Item.DENSITY, R.string.MeliorSettingsDensity, meliorSettingsDensity, density))
        items.add(uCheck(Item.SPARKLES, getString(R.string.MeliorBadgeSparkles), com.exteragram.messenger.meliorBadgeSparkles))
        items.add(option(Item.MOTION, R.string.MeliorSettingsMotion, meliorSettingsMotion, motion))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader(getString(R.string.MeliorChatsSection)))
        items.add(uButton(Item.COMPOSER, getString(R.string.MeliorComposerSize), value = composerLabel(meliorComposerSize), subtext = getString(R.string.MeliorComposerInfo)))
        items.add(option(Item.SEND_MOTION, R.string.MeliorSendMotion, meliorSendMotion, sendMotion))
        items.add(option(Item.COUNTER, R.string.MeliorCounterStyle, meliorCounterStyle, counter))
        items.add(uCheck(Item.FOLDER_NAMES, getString(R.string.MeliorFolderNamesOnly), meliorFolderNamesOnly, subtext = getString(R.string.MeliorFolderInfo)))
        items.add(UItem.asShadow())

        if (!meliorLegacyInterface && (LiteMode.isEnabledSetting(LiteMode.FLAG_CHAT_BLUR)
                || LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS))) {
            items.add(UItem.asHeader(getString(R.string.MeliorChatBlurStrength)))
            items.add(slider(Item.BLUR_STRENGTH, 5, meliorChatBlurStrength / 5, 30) { meliorChatBlurStrength = it * 5 })
            items.add(UItem.asHeader(getString(R.string.MeliorChatOpacity)))
            items.add(slider(Item.OPACITY, -1, if (meliorChatOpacity < 0) -1 else meliorChatOpacity / 5, 20) {
                meliorChatOpacity = if (it < 0) -1 else it * 5
            })
            if (LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS)) {
                items.add(UItem.asHeader(getString(R.string.MeliorGlassStrength)))
                items.add(slider(Item.GLASS_STRENGTH, 15, meliorGlassStrength / 5, 30) { meliorGlassStrength = it * 5 })
            }
            items.add(UItem.asShadow())
        }

        items.add(UItem.asHeader(getString(R.string.MeliorAppearanceBackup)))
        items.add(uButton(Item.EXPORT, getString(R.string.MeliorExportAppearance)))
        items.add(uButton(Item.IMPORT, getString(R.string.MeliorImportAppearance)))
        items.add(UItem.asShadow())
    }

    private fun option(item: Item, title: Int, selected: String, values: Map<String, Int>): UItem {
        val description = when (item) {
            Item.DENSITY -> R.string.MeliorDensityInfo
            Item.MOTION -> R.string.MeliorSettingMotionInfo
            Item.SEND_MOTION -> R.string.MeliorSendMotionInfo
            Item.COUNTER -> R.string.MeliorCounterInfo
            else -> 0
        }
        return uButton(item, getString(title), value = getString(values[selected] ?: R.string.Default),
            subtext = if (description != 0) getString(description) else null)
    }

    private fun composerLabel(height: Int) =
        if (height == 0) getString(R.string.Default) else "$height dp"

    private fun slider(item: Item, min: Int, value: Int, max: Int, apply: (Int) -> Unit) =
        UItem.asIntSlideView(1, min, value.coerceIn(min, max), max,
            { if (it < 0) getString(R.string.Default) else "${it * 5}%" }, apply).apply {
            id = item.ordinal + 1
        }

    private fun options(item: UItem, title: Int, current: String, values: Map<String, Int>, apply: (String) -> Unit) {
        val keys = values.keys.toList()
        showListDialog(item, values.values.map { getString(it) }.toTypedArray(), getString(title),
            keys.indexOf(current).coerceAtLeast(0)) { apply(keys[it]) }
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        when (Item.entries.getOrNull(item.id - 1)) {
            Item.STYLE -> showListDialog(item,
                arrayOf(getString(R.string.MeliorDefaultStyle), getString(R.string.MeliorLegacyStyle)),
                getString(R.string.MeliorInterfaceStyle), if (meliorLegacyInterface) 1 else 0) {
                meliorLegacyInterface = it == 1
                showRestartBulletin()
            }
            Item.MATERIAL -> toggleBooleanSettingAndRefresh(item) {
                if (it) com.exteragram.messenger.meliorKernelGlass = false
                meliorDesignPreset = if (it) "MATERIAL_YOU" else ""
                showRestartBulletin()
            }
            Item.WINTER_SPLASH -> toggleBooleanSettingAndRefresh(item) {
                meliorWinterSplash = it
                (parentActivity as? org.telegram.ui.LaunchActivity)?.updateSplashTheme()
            }
            Item.SPARKLES -> toggleBooleanSettingAndRefresh(item) { com.exteragram.messenger.meliorBadgeSparkles = it }
            Item.ACCENT -> MeliorAccentPalette.show(this) {
                listView.adapter?.update(true)
                showRestartBulletin()
            }
            Item.KERNEL_GLASS -> toggleBooleanSettingAndRefresh(item) {
                if (it) meliorDesignPreset = ""
                com.exteragram.messenger.meliorKernelGlass = it
                showRestartBulletin()
            }
            Item.MATERIAL_EXTRAS -> toggleBooleanSettingAndRefresh(item) {
                meliorMaterialExtras = it
                showRestartBulletin()
            }
            Item.DENSITY -> options(item, R.string.MeliorSettingsDensity, meliorSettingsDensity, density) {
                meliorSettingsDensity = it
                showRestartBulletin()
            }
            Item.MOTION -> options(item, R.string.MeliorSettingsMotion, meliorSettingsMotion, motion) {
                meliorSettingsMotion = it
            }
            Item.COMPOSER -> showListDialog(item, composerSizes.map(::composerLabel).toTypedArray(),
                getString(R.string.MeliorComposerSize), composerSizes.indexOf(meliorComposerSize).coerceAtLeast(0)) {
                meliorComposerSize = composerSizes[it]
                showRestartBulletin()
            }
            Item.SEND_MOTION -> options(item, R.string.MeliorSendMotion, meliorSendMotion, sendMotion) {
                meliorSendMotion = it
            }
            Item.COUNTER -> options(item, R.string.MeliorCounterStyle, meliorCounterStyle, counter) {
                meliorCounterStyle = it
            }
            Item.FOLDER_NAMES -> toggleBooleanSettingAndRefresh(item) {
                meliorFolderNamesOnly = it
                notificationCenter.postNotificationName(NotificationCenter.mainUserInfoChanged)
                parentLayout.rebuildFragments(0)
            }
            Item.EXPORT -> selectBackupFile(export = true)
            Item.IMPORT -> selectBackupFile(export = false)
            Item.BLUR_STRENGTH, Item.OPACITY, Item.GLASS_STRENGTH, null -> Unit
        }
    }

    private fun selectBackupFile(export: Boolean) {
        val intent = Intent(if (export) Intent.ACTION_CREATE_DOCUMENT else Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(if (export) "application/json" else "*/*")
        if (export) intent.putExtra(Intent.EXTRA_TITLE, "meliorGram-appearance.json")
        startActivityForResult(intent, if (export) EXPORT_APPEARANCE else IMPORT_APPEARANCE)
    }

    override fun onActivityResultFragment(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResultFragment(requestCode, resultCode, data)
        if (requestCode != EXPORT_APPEARANCE && requestCode != IMPORT_APPEARANCE) return
        if (resultCode != Activity.RESULT_OK) return
        val uri = data?.data ?: return
        val resolver = parentActivity?.contentResolver ?: return
        val message = try {
            if (requestCode == EXPORT_APPEARANCE) {
                requireNotNull(resolver.openOutputStream(uri, "wt")).use {
                    MeliorAppearanceBackup.export(it)
                }
                R.string.MeliorAppearanceSaved
            } else {
                requireNotNull(resolver.openInputStream(uri)).use {
                    MeliorAppearanceBackup.import(it)
                    (parentActivity as? org.telegram.ui.LaunchActivity)?.updateSplashTheme()
                }
                listView.adapter?.update(true)
                showRestartBulletin()
                R.string.MeliorAppearanceRestored
            }
        } catch (e: Exception) {
            FileLog.e(e)
            R.string.MeliorAppearanceFileError
        }
        BulletinFactory.of(this).createSimpleBulletin(R.raw.info, getString(message)).show()
    }

    private companion object {
        const val EXPORT_APPEARANCE = 6310
        const val IMPORT_APPEARANCE = 6311
    }
}
