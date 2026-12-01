package com.exteragram.messenger.preferences

import android.os.Build
import android.widget.ImageView
import org.telegram.messenger.AndroidUtilities
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.view.Gravity
import android.view.Window
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.VideoView
import com.exteragram.messenger.meliorSavedGlyph
import com.exteragram.messenger.meliorShvinDrawable
import com.exteragram.messenger.meliorWinterShvin
import com.exteragram.messenger.meliorQuickAccounts
import com.exteragram.messenger.meliorSettingsSavedMessages
import com.exteragram.messenger.meliorSpoilerId
import com.exteragram.messenger.meliorSpoilerUsername
import com.exteragram.messenger.meliorSpoilersInOtherProfiles
import com.exteragram.messenger.meliorSpoilerPhone
import org.telegram.messenger.NotificationCenter
import android.content.Intent
import android.view.View
import com.exteragram.messenger.appicons.ui.AppIconsActivity
import com.exteragram.messenger.meliorDraftCounter
import com.exteragram.messenger.meliorQuietComposer
import com.exteragram.messenger.preferences.appearance.MeliorAppearanceActivity
import com.exteragram.messenger.preferences.components.HeaderSettingsCell
import org.telegram.messenger.BuildConfig
import org.telegram.messenger.LocaleController.formatString
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.R
import org.telegram.messenger.browser.Browser
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter

class MeliorSettingsActivity @JvmOverloads constructor(private val openedFromSettings: Boolean = false, private val section: String = "") : MeliorPreferencesActivity() {
    private var entryCounted = false

    override fun createView(context: Context): View {
        val content = super.createView(context)
        actionBar.titleTextView?.setOnClickListener { countSettingsTap(it) }
        return content
    }

    override fun onResume() {
        super.onResume()
        if (openedFromSettings && !entryCounted) {
            entryCounted = true
            countSettingsTap(null)
        }
    }

