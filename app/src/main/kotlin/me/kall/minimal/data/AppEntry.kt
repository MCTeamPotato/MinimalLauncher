package me.kall.minimal.data

import android.graphics.drawable.Drawable
import me.kall.minimal.core.AppLike

data class AppEntry(
    override val label: String,
    override val packageName: String,
    val activityName: String,
    val icon: Drawable,
    val isSystemApp: Boolean,
    override val pinyinFull: String = "",
    override val pinyinInitials: String = "",
) : AppLike {
    override val key: String
        get() = "$packageName/$activityName"
}
