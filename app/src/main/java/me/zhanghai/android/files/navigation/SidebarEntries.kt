/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.navigation

import android.content.Context
import kotlinx.coroutines.flow.StateFlow
import me.zhanghai.android.files.R
import me.zhanghai.android.files.settings.Settings
import me.zhanghai.android.files.storage.Storage
import me.zhanghai.android.files.util.derivedStateFlow

/**
 * The bookmarks, a standard directory or a storage, which are ordered freely among each other in
 * the drawer.
 */
sealed class SidebarEntry {
    abstract val key: String

    abstract val isShown: Boolean

    abstract fun getName(context: Context): String

    /** The bookmarks as a whole, managed on their own. */
    data class BookmarksEntry(override val isShown: Boolean) : SidebarEntry() {
        override val key: String
            get() = "bookmarks"

        override fun getName(context: Context): String =
            context.getString(R.string.settings_bookmark_directories_title)
    }

    class StandardDirectoryEntry(val standardDirectory: StandardDirectory) : SidebarEntry() {
        override val key: String
            get() = "standardDirectory:" + standardDirectory.key

        override val isShown: Boolean
            get() = standardDirectory.isEnabled

        override fun getName(context: Context): String = standardDirectory.getTitle(context)
    }

    class StorageEntry(val storage: Storage) : SidebarEntry() {
        override val key: String
            get() = "storage:" + storage.id

        override val isShown: Boolean
            get() = storage.isVisible

        override fun getName(context: Context): String = storage.getName(context)
    }
}

/** The entries in the order of the drawer, hidden ones included. */
object SidebarEntries {
    val flow: StateFlow<List<SidebarEntry>> = derivedStateFlow(
        Settings.SIDEBAR_BOOKMARKS_SHOWN.flow, Settings.STANDARD_DIRECTORY_SETTINGS.flow,
        Settings.STANDARD_DIRECTORY_ORDER.flow, Settings.STORAGES.flow, Settings.SIDEBAR_ORDER.flow
    ) { sidebarEntries }

    val value: List<SidebarEntry>
        get() = flow.value

    fun move(fromIndex: Int, toIndex: Int) {
        val order = sidebarEntries.mapTo(mutableListOf()) { it.key }
            .apply { add(toIndex, removeAt(fromIndex)) }
        Settings.SIDEBAR_ORDER.putValue(order)
    }
}

// The bookmarks, the standard directories then the storages, until the user orders them.
private val sidebarEntries: List<SidebarEntry>
    get() =
        (listOf(SidebarEntry.BookmarksEntry(Settings.SIDEBAR_BOOKMARKS_SHOWN.value)) +
            standardDirectories.map { SidebarEntry.StandardDirectoryEntry(it) } +
            Settings.STORAGES.value.map { SidebarEntry.StorageEntry(it) })
            .sortedByOrder(Settings.SIDEBAR_ORDER.value) { it.key }

/**
 * In the [order] of keys chosen by the user, with the items added since then after the one before
 * them by default.
 */
internal fun <T : Any> List<T>.sortedByOrder(order: List<String>, key: (T) -> String): List<T> {
    if (order.isEmpty()) {
        return this
    }
    val items = associateBy(key)
    val sortedItems = order.mapNotNullTo(mutableListOf()) { items[it] }
    val orderKeys = order.toSet()
    for ((index, item) in withIndex()) {
        if (key(item) !in orderKeys) {
            val previousIndex = if (index > 0) sortedItems.indexOf(this[index - 1]) else -1
            sortedItems.add(previousIndex + 1, item)
        }
    }
    return sortedItems
}
