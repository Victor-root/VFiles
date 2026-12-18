/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.parcelize.Parcelize
import me.zhanghai.android.files.R
import me.zhanghai.android.files.app.Destination
import me.zhanghai.android.files.app.LocalNavigator
import me.zhanghai.android.files.navigation.NAVIGATION_DRAWER_WIDTH
import me.zhanghai.android.files.navigation.NavigationDrawerContent
import me.zhanghai.android.files.navigation.NavigationModalDrawer
import me.zhanghai.android.files.navigation.SidebarEntries
import me.zhanghai.android.files.navigation.SidebarEntry
import me.zhanghai.android.files.navigation.StandardDirectory
import me.zhanghai.android.files.navigation.getExternalStorageDirectory
import me.zhanghai.android.files.storage.AddStorageDestination
import me.zhanghai.android.files.storage.DeviceStorage
import me.zhanghai.android.files.storage.Storages
import me.zhanghai.android.files.theme.LocalAppColors
import me.zhanghai.android.files.ui.AppScaffold
import me.zhanghai.android.files.ui.ReorderDragHandle
import me.zhanghai.android.files.ui.ReorderableItemFocus
import me.zhanghai.android.files.ui.ReorderableListState
import me.zhanghai.android.files.ui.rememberReorderableListState
import me.zhanghai.android.files.ui.reorderDragHandleFocus
import me.zhanghai.android.files.ui.reorderableItem
import me.zhanghai.android.files.ui.reorderableItemControlFocus
import me.zhanghai.android.files.ui.reorderableItemFocus

@Parcelize
data object SidebarDestination : Destination {
    @Composable
    override fun Content() {
        SidebarScreen()
    }
}

/**
 * The bookmarks, standard folders, storages and adding one of the sidebar, shown or hidden and in
 * any order, with the sidebar itself next to them where the screen is large enough, or opening over
 * them from the app bar otherwise.
 */
