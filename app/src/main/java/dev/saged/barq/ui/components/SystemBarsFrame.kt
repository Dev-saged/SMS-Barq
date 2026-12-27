package dev.saged.barq.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

/**
 * The app stays inside the system's bounds (sajed-brain/features/system-bars.md): a solid band of
 * [statusBand] behind the clock and battery, one of [navBand] behind the navigation buttons or
 * gesture line, and safe margins at the sides in landscape. Everything inside sees those insets as
 * used, so no screen pads for them again; the keyboard pushes only what it covers beyond the bottom
 * band. System icons are dark on a light band and light on a dark one.
 */
@Composable
fun SystemBarsFrame(statusBand: Color, navBand: Color, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    // نافذة حوار كاملة الشاشة لها أشرطتها: ألوان أيقوناتها من هنا، والنشاط يضبط نافذته بنفسه
    val view = LocalView.current
    (view.parent as? DialogWindowProvider)?.window?.let { window ->
        val lightStatus = statusBand.luminance() > 0.5f
        val lightNav = navBand.luminance() > 0.5f
        SideEffect {
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = lightStatus
                isAppearanceLightNavigationBars = lightNav
            }
        }
    }
    Column(modifier.fillMaxSize().background(navBand)) {
        Spacer(
            Modifier.fillMaxWidth().background(statusBand)
                .windowInsetsTopHeight(WindowInsets.statusBars.union(WindowInsets.displayCutout)),
        )
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .consumeWindowInsets(WindowInsets.systemBars.union(WindowInsets.displayCutout)),
            content = content,
        )
        Spacer(Modifier.fillMaxWidth().background(navBand).windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

/** A bottom sheet's content: above the navigation bar, below the status bar when tall, clear of side bars and cut-outs. */
@Composable
fun sheetInsets(): WindowInsets = WindowInsets.safeDrawing
