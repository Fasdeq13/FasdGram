/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.preferences

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.exteragram.messenger.ai.ui.activities.AiPreferencesActivity
import com.exteragram.messenger.plugins.BundledPlugins
import com.exteragram.messenger.plugins.PluginsController
import com.exteragram.messenger.plugins.ui.PluginsActivity
import com.exteragram.messenger.preferences.appearance.AppearancePreferencesActivity
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.util.ArrayList

class MainPreferencesActivity : BasePreferencesActivity() {
    private lateinit var dashboard: LinearLayout

    override fun getTitle(): String = getString(R.string.Preferences)

    override fun createView(context: Context): View {
        dashboard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(10), dp(15), dp(12))
        }
        val firstRow = LinearLayout(context)
        firstRow.addView(tile(context, R.string.FasdGeneral, R.string.FasdGeneralDetail, R.drawable.msg_media) {
            presentFragment(GeneralPreferencesActivity())
        }, LinearLayout.LayoutParams(0, dp(142), 1f).apply { marginEnd = dp(5) })
        firstRow.addView(tile(context, R.string.Appearance, 0, R.drawable.msg_theme) {
            presentFragment(AppearancePreferencesActivity())
        }, LinearLayout.LayoutParams(0, dp(142), 1f).apply { marginStart = dp(5) })
        dashboard.addView(firstRow, LinearLayout.LayoutParams(-1, -2))
        if (PluginsController.isPluginEngineSupported()) {
            addTile(context, R.string.FasdAyu, 0, R.drawable.msg_fave) {
                BundledPlugins.open(this, BundledPlugins.AYU)
            }
            addTile(context, R.string.Plugins, R.string.FasdPluginsDetail, R.drawable.msg_plugins) {
                presentFragment(PluginsActivity())
            }
        }
        addTile(context, R.string.FasdAi, R.string.FasdAiDetail, R.drawable.msg_translate) {
            presentFragment(AiPreferencesActivity())
        }
        addTile(context, R.string.FasdAbout, 0, R.drawable.fasd_logo_outline) {
            presentFragment(AboutFasdGramActivity())
        }
        return super.createView(context)
    }

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asCustomShadow(dashboard, -2))
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) = Unit

    private fun addTile(context: Context, title: Int, detail: Int, icon: Int, action: () -> Unit) {
        dashboard.addView(tile(context, title, detail, icon, action),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
    }

    private fun tile(context: Context, title: Int, detail: Int, icon: Int, action: () -> Unit): View {
        val surface = getThemedColor(Theme.key_windowBackgroundWhite)
        val accent = getThemedColor(Theme.key_windowBackgroundWhiteBlueText)
        val textColor = getThemedColor(Theme.key_windowBackgroundWhiteBlackText)
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            minimumHeight = dp(if (detail == 0) 78 else 112)
            setPadding(dp(16), dp(17), dp(16), dp(14))
            background = GradientDrawable().apply {
                cornerRadius = dp(26).toFloat()
                setColor(ColorUtils.blendARGB(surface, accent, .065f))
            }
            foreground = foregroundDrawable(accent)
            isFocusable = true
            setOnClickListener { action() }
            addView(ImageView(context).apply {
                setImageResource(icon)
                setColorFilter(accent)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(dp(24), dp(24)))
            addView(TextView(context).apply {
                text = getString(title)
                setTextColor(textColor)
                setTypeface(AndroidUtilities.bold())
                textSize = 18f
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7) })
            if (detail != 0) {
                addView(TextView(context).apply {
                    text = getString(detail)
                    setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText))
                    textSize = 13f
                    maxLines = 2
                }, LinearLayout.LayoutParams(-1, -2))
            }
        }
    }

    private fun foregroundDrawable(color: Int): android.graphics.drawable.Drawable {
        val mask = GradientDrawable().apply {
            cornerRadius = dp(26).toFloat()
            setColor(android.graphics.Color.WHITE)
        }
        return android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 40)), null, mask
        )
    }

    private fun dp(value: Int) = AndroidUtilities.dp(value.toFloat())
}