@Composable
private fun SidebarScreen() {
    val configuration = LocalConfiguration.current
    val hasPreview = configuration.smallestScreenWidthDp >= 600 &&
        configuration.screenWidthDp.dp >= PREVIEW_MIN_SCREEN_WIDTH
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    NavigationModalDrawer(
        drawerState = drawerState,
        drawerContent = { modifier, contentPadding -> SidebarContent(modifier, contentPadding) },
        // Swiping from the edge would get in the way of dragging the entries.
        gesturesEnabled = false
    ) {
        AppScaffold(
            title = stringResource(R.string.settings_sidebar_title),
            actions = {
                if (!hasPreview) {
                    IconButton(onClick = { coroutineScope.launch { drawerState.open() } }) {
                        Icon(
                            painter = painterResource(R.drawable.sidebar_icon_white_24dp),
                            contentDescription = stringResource(R.string.settings_sidebar_preview)
                        )
                    }
                }
            }
        ) { contentPadding ->
            if (hasPreview) {
                val layoutDirection = LocalLayoutDirection.current
                Row(modifier = Modifier.fillMaxSize()) {
                    SidebarEntryList(
                        contentPadding = PaddingValues(
                            start = contentPadding.calculateStartPadding(layoutDirection),
                            top = contentPadding.calculateTopPadding(),
                            bottom = contentPadding.calculateBottomPadding()
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    SidebarPreview(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(
                                top = contentPadding.calculateTopPadding(),
                                end = contentPadding.calculateEndPadding(layoutDirection),
                                bottom = contentPadding.calculateBottomPadding()
                            )
                    )
                }
            } else {
                SidebarEntryList(contentPadding = contentPadding, modifier = Modifier.fillMaxSize())
            }
        }
    }
    BackHandler(enabled = drawerState.isOpen) { coroutineScope.launch { drawerState.close() } }
}

@Composable
private fun SidebarEntryList(contentPadding: PaddingValues, modifier: Modifier = Modifier) {
    val navigator = LocalNavigator.current
    val entries by SidebarEntries.flow.collectAsState()
    val listFocusRequester = remember { FocusRequester() }
    val layoutDirection = LocalLayoutDirection.current
    Box(modifier = modifier) {
        val lazyListState = rememberLazyListState()
        val reorderableListState = rememberReorderableListState(lazyListState, SidebarEntries::move)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(listFocusRequester)
                .focusRestorer(),
            state = lazyListState,
            // Leaves room for the floating action button below the last item.
            contentPadding = PaddingValues(
                start = contentPadding.calculateStartPadding(layoutDirection),
                top = contentPadding.calculateTopPadding(),
                end = contentPadding.calculateEndPadding(layoutDirection),
                bottom = contentPadding.calculateBottomPadding() + 88.dp
            )
        ) {
            items(entries, key = { it.key }) { entry ->
                val isDragged = reorderableListState.draggedItemKey == entry.key
                // The dragged item follows the finger instead.
                val itemModifier = if (isDragged) Modifier else Modifier.animateItem()
                when (entry) {
                    is SidebarEntry.BookmarksEntry ->
                        BookmarksRow(entry, reorderableListState, itemModifier)
                    is SidebarEntry.StandardDirectoryEntry ->
                        StandardDirectoryRow(entry, reorderableListState, itemModifier)
                    is SidebarEntry.StorageEntry ->
                        StorageRow(entry, reorderableListState, itemModifier)
                    is SidebarEntry.AddStorageEntry ->
                        AddStorageRow(entry, reorderableListState, itemModifier)
                }
            }
        }
        FloatingActionButton(
            onClick = { navigator.navigate(AddStorageDestination) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = contentPadding.calculateEndPadding(layoutDirection) + 16.dp,
                    bottom = contentPadding.calculateBottomPadding() + 16.dp
                )
                .focusProperties {
                    if (entries.isNotEmpty()) {
                        up = listFocusRequester
                    }
                }
        ) {
            Icon(
                painter = painterResource(R.drawable.add_icon_white_24dp),
                contentDescription = stringResource(R.string.storage_add_storage_title)
            )
        }
    }
}

@Composable
private fun BookmarksRow(
    entry: SidebarEntry.BookmarksEntry,
    reorderableListState: ReorderableListState,
    modifier: Modifier = Modifier
) {
    val navigator = LocalNavigator.current
    val bookmarkDirectories by Settings.BOOKMARK_DIRECTORIES.flow.collectAsState()
    SidebarEntryRow(
        key = entry.key,
        title = entry.getName(LocalContext.current),
        summary = bookmarkDirectories.map { it.name }.formatListOr(
            stringResource(R.string.settings_bookmark_directories_summary_empty)
        ),
        iconRes = R.drawable.bookmark_icon_white_24dp,
        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
        isShown = entry.isShown,
        onShownChange = { Settings.SIDEBAR_BOOKMARKS_SHOWN.putValue(it) },
        onClick = { navigator.navigate(BookmarkDirectoryListDestination) },
        reorderableListState = reorderableListState,
        modifier = modifier
    )
}

@Composable
private fun StandardDirectoryRow(
    entry: SidebarEntry.StandardDirectoryEntry,
    reorderableListState: ReorderableListState,
    modifier: Modifier = Modifier
) {
    val standardDirectory = entry.standardDirectory
    val isDark = LocalAppColors.current.isDark
    SidebarEntryRow(
        key = entry.key,
        title = entry.getName(LocalContext.current),
        summary = when {
            standardDirectory.isGallery ->
                stringResource(R.string.settings_standard_directory_gallery_summary)
            standardDirectory.isMusic ->
                stringResource(R.string.settings_standard_directory_music_summary)
            else -> getExternalStorageDirectory(standardDirectory.relativePath)
        },
        iconRes = standardDirectory.iconRes,
        // The colors of the sidebar.
        iconTint = standardDirectory.iconColor?.getColor(isDark)
            ?: MaterialTheme.colorScheme.onSurfaceVariant,
        isShown = entry.isShown,
        onShownChange = null,
        onClick = { setStandardDirectoryEnabled(standardDirectory, !standardDirectory.isEnabled) },
        reorderableListState = reorderableListState,
        modifier = modifier
    )
}

@Composable
private fun StorageRow(
    entry: SidebarEntry.StorageEntry,
    reorderableListState: ReorderableListState,
    modifier: Modifier = Modifier
) {
    val navigator = LocalNavigator.current
    val storage = entry.storage
    SidebarEntryRow(
        key = entry.key,
        title = entry.getName(LocalContext.current),
        summary = storage.description,
        iconRes = storage.iconRes,
        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
        // Only the storages of the device can be hidden, the others are removed instead.
        isShown = if (storage is DeviceStorage) entry.isShown else null,
        onShownChange = if (storage is DeviceStorage) {
            { Storages.replace(storage.copy_(isVisible = it)) }
        } else {
            null
        },
        onClick = { navigator.navigate(storage.createEditDestination()) },
        reorderableListState = reorderableListState,
        modifier = modifier
    )
}

@Composable
private fun AddStorageRow(
    entry: SidebarEntry.AddStorageEntry,
    reorderableListState: ReorderableListState,
    modifier: Modifier = Modifier
) {
    val navigator = LocalNavigator.current
    SidebarEntryRow(
        key = entry.key,
        title = entry.getName(LocalContext.current),
        summary = stringResource(R.string.settings_sidebar_add_storage_summary),
        iconRes = R.drawable.add_icon_white_24dp,
        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
        isShown = entry.isShown,
        onShownChange = { Settings.SIDEBAR_ADD_STORAGE_SHOWN.putValue(it) },
        onClick = { navigator.navigate(AddStorageDestination) },
        reorderableListState = reorderableListState,
        modifier = modifier
    )
}

/**
 * A row with a handle to reorder it, and a switch for whether it's shown in the sidebar unless
 * [isShown] is null. The switch follows the row, unless [onShownChange] makes it a control of its
 * own.
 */
@Composable
private fun SidebarEntryRow(
    key: String,
    title: String,
    summary: String,
    iconRes: Int,
    iconTint: Color,
    isShown: Boolean?,
    onShownChange: ((Boolean) -> Unit)?,
    onClick: () -> Unit,
    reorderableListState: ReorderableListState,
    modifier: Modifier = Modifier
) {
    val focus = remember(onShownChange != null) { ReorderableItemFocus(onShownChange != null) }
    ListItem(
        headlineContent = { Text(text = title, overflow = TextOverflow.Ellipsis, maxLines = 1) },
        modifier = modifier
            .reorderableItem(reorderableListState, key)
            .reorderableItemFocus(focus)
            .clickable(onClick = onClick),
        supportingContent = {
            Text(text = summary, overflow = TextOverflow.Ellipsis, maxLines = 2)
        },
        leadingContent = {
            Icon(painter = painterResource(iconRes), contentDescription = null, tint = iconTint)
        },
        trailingContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isShown != null) {
                    Switch(
                        checked = isShown,
                        onCheckedChange = onShownChange,
                        modifier = if (onShownChange != null) {
                            Modifier.reorderableItemControlFocus(focus)
                        } else {
                            Modifier
                        }
                    )
                }
                ReorderDragHandle(
                    state = reorderableListState,
                    key = key,
                    modifier = Modifier.reorderDragHandleFocus(focus)
                )
            }
        }
    )
}

