package com.exteragram.messenger.preferences.components

import android.content.Context
import android.view.View
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Cells.TextCell
import org.telegram.ui.Components.RecyclerListView
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import org.telegram.ui.Components.UniversalRecyclerView

internal class BadgePreviewCell(context: Context, resourcesProvider: Theme.ResourcesProvider?) :
    TextCell(context, resourcesProvider) {

    class Factory : UItem.UItemFactory<BadgePreviewCell>() {

        override fun createView(
            context: Context,
            listView: RecyclerListView?,
            currentAccount: Int,
            classGuid: Int,
            resourcesProvider: Theme.ResourcesProvider?,
        ): BadgePreviewCell = BadgePreviewCell(context, resourcesProvider)

        override fun bindView(
            view: View,
            item: UItem,
            divider: Boolean,
            adapter: UniversalAdapter?,
            listView: UniversalRecyclerView?,
        ) {
            (view as BadgePreviewCell).apply {
                setTextAndIcon(item.text, item.iconResId, divider)
                setColors(Theme.key_profile_verifiedBackground, Theme.key_windowBackgroundWhiteBlackText)
            }
        }

        override fun isClickable(): Boolean = false

        companion object {
            init {
                setup(Factory())
            }

            fun of(iconRes: Int, label: CharSequence): UItem =
                UItem.ofFactory(Factory::class.java).apply {
                    id = iconRes
                    iconResId = iconRes
                    text = label
                }
        }
    }
}
