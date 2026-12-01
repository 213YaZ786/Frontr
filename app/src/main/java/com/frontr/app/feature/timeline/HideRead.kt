package com.frontr.app.feature.timeline

import com.frontr.app.core.model.Post

/**
 * Hide read, kept per feed as NetNewsWire's sidebar items keep their read filter
 * https://raw.githubusercontent.com/Ranchero-Software/NetNewsWire/main/Modules/Account/Sources/Account/SidebarItem.swift#readFiltered
 * not ported: SidebarItem (the protocol: account, ArticleFetcher, DisplayNameProvider, UnreadCountProvider); the
 * sidebarItemID is a feed's folder name here, "" for All
 */
enum class ReadFilterType { read, none, alwaysRead }

/** Every feed starts unfiltered, as a NetNewsWire folder does. */
val defaultReadFilterType: ReadFilterType = ReadFilterType.none

/** [readFilterEnabledTable] is SettingsStore's hideRead, a feed to its choice; a feed absent from it takes the default. */
fun readFiltered(readFilterEnabledTable: Map<String, Boolean>, sidebarItemID: String): Boolean {
    if (defaultReadFilterType == ReadFilterType.alwaysRead) return true
    val readFilterEnabled = readFilterEnabledTable[sidebarItemID]
    return readFilterEnabled ?: (defaultReadFilterType == ReadFilterType.read)
}

/** The posts not in [readSnapshot]: a post marked after the snapshot stays until the next one is taken. */
fun withoutRead(posts: List<Post>, readSnapshot: Set<String>): List<Post> =
    posts.filterNot { it.id in readSnapshot }