private fun setStandardDirectoryEnabled(standardDirectory: StandardDirectory, isEnabled: Boolean) {
    val settingsList = Settings.STANDARD_DIRECTORY_SETTINGS.value.toMutableList()
    val index = settingsList.indexOfFirst { it.id == standardDirectory.key }
    if (index != -1) {
        settingsList[index] = settingsList[index].copy(isEnabled = isEnabled)
    } else {
        settingsList += standardDirectory.toSettings().copy(isEnabled = isEnabled)
    }
    Settings.STANDARD_DIRECTORY_SETTINGS.putValue(settingsList)
}

/** The sidebar as it is, which can't be used, on the default folder where the app opens. */
@Composable
private fun SidebarContent(modifier: Modifier, contentPadding: PaddingValues) {
    val defaultDirectory by Settings.FILE_LIST_DEFAULT_DIRECTORY.flow.collectAsState()
    NavigationDrawerContent(
        currentPath = defaultDirectory,
        onNavigateTo = {},
        onNavigateToRoot = {},
        onCloseDrawer = {},
        subtitleKey = null,
        focusCheckedItemRequest = 0,
        isShown = true,
        modifier = modifier,
        contentPadding = contentPadding,
        isReadOnly = true
    )
}

/** The sidebar in a frame. */
@Composable
private fun SidebarPreview(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .width(NAVIGATION_DRAWER_WIDTH + PREVIEW_PADDING * 2)
            .padding(horizontal = PREVIEW_PADDING)
    ) {
        Text(
            text = stringResource(R.string.settings_sidebar_preview),
            modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 12.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.titleSmall
        )
        Surface(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = PREVIEW_PADDING)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, PREVIEW_SHAPE),
            shape = PREVIEW_SHAPE,
            color = MaterialTheme.colorScheme.surface
        ) {
            SidebarContent(Modifier.fillMaxSize(), PaddingValues())
        }
    }
}

// Enough for the list and the preview of the sidebar side by side, like a tablet in portrait.
private val PREVIEW_MIN_SCREEN_WIDTH = 720.dp
private val PREVIEW_PADDING = 24.dp
private val PREVIEW_SHAPE = RoundedCornerShape(28.dp)
