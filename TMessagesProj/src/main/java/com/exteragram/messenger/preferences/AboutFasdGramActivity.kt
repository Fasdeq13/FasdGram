package com.exteragram.messenger.preferences

import android.view.View
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.R
import org.telegram.messenger.browser.Browser
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.util.ArrayList

class AboutFasdGramActivity : BasePreferencesActivity() {
    private enum class Row {
        UPSTREAM, AUTHOR, SOURCE;
        val id: Int get() = ordinal + 1
    }

    override fun getTitle() = getString(R.string.FasdAbout)

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(uButton(Row.UPSTREAM, getString(R.string.FasdBasedOn), R.drawable.msg_copy))
        items.add(uButton(Row.AUTHOR, getString(R.string.FasdAuthor), R.drawable.msg_openprofile, value = "Fasdeq13"))
        items.add(uButton(Row.SOURCE, getString(R.string.FasdSource), R.drawable.msg_copy,
            subtext = "github.com/Fasdeq13/FasdGram", showDivider = false))
        items.add(UItem.asShadow())
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        val url = when (item.id) {
            Row.UPSTREAM.id -> "https://github.com/exteraSquad/exteraGram"
            Row.SOURCE.id -> "https://github.com/Fasdeq13/FasdGram"
            else -> return
        }
        Browser.openUrl(parentActivity, url)
    }
}
