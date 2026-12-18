/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.theme

/** When the app bar is neutral instead of in the theme color. */
// Persisted by ordinal, so the order must stay stable.
enum class NeutralAppBar {
    OFF,
    LIGHT,
    DARK,
    ALWAYS;

    fun appliesTo(isDark: Boolean): Boolean =
        when (this) {
            OFF -> false
            LIGHT -> !isDark
            DARK -> isDark
            ALWAYS -> true
        }
}