    private fun countSettingsTap(view: View?) {
        settingsTaps++
        if (settingsTaps < 10) return
        settingsTaps = 0
        val activity = parentActivity ?: return
        view?.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
        if (view != null) org.telegram.messenger.AndroidUtilities.shakeViewSpring(view, 3f)
        val dialog = Dialog(activity)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val video = VideoView(activity)
        val frame = FrameLayout(activity)
        frame.setBackgroundColor(Color.BLACK)
        frame.addView(video, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER))
        dialog.setContentView(frame)
        dialog.setOnDismissListener { video.stopPlayback() }
        video.setOnPreparedListener { video.start() }
        video.setOnCompletionListener { dialog.dismiss() }
        video.setOnErrorListener { _, _, _ -> dialog.dismiss()
            true }
        dialog.show()
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        video.setVideoURI(Uri.parse("android.resource://${activity.packageName}/${R.raw.melior_easter_egg}"))
    }
    private enum class Item { APPEARANCE, APP_ICONS, DRAFT_COUNTER, QUIET_COMPOSER, LAB, ANIMATION, SAVED_GLYPH, QUICK_ACCOUNTS, SAVED_MESSAGES, PHONE_SPOILER, ID_SPOILER, USERNAME_SPOILER, OTHER_PROFILES, SHVIN, DEVICE, SOURCE_CODE, CHATS, PRIVACY, BADGES, TOOLS, UPDATES, CHECK, AUTOMATIC, WIFI, HISTORY, CACHE, SESSIONS, PROXIES, OS_SETTINGS, REPORT, SECURITY_TIMER }

    override fun getTitle(): String = getString(when (section) {
        "chats" -> R.string.MeliorChatsSection
        "privacy" -> R.string.PrivacySettings
        "tools" -> R.string.MeliorTools
        "updates" -> R.string.UpdateApp
        else -> R.string.MeliorSettings
    })

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        if (section == "chats") {
            items.add(UItem.asHeader(getString(R.string.MeliorChatsSection)))
            items.add(uCheck(Item.QUICK_ACCOUNTS, getString(R.string.MeliorSwitchAccount), meliorQuickAccounts, subtext = getString(R.string.MeliorQuickAccountsInfo)))
            items.add(uCheck(Item.SAVED_MESSAGES, getString(R.string.MeliorSettingsSavedMessages), meliorSettingsSavedMessages,
                subtext = getString(R.string.MeliorSettingsSavedMessagesInfo)))
            if (meliorSettingsSavedMessages) {
                items.add(uButton(Item.SAVED_GLYPH, getString(R.string.MeliorSavedGlyph),
                    subtext = getString(R.string.MeliorSavedGlyphInfo)))
            }
            items.add(uCheck(Item.DRAFT_COUNTER, getString(R.string.MeliorDraftCounter), meliorDraftCounter,
                subtext = getString(R.string.MeliorDraftCounterInfo)))
            items.add(uCheck(Item.QUIET_COMPOSER, getString(R.string.MeliorQuietComposer), meliorQuietComposer,
                subtext = getString(R.string.MeliorQuietComposerInfo)))
            items.add(UItem.asShadow())

            return
        }
        if (section == "privacy") {
            items.add(UItem.asHeader(getString(R.string.PrivacySettings)))
            items.add(uCheck(Item.PHONE_SPOILER, getString(R.string.MeliorSpoilerPhone), meliorSpoilerPhone, subtext = getString(R.string.MeliorSpoilerPhoneHelp)))
            items.add(uCheck(Item.ID_SPOILER, getString(R.string.MeliorSpoilerId), meliorSpoilerId, subtext = getString(R.string.MeliorSpoilerIdHelp)))
            items.add(uCheck(Item.USERNAME_SPOILER, getString(R.string.MeliorSpoilerUsername), meliorSpoilerUsername, subtext = getString(R.string.MeliorSpoilerUsernameHelp)))
            items.add(uCheck(Item.OTHER_PROFILES, getString(R.string.MeliorSpoilersInOtherProfiles), meliorSpoilersInOtherProfiles, subtext = getString(R.string.MeliorSpoilersInOtherProfilesHelp)))
            items.add(UItem.asShadow(getString(R.string.MeliorProfileSpoilerInfo)))

            if (com.exteragram.messenger.meliorSpoilerPhone || com.exteragram.messenger.meliorSpoilerUsername)
                items.add(uCheck(Item.SECURITY_TIMER, getString(R.string.MeliorPrivacyTimer), com.exteragram.messenger.meliorPrivacyTimer))
            return
        }
        if (section == "tools") {
            items.add(UItem.asHeader(getString(R.string.MeliorTools)))
            val storage = android.os.StatFs(context.filesDir.absolutePath)
            items.add(uButton(Item.CACHE, getString(R.string.StorageUsage), R.drawable.msg_media,
                subtext = getString(R.string.MeliorAvailableSpace) + " " + android.text.format.Formatter.formatFileSize(context, storage.availableBytes)))
            items.add(uButton(Item.SESSIONS, getString(R.string.SessionsTitle), R.drawable.msg_settings))
            items.add(uButton(Item.PROXIES, getString(R.string.ProxySettings), R.drawable.msg_link2))
            items.add(uButton(Item.OS_SETTINGS, getString(R.string.MeliorSystemSettings), R.drawable.msg_settings))
            items.add(uButton(Item.REPORT, getString(R.string.MeliorCopyReport), R.drawable.msg_info,
                subtext = getString(R.string.MeliorReportInfo)))
            return
        }
        if (section == "updates") {
            items.add(UItem.asHeader("meliorGram " + BuildConfig.MELIOR_VERSION_NAME))
            items.add(uButton(Item.CHECK, getString(R.string.MeliorCheckNow), R.drawable.msg_download))
            items.add(uCheck(Item.AUTOMATIC, getString(R.string.MeliorAutoUpdates), com.exteragram.messenger.meliorAutoUpdate))
            if (com.exteragram.messenger.meliorAutoUpdate)
                items.add(uCheck(Item.WIFI, getString(R.string.MeliorUnmeteredUpdates), com.exteragram.messenger.meliorUnmeteredUpdates))
            items.add(uButton(Item.HISTORY, getString(R.string.MeliorReleaseHistory), R.drawable.msg_link2))
            return
        }
        items.add(UItem.asCustomShadow(HeaderSettingsCell(context, true), 198))
        items.add(UItem.asHeader(getString(R.string.Categories)))
        items.add(uButton(Item.APPEARANCE, getString(R.string.MeliorInterface), R.drawable.msg_theme))
        items.add(uButton(Item.APP_ICONS, getString(R.string.AppIcon), R.drawable.melior_settings))
        items.add(uButton(Item.CHATS, getString(R.string.MeliorChatsSection), R.drawable.msg_discussion))
        items.add(uButton(Item.PRIVACY, getString(R.string.PrivacySettings), R.drawable.melior_privacy))
        items.add(uButton(Item.BADGES, getString(R.string.MeliorCertificates), R.drawable.msg_info))
        items.add(uButton(Item.TOOLS, getString(R.string.MeliorTools), R.drawable.msg_settings))
        items.add(uButton(Item.UPDATES, getString(R.string.UpdateApp), R.drawable.msg_download))
        items.add(UItem.asShadow())
        items.add(UItem.asHeader(getString(R.string.MeliorExtras)))
        items.add(uButton(Item.ANIMATION, getString(R.string.MeliorMotionTitle), R.drawable.melior_appearance,
            subtext = getString(R.string.MeliorMotionInfo)))
        items.add(uButton(Item.LAB, getString(R.string.MeliorPlayground), R.drawable.melior_shvin_icon,
            subtext = getString(R.string.MeliorLabInfo)))
        items.add(uButton(Item.SHVIN, getString(R.string.MeliorShvin), R.drawable.melior_shvin_icon))
        items.add(uButton(Item.DEVICE, getString(R.string.MeliorDevice), R.drawable.msg_info, value = deviceName()))
        items.add(uButton(Item.SOURCE_CODE, getString(R.string.SourceCode), R.drawable.msg_link2))
        items.add(UItem.asShadow(formatString(R.string.MeliorVersion, BuildConfig.MELIOR_VERSION_NAME)))
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        when (Item.entries.getOrNull(item.id - 1)) {
            Item.BADGES -> presentFragment(MeliorCertificateActivity())
            Item.CHATS, Item.PRIVACY, Item.TOOLS, Item.UPDATES ->
                presentFragment(MeliorSettingsActivity(false, Item.entries[item.id - 1].name.lowercase(java.util.Locale.ROOT)))
            Item.SECURITY_TIMER -> toggleBooleanSettingAndRefresh(item) { com.exteragram.messenger.meliorPrivacyTimer = it }
            Item.CHECK -> (parentActivity as? org.telegram.ui.LaunchActivity)?.checkAppUpdate(true)
            Item.AUTOMATIC -> toggleBooleanSettingAndRefresh(item) { com.exteragram.messenger.meliorAutoUpdate = it }
            Item.WIFI -> toggleBooleanSettingAndRefresh(item) { com.exteragram.messenger.meliorUnmeteredUpdates = it }
            Item.HISTORY -> Browser.openUrl(parentActivity, org.telegram.messenger.BuildVars.GITHUB_APP_URL)
            Item.CACHE -> presentFragment(org.telegram.ui.CacheControlActivity())
            Item.SESSIONS -> presentFragment(org.telegram.ui.SessionsActivity(0))
            Item.PROXIES -> presentFragment(org.telegram.ui.ProxyListActivity())
            Item.OS_SETTINGS -> parentActivity?.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + context.packageName)))
            Item.REPORT -> {
                val text = listOf("meliorGram " + BuildConfig.MELIOR_VERSION_NAME, deviceName(), "Android " + Build.VERSION.RELEASE,
                    "API " + Build.VERSION.SDK_INT, Build.SUPPORTED_ABIS.joinToString(),
                    "Material You = " + com.exteragram.messenger.meliorMaterialEnabled(),
                    "Liquid Glass = " + com.exteragram.messenger.meliorDockEnabled(),
                    "Legacy = " + com.exteragram.messenger.meliorLegacyInterface).joinToString("\n")
                if (AndroidUtilities.addToClipboard(text)) BulletinFactory.of(this).createSimpleBulletin(R.raw.info, getString(R.string.TextCopied)).show()
            }
            Item.APPEARANCE -> presentFragment(MeliorAppearanceActivity())
            Item.APP_ICONS -> presentFragment(AppIconsActivity(true))
            Item.QUICK_ACCOUNTS -> toggleBooleanSettingAndRefresh(item) { meliorQuickAccounts = it }
            Item.SAVED_MESSAGES -> toggleBooleanSettingAndRefresh(item) { meliorSettingsSavedMessages = it }
            Item.DRAFT_COUNTER -> toggleBooleanSettingAndRefresh(item) { meliorDraftCounter = it }
            Item.QUIET_COMPOSER -> toggleBooleanSettingAndRefresh(item) { meliorQuietComposer = it }
            Item.PHONE_SPOILER -> toggleBooleanSettingAndRefresh(item) {
                meliorSpoilerPhone = it
                notificationCenter.postNotificationName(NotificationCenter.mainUserInfoChanged)
            }
            Item.ID_SPOILER -> toggleBooleanSettingAndRefresh(item) { meliorSpoilerId = it }
            Item.USERNAME_SPOILER -> toggleBooleanSettingAndRefresh(item) {
                meliorSpoilerUsername = it
                notificationCenter.postNotificationName(NotificationCenter.mainUserInfoChanged)
            }
            Item.OTHER_PROFILES -> toggleBooleanSettingAndRefresh(item) { meliorSpoilersInOtherProfiles = it }
            Item.ANIMATION -> presentFragment(MeliorMotionActivity())
            Item.LAB -> presentFragment(MeliorPlaygroundActivity())
            Item.SAVED_GLYPH -> {
                val glyphs = listOf("BOOKMARK", "FILLED", "TELEGRAM")
                val names = listOf(R.string.MeliorGlyphOutline, R.string.MeliorGlyphFilled, R.string.MeliorGlyphTelegram)
                showListDialog(item, names.map { getString(it) }.toTypedArray(), getString(R.string.MeliorSavedGlyph),
                    glyphs.indexOf(meliorSavedGlyph).coerceAtLeast(0)) { meliorSavedGlyph = glyphs[it] }
            }
            Item.SHVIN -> presentFragment(MeliorShvinActivity())
            Item.DEVICE -> {
                val info = deviceName() + " · Android " + Build.VERSION.RELEASE
                if (AndroidUtilities.addToClipboard(info)) {
                    BulletinFactory.of(this).createSimpleBulletin(R.raw.info, getString(R.string.TextCopied)).show()
                }
            }
            Item.SOURCE_CODE -> Browser.openUrl(parentActivity, "https://github.com/mezz-software/meliorGram")
            null -> Unit
        }
    }

    private fun deviceName(): String {
        val model = Build.MODEL.orEmpty().trim()
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        if (manufacturer.isEmpty() || model.startsWith(manufacturer, ignoreCase = true)) return model
        return "$manufacturer $model".trim()
    }

    private companion object {
        var settingsTaps = 0
    }
}

private class MeliorShvinActivity : MeliorPreferencesActivity() {
    private enum class Item { WINTER }
    private var shvinImage: ImageView? = null

    override fun getTitle(): String = getString(R.string.MeliorShvin)

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        val shvin = (shvinImage ?: ImageView(context).also { shvinImage = it }).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageResource(meliorShvinDrawable())
            val padding = AndroidUtilities.dp(16f)
            setPadding(padding, padding, padding, padding)
            contentDescription = getString(R.string.MeliorShvin)
        }
        items.add(uCheck(Item.WINTER, getString(R.string.MeliorWinterShvin), meliorWinterShvin))
        items.add(UItem.asCustom(shvin, 320))
        items.add(UItem.asShadow(getString(R.string.MeliorShvinCaption)))
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        if (item.id == Item.WINTER.ordinal + 1) {
            toggleBooleanSettingAndRefresh(item) {
                meliorWinterShvin = it
                shvinImage?.setImageResource(meliorShvinDrawable())
            }
        }
    }
}
