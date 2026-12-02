package com.exteragram.messenger.plugins

import org.telegram.ui.ActionBar.BaseFragment

object BundledPlugins {
    const val EXPRESSIVE = "material_expressive"
    const val AYU = "re_extera_dex"

    fun requested(id: String): Boolean = false

    fun enabled(id: String) = false
    fun open(fragment: BaseFragment, id: String) = Unit
    fun setEnabled(fragment: BaseFragment, id: String, enabled: Boolean, done: () -> Unit) = Unit
}
