package com.exteragram.messenger.preferences.appearance

import android.content.Context
import android.view.View
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.exteragram.messenger.icons.IconManager
import me.weishu.kernelsu.ui.component.FloatingBottomBar
import me.weishu.kernelsu.ui.component.FloatingBottomBarItem
import me.weishu.kernelsu.ui.component.LocalFloatingBottomBarTabScale
import me.weishu.kernelsu.ui.theme.LocalDockDarkTheme
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ImageReceiver
import org.telegram.messenger.LocaleController
import org.telegram.tgnet.TLRPC
import org.telegram.ui.Components.AvatarDrawable
import org.telegram.ui.Components.chat.ViewPositionWatcher
import org.telegram.utils.glass.source.GlassSource
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import java.util.function.IntConsumer
import java.util.function.IntPredicate

@RequiresApi(33)
class MeliorKernelDock(
    context: Context,
    private val root: View,
    private val source: GlassSource,
    private val account: Int,
    private val onSelect: IntConsumer,
    private val onLongPress: IntPredicate,
) {
    data class Tab(val id: Int, val title: String, val icon: Int, val filledIcon: Int)
    private data class Counter(val label: String, val alert: Boolean)
    private data class Palette(val dark: Boolean, val accent: Int, val text: Int, val surface: Int)

    private var tabs by mutableStateOf(emptyList<Tab>())
    private var selection by mutableStateOf(0)
    private var blurEnabled by mutableStateOf(true)
    private var labelsVisible by mutableStateOf(true)
    private var palette by mutableStateOf(Palette(false, 0xff1676d2.toInt(), 0xff171717.toInt(), 0xffeeeeee.toInt()))
    private var user by mutableStateOf<TLRPC.User?>(null, neverEqualPolicy())
    private val counters = mutableStateMapOf<Int, Counter>()
    private val captureBounds = android.graphics.RectF()
    private var captureFrame by mutableStateOf(Unit, neverEqualPolicy())

    val view = ComposeView(context).apply {
        setContent { DockContent() }
    }

    fun updateTabs(items: List<Tab>, selectedPosition: Int, showLabels: Boolean) {
        tabs = items
        selection = selectedPosition
        labelsVisible = showLabels
    }

    fun updateSelection(position: Int) {
        selection = position
    }

    fun hasTab(id: Int) = tabs.any { it.id == id }

    fun updateCounter(id: Int, label: String?, alert: Boolean) {
        if (label == null) counters.remove(id) else counters[id] = Counter(label, alert)
    }

    fun updateUser(profile: TLRPC.User?) {
        user = profile
    }

    fun updateAppearance(dark: Boolean, accent: Int, text: Int, surface: Int, canBlur: Boolean) {
        palette = Palette(dark, accent, text, surface)
        blurEnabled = canBlur
    }

    fun invalidateBackdrop() {
        captureFrame = Unit
    }

    @Composable
    private fun DockContent() {
        val backdrop = rememberLayerBackdrop(onDraw = {
            captureFrame
            if (ViewPositionWatcher.computeRectInParent(view, root, captureBounds)) {
                drawIntoCanvas {
                    val canvas = it.nativeCanvas
                    val save = canvas.save()
                    canvas.translate(-captureBounds.left, -captureBounds.top)
                    source.draw(canvas, 0f, 0f, root.width.toFloat(), root.height.toFloat())
                    canvas.restoreToCount(save)
                }
            }
        })
        val colors = remember(palette) {
            (if (palette.dark) darkColorScheme() else lightColorScheme()).copy(
                primary = Color(palette.accent),
                onSurface = Color(palette.text),
                surfaceContainer = Color(palette.surface).copy(alpha = 1f),
            )
        }
        Box(Modifier.fillMaxSize()) {
            if (blurEnabled) Box(Modifier.fillMaxSize().layerBackdrop(backdrop))
            if (tabs.isEmpty()) return@Box
            val selectedPosition = selection.coerceIn(tabs.indices)
            CompositionLocalProvider(
                LocalDockDarkTheme provides palette.dark,
                LocalLayoutDirection provides if (LocaleController.isRTL) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                MiuixTheme(colors = colors) {
                    val regularScale = LocalFloatingBottomBarTabScale.current
                    key(tabs.map(Tab::id)) {
                        FloatingBottomBar(
                            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 28.dp, vertical = 4.dp),
                            selectedIndex = selectedPosition,
                            onSelected = { index -> tabs.getOrNull(index)?.let { onSelect.accept(it.id) } },
                            backdrop = backdrop,
                            tabsCount = tabs.size,
                            isBlurEnabled = blurEnabled,
                        ) { _ ->
                            tabs.forEachIndexed { index, tab ->
                                val selected = index == selectedPosition
                                val onClick = { onSelect.accept(tab.id) }
                                val foreground = LocalFloatingBottomBarTabScale.current === regularScale &&
                                    LocalContentColor.current == colors.onSurface
                                val input = if (foreground) Modifier
                                    .pointerInput(tab.id) {
                                        detectTapGestures(
                                            onTap = { onClick() },
                                            onLongPress = { onLongPress.test(tab.id) },
                                        )
                                    }
                                    .semantics {
                                        contentDescription = tab.title
                                        onLongClick { onLongPress.test(tab.id) }
                                    } else Modifier
                                FloatingBottomBarItem(
                                    selected = selected,
                                    onClick = onClick,
                                    modifier = Modifier.defaultMinSize(minWidth = MIN_TAB_WIDTH_DP.dp).then(input),
                                ) {
                                    TabIcon(tab, counters[tab.id], !foreground)
                                    if (labelsVisible) Text(
                                        text = tab.title, fontSize = 11.sp, lineHeight = 14.sp,
                                        maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun TabIcon(tab: Tab, counter: Counter?, insideLens: Boolean) {
        val tint = LocalContentColor.current
        Box(Modifier.size(24.dp)) {
            if (tab.icon == 0) {
                ProfileIcon()
            } else {
                val context = LocalContext.current
                val iconId = if (insideLens) tab.filledIcon else tab.icon
                val icon = remember(context, iconId) {
                    ContextCompat.getDrawable(context, IconManager.getIcon(iconId))?.mutate()
                }
                Canvas(Modifier.fillMaxSize()) {
                    icon?.apply {
                        setTint(tint.toArgb())
                        setBounds(0, 0, size.width.toInt(), size.height.toInt())
                        draw(drawContext.canvas.nativeCanvas)
                    }
                }
            }
            if (counter != null) {
                val color = if (counter.alert) Color(0xffbd3335) else Color(palette.accent)
                Box(Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-3).dp)
                    .background(color, CircleShape).padding(horizontal = 3.dp), contentAlignment = Alignment.Center) {
                    Text(counter.label, color = if (color.luminance() > .48f) Color.Black else Color.White,
                        fontSize = 9.sp, lineHeight = 12.sp, maxLines = 1)
                }
            }
        }
    }

    @Composable
    private fun ProfileIcon() {
        val profile = user
        val avatar = remember { AvatarDrawable() }
        val imageChanged = remember { mutableStateOf(Unit, neverEqualPolicy()) }
        val receiver = remember {
            ImageReceiver().apply {
                setCurrentAccount(account)
                setRoundRadius(AndroidUtilities.dp(12f))
                setCrossfadeAlpha(0)
                setDelegate { _, _, _, _ -> imageChanged.value = Unit }
            }
        }
        DisposableEffect(receiver) {
            receiver.onAttachedToWindow()
            onDispose { receiver.onDetachedFromWindow() }
        }
        SideEffect {
            avatar.setInfo(account, profile)
            receiver.setForUserOrChat(profile, avatar)
        }
        Canvas(Modifier.fillMaxSize()) {
            imageChanged.value
            receiver.setImageCoords(0f, 0f, size.width, size.height)
            receiver.draw(drawContext.canvas.nativeCanvas)
        }
    }

    companion object {
        const val EXTRA_BACKDROP_HEIGHT_DP = 32
        const val MIN_TAB_WIDTH_DP = 76
    }
}
