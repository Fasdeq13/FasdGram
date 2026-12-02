package com.exteragram.messenger.plugins

import android.util.AtomicFile
import android.widget.Toast
import com.exteragram.messenger.editor
import com.exteragram.messenger.pluginsEngine
import com.exteragram.messenger.pluginsSafeMode
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.FileLog
import org.telegram.messenger.FasdSafeMode
import org.telegram.messenger.LocaleController
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import java.io.File

object BundledPlugins {
    const val EXPRESSIVE = "material_expressive"
    const val AYU = "re_extera_dex"
    private val ids = setOf(EXPRESSIVE, AYU)

    fun isBundled(id: String) = id in ids

    fun enabled(id: String): Boolean = PluginsController.getInstance().plugins[id]?.isEnabled() == true

    fun requested(id: String): Boolean = PluginsController.getInstance().preferences
        .getBoolean(PluginsController.PREF_PLUGIN_ENABLED_KEY_PREFIX + id, true)


    internal fun installDefaults(controller: PluginsController) {
        for (id in ids) {
            val path = File(controller.pluginsDir, "$id.py")
            if (path.exists()) continue

            val key = PluginsController.PREF_PLUGIN_ENABLED_KEY_PREFIX + id
            val file = AtomicFile(path)
            runCatching {
                ApplicationLoader.applicationContext.assets.open("fasd_plugins/$id.plugin").use { input ->
                    val output = file.startWrite()
                    try {
                        input.copyTo(output)
                        val preferences = controller.preferences
                        if (!preferences.contains(key) && !preferences.edit().putBoolean(key, true).commit()) {
                            error("Unable to persist the built-in plugin setting")
                        }
                        file.finishWrite(output)
                    } catch (failure: Exception) {
                        file.failWrite(output)
                        throw failure
                    }
                }
            }.onFailure { FileLog.e(it) }
        }
    }

    fun open(fragment: BaseFragment, id: String) {
        if (!isBundled(id)) return
        if (enabled(id)) {
            openSettings(fragment, id)
        } else {
            setEnabled(fragment, id, true) {
                if (enabled(id) && !fragment.isPaused) openSettings(fragment, id)
            }
        }
    }

    private fun openSettings(fragment: BaseFragment, id: String) {
        val engine = PluginsController.getInstance().getPluginEngine(id) ?: return
        if (id == AYU && engine is PythonPluginsEngine) {
            PluginsController.runOnPluginsQueue {
                if (!PluginsController.getInstance().isPluginActive(id)) return@runOnPluginsQueue
                val opened = runCatching {
                    val loader = engine.pluginInstances[id]?.get("loader") ?: return@runCatching false
                    loader.callAttrThrows("call", "showSettings")
                    true
                }.getOrDefault(false)
                if (!opened) AndroidUtilities.runOnUIThread {
                    if (!fragment.isPaused && !fragment.isFinished) engine.openPluginSettings(id, fragment)
                }
            }
        } else {
            engine.openPluginSettings(id, fragment)
        }
    }

    fun setEnabled(fragment: BaseFragment, id: String, enabled: Boolean, done: () -> Unit) {
        if (!isBundled(id)) return
        val context = fragment.context ?: return
        val controller = PluginsController.getInstance()
        if (!pluginsEngine || pluginsSafeMode || FasdSafeMode.isActive()) {
            if (!enabled) {
                controller.preferences.edit()
                    .putBoolean(PluginsController.PREF_PLUGIN_ENABLED_KEY_PREFIX + id, false).apply()
                done()
                return
            }
            if (FasdSafeMode.isActive()) {
                AlertDialog.Builder(context, fragment.resourceProvider)
                    .setMessage(getString(R.string.FasdBundledSafeSession))
                    .setPositiveButton(getString(R.string.OK), null)
                    .show()
                return
            }
            val wasSafe = pluginsSafeMode
            pluginsEngine = true
            pluginsSafeMode = false
            editor.putBoolean("pluginsEngine", true).putBoolean("pluginsSafeMode", false).apply()
            controller.preferences.edit().remove("crashed_plugin_id").apply()
            val resume = Runnable {
                AndroidUtilities.runOnUIThread {
                    if (!fragment.isFinished && !fragment.isPaused) setEnabled(fragment, id, true, done)
                }
            }
            if (wasSafe) controller.shutdown { controller.init(false, resume) }
            else controller.init(false, resume)
            return
        }
        var attempts = 0
        val waitForPlugin = object : Runnable {
            override fun run() {
                if (fragment.isFinished || fragment.parentActivity == null) return
                if (controller.initializationFinished() && controller.plugins.containsKey(id)) {
                    controller.setPluginEnabled(id, enabled) { failure ->
                        AndroidUtilities.runOnUIThread {
                            if (!failure.isNullOrEmpty()) Toast.makeText(context, failure, Toast.LENGTH_LONG).show()
                            done()
                        }
                    }
                } else if (!controller.initializationFinished() && ++attempts < 64) {
                    AndroidUtilities.runOnUIThread(this, 125)
                } else {
                    controller.preferences.edit()
                        .putBoolean(PluginsController.PREF_PLUGIN_ENABLED_KEY_PREFIX + id, enabled).apply()
                    if (enabled) {
                        Toast.makeText(context, getString(R.string.PluginsPySdkStartFailed), Toast.LENGTH_LONG).show()
                    }
                    done()
                }
            }
        }
        waitForPlugin.run()
    }
}
