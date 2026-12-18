/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.navigation

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerDefaults
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import kotlinx.coroutines.launch
import me.zhanghai.android.files.settings.Settings
import me.zhanghai.android.files.theme.NavigationBarBackgroundEffect
import me.zhanghai.android.files.theme.StatusBarBackgroundEffect

private val DRAWER_SCREEN_EDGE_MARGIN = 56.dp

/**
 * The drawer over [content], which [drawerContent] fills with the padding it's given. Unless
 * [gesturesEnabled], only a swipe while it's open closes it.
 */
@Composable
fun NavigationModalDrawer(
    drawerState: DrawerState,
    drawerContent: @Composable (Modifier, PaddingValues) -> Unit,
    gesturesEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    // Edge to edge, the items scroll behind the system bars instead of stopping at them.
    val isEdgeToEdge by Settings.EDGE_TO_EDGE.flow.collectAsState()
    val isOpening = drawerState.targetValue == DrawerValue.Open
    if (isOpening) {
        StatusBarBackgroundEffect(MaterialTheme.colorScheme.surface)
        NavigationBarBackgroundEffect(MaterialTheme.colorScheme.surface)
    }
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    ModalNavigationDrawer(
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier
                    .width(min(windowWidth - DRAWER_SCREEN_EDGE_MARGIN, NAVIGATION_DRAWER_WIDTH))
                    // The D-pad stays in the drawer while it's open, and right closes it.
                    .focusProperties { onEnter = { if (!isOpening) cancelFocusChange() } }
                    .focusGroup()
                    .onPreviewKeyEvent {
                        val isRight = it.type == KeyEventType.KeyDown &&
                            it.key == Key.DirectionRight
                        if (isRight) {
                            coroutineScope.launch { drawerState.close() }
                        }
                        isRight
                    },
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                windowInsets = if (isEdgeToEdge) {
                    DrawerDefaults.windowInsets.only(WindowInsetsSides.Start)
                } else {
                    DrawerDefaults.windowInsets
                }
            ) {
                drawerContent(
                    Modifier.fillMaxHeight(),
                    if (isEdgeToEdge) {
                        DrawerDefaults.windowInsets.only(WindowInsetsSides.Vertical)
                            .asPaddingValues()
                    } else {
                        PaddingValues()
                    }
                )
            }
        },
        drawerState = drawerState,
        gesturesEnabled = gesturesEnabled || drawerState.isOpen
    ) {
        Box(
            modifier = Modifier
                .focusProperties { onEnter = { if (isOpening) cancelFocusChange() } }
                .focusGroup()
        ) {
            content()
        }
    }
}
