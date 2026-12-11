package com.sereneflow.timer.ui.platform

import android.content.res.Configuration
import android.content.res.Resources
import android.database.ContentObserver
import android.graphics.Color as GraphicsColor
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.format.DateFormat
import android.widget.NumberPicker
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.viewinterop.AndroidView
import com.sereneflow.timer.model.ReminderSchedule
import com.sereneflow.timer.resources.*
import java.util.Collections
import java.util.WeakHashMap
import org.jetbrains.compose.resources.stringResource

private val DestructiveRed = Color(0xFFE53935)

@Composable
actual fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    destructive: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = if (destructive) DestructiveRed else MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(dismissLabel) }
        }
    )
}

@Composable
actual fun ActionMenu(
    expanded: Boolean,
    title: String?,
    actions: List<MenuAction>,
    onDismiss: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        actions.forEach { action ->
            val tint = if (action.destructive) DestructiveRed else LocalContentColor.current
            DropdownMenuItem(
                text = { Text(action.title, color = if (action.destructive) DestructiveRed else Color.Unspecified) },
                leadingIcon = action.icon?.let { icon -> { Icon(icon, contentDescription = null, tint = tint) } },
                onClick = {
                    onDismiss()
                    action.onClick()
                }
            )
        }
    }
}

@Composable
actual fun DurationPicker(
    initialSeconds: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var minutes by remember { mutableIntStateOf((initialSeconds / 60).coerceAtMost(MAX_PICKER_MINUTES)) }
    var seconds by remember { mutableIntStateOf(initialSeconds % 60) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.picker_title)) },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NumberWheel(
                    value = minutes,
                    max = MAX_PICKER_MINUTES,
                    description = stringResource(Res.string.picker_minutes),
                    onChange = { minutes = it }
                )
                Text(stringResource(Res.string.picker_minutes_unit), modifier = Modifier.clearAndSetSemantics {})
                NumberWheel(
                    value = seconds,
                    max = 59,
                    description = stringResource(Res.string.picker_seconds),
                    onChange = { seconds = it }
                )
                Text(stringResource(Res.string.picker_seconds_unit), modifier = Modifier.clearAndSetSemantics {})
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(pickedDuration(minutes, seconds)) }) { Text(stringResource(Res.string.action_done)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
actual fun ReminderTimePicker(
    initial: ReminderSchedule,
    onConfirm: (ReminderSchedule) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val state = rememberTimePickerState(
        initialHour = initial.hour,
        initialMinute = initial.minute,
        is24Hour = DateFormat.is24HourFormat(context)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.reminder_picker_title)) },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onConfirm(ReminderSchedule(state.hour, state.minute)) }) { Text(stringResource(Res.string.action_done)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) }
        }
    )
}

/** The platform's own scrolling number wheel; [description] names it for TalkBack. */
@Composable
private fun NumberWheel(value: Int, max: Int, description: String, onChange: (Int) -> Unit) {
    // The wheel follows the activity's theme, not the app's; match the dialog's text instead.
    val textColor = LocalContentColor.current.toArgb()
    AndroidView(
        factory = { context ->
            NumberPicker(context).apply {
                minValue = 0
                maxValue = max
                this.value = value
                contentDescription = description
                setFormatter { "%02d".format(it) }
                setOnValueChangedListener { _, _, new -> onChange(new) }
            }
        },
        update = { picker ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) picker.textColor = textColor
        }
    )
}

@Composable
actual fun rememberReduceMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    fun read() = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    var reduce by remember(resolver) { mutableStateOf(read()) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduce = read()
            }
        }
        resolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer
        )
        reduce = read()
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return reduce
}

@Composable
actual fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, enabled) {
        view.keepScreenOn = enabled
        onDispose { view.keepScreenOn = false }
    }
}

/**
 * Whether the app's palette is dark, as last reported by [SystemBarAppearance]; null until the
 * first composition, when the system's dark mode stands in (Zen Sage, the default theme, follows
 * it, as does the launch window's background).
 */
private var appIsDark: Boolean? = null

/** Activities set up by [enableAppEdgeToEdge], so another host (a preview) is left alone. */
private val appEdgeToEdgeActivities: MutableSet<ComponentActivity> =
    Collections.newSetFromMap(WeakHashMap())

private fun isAppDark(resources: Resources): Boolean = appIsDark
    ?: ((resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES)

/** What [StatusBarContrast] asks of the status bar alone; null leaves it to [isAppDark]. */
private var statusBarDarkBehind: Boolean? = null

private fun isStatusBarDark(resources: Resources): Boolean = statusBarDarkBehind ?: isAppDark(resources)

/**
 * [enableEdgeToEdge] with system bar icons (and, before Android 10, the navigation bar scrim) that
 * follow the app's palette rather than the system's dark mode, which differ for Midnight Starlight
 * and for light themes under a dark system.
 *
 * The library re-applies its first call's styles on every configuration change (the activity
 * handles rotation and uiMode itself), so the styles read [appIsDark] each time rather than holding
 * a value; [SystemBarAppearance] updates it and calls this again to apply it at once. Repeated calls
 * don't add listeners. The scrims are the library's defaults.
 */
fun ComponentActivity.enableAppEdgeToEdge() {
    appEdgeToEdgeActivities += this
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.auto(GraphicsColor.TRANSPARENT, GraphicsColor.TRANSPARENT, ::isStatusBarDark),
        navigationBarStyle = SystemBarStyle.auto(DefaultLightScrim, DefaultDarkScrim, ::isAppDark)
    )
}

// androidx.activity's defaults for enableEdgeToEdge(), which it keeps internal.
private val DefaultLightScrim = GraphicsColor.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DefaultDarkScrim = GraphicsColor.argb(0x80, 0x1b, 0x1b, 0x1b)

@Composable
actual fun SystemBarAppearance(darkBackground: Boolean) {
    val activity = LocalActivity.current as? ComponentActivity
    DisposableEffect(activity, darkBackground) {
        appIsDark = darkBackground
        if (activity != null && activity in appEdgeToEdgeActivities) activity.enableAppEdgeToEdge()
        onDispose {}
    }
}

@Composable
actual fun StatusBarContrast(darkBehind: Boolean?) {
    val activity = LocalActivity.current as? ComponentActivity
    DisposableEffect(activity, darkBehind) {
        statusBarDarkBehind = darkBehind
        if (activity != null && activity in appEdgeToEdgeActivities) activity.enableAppEdgeToEdge()
        onDispose {
            statusBarDarkBehind = null
            if (activity != null && activity in appEdgeToEdgeActivities) activity.enableAppEdgeToEdge()
        }
    }
}

actual object PlatformIcons {
    actual val Back: ImageVector = Icons.AutoMirrored.Filled.ArrowBack
    actual val More: ImageVector = Icons.Default.MoreVert
}
