package me.kall.minimal.data

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.util.Log
import org.xmlpull.v1.XmlPullParser

object IconPackStore {
    private const val TAG = "IconPackStore"
    private const val PREFS = "minimal_launcher_icons"
    private const val KEY_PACK = "icon_pack"

    private val PACK_ACTIONS = listOf(
        "org.adw.launcher.THEMES",
        "com.gau.go.launcherex.theme",
        "com.novalauncher.THEME",
    )

    data class Pack(val packageName: String, val label: String)

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun selected(context: Context): String? =
        prefs(context).getString(KEY_PACK, null)?.takeIf { it.isNotEmpty() }

    fun setSelected(context: Context, packageName: String?) {
        val editor = prefs(context).edit()
        if (packageName.isNullOrEmpty()) {
            editor.remove(KEY_PACK)
        } else {
            editor.putString(KEY_PACK, packageName)
        }
        editor.apply()
    }

    fun displayName(context: Context, packageName: String?): String {
        if (packageName.isNullOrEmpty()) return "跟随系统"
        return try {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            context.packageManager.getApplicationLabel(info).toString()
        } catch (e: Throwable) {
            packageName
        }
    }

    fun available(context: Context): List<Pack> {
        val pm = context.packageManager
        val names = LinkedHashMap<String, Pack>()
        for (action in PACK_ACTIONS) {
            val list = try {
                pm.queryIntentActivities(Intent(action), 0)
            } catch (e: Throwable) {
                emptyList()
            }
            for (info in list) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg == context.packageName) continue
                if (names.containsKey(pkg)) continue
                val label = try {
                    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                } catch (e: Throwable) {
                    pkg
                }
                names[pkg] = Pack(pkg, label)
            }
        }
        return names.values.sortedBy { it.label.lowercase() }
    }

    fun componentOf(packageName: String, activityName: String): String =
        "ComponentInfo{$packageName/$activityName}"

    fun overridesFor(context: Context, pack: String, components: Set<String>): Map<String, Drawable> {
        if (components.isEmpty()) return emptyMap()
        val resources = try {
            context.packageManager.getResourcesForApplication(pack)
        } catch (e: Throwable) {
            Log.w(TAG, "resources unavailable: " + pack, e)
            return emptyMap()
        }
        val mapping = readAppFilter(resources, pack)
        if (mapping.isEmpty()) return emptyMap()
        val out = HashMap<String, Drawable>()
        for (component in components) {
            val name = mapping[component]
                ?: mapping[component.replace("ComponentInfo{", "").replace("}", "")].orEmpty()
            if (name.isEmpty()) continue
            loadDrawable(resources, pack, name)?.let { out[component] = it }
        }
        return out
    }

    private fun readAppFilter(resources: Resources, pack: String): Map<String, String> {
        val id = resources.getIdentifier("appfilter", "xml", pack)
        if (id == 0) return emptyMap()
        val mapping = HashMap<String, String>()
        try {
            val parser = resources.getXml(id)
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "item") {
                    val component = parser.getAttributeValue(null, "component")
                    val drawable = parser.getAttributeValue(null, "drawable")
                    if (!component.isNullOrEmpty() && !drawable.isNullOrEmpty()) {
                        mapping[component] = drawable
                    }
                }
                event = parser.next()
            }
        } catch (e: Throwable) {
            Log.w(TAG, "appfilter parse failed: " + pack, e)
        }
        return mapping
    }

    private fun loadDrawable(resources: Resources, pack: String, name: String): Drawable? {
        var id = resources.getIdentifier(name, "drawable", pack)
        if (id == 0) id = resources.getIdentifier(name, "mipmap", pack)
        if (id == 0) return null
        return try {
            resources.getDrawable(id, null)
        } catch (e: Throwable) {
            Log.w(TAG, "drawable load failed: " + name, e)
            null
        }
    }
}
