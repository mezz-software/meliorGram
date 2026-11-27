package com.exteragram.messenger.preferences

import android.view.View
import com.exteragram.messenger.preferences.components.BadgePreviewCell
import org.telegram.messenger.BuildConfig
import org.telegram.messenger.LocaleController.formatString
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.R
import org.telegram.messenger.browser.Browser
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter

class MeliorSettingsActivity : BasePreferencesActivity() {

    private enum class Item {
        SOURCE_CODE,
        UPSTREAM,
    }

    override fun getTitle(): String = getString(R.string.MeliorSettings)

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asHeader(getString(R.string.MeliorBadgePreview)))
        items.add(BadgePreviewCell.Factory.of(R.drawable.melior_badge_supporter, getString(R.string.MeliorBadgeSupporter)))
        items.add(BadgePreviewCell.Factory.of(R.drawable.melior_badge_developer, getString(R.string.MeliorBadgeDeveloper)))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader(getString(R.string.exteraAppName)))
        items.add(uButton(Item.SOURCE_CODE, getString(R.string.SourceCode), R.drawable.msg_link2))
        items.add(uButton(Item.UPSTREAM, getString(R.string.MeliorUpstream), R.drawable.msg_info))
        items.add(UItem.asShadow(formatString(R.string.MeliorVersion, BuildConfig.MELIOR_VERSION_NAME)))
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        when (Item.entries.getOrNull(item.id - 1)) {
            Item.SOURCE_CODE -> Browser.openUrl(parentActivity, "https://github.com/sergo-linux/exteraGram/tree/client")
            Item.UPSTREAM -> Browser.openUrl(parentActivity, "https://github.com/exteraSquad/exteraGram")
            null -> Unit
        }
    }
}
