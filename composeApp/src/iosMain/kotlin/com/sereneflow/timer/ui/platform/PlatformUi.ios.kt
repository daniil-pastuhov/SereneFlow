package com.sereneflow.timer.ui.platform

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSCalendarUnitMinute
import platform.Foundation.NSDate
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIAccessibilityReduceMotionStatusDidChangeNotification
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.UIKit.NSLayoutConstraint
import platform.UIKit.UIAction
import platform.UIKit.UIAdaptivePresentationControllerDelegateProtocol
import platform.UIKit.UIAlertAction
import platform.UIKit.UIAlertActionStyleCancel
import platform.UIKit.UIAlertActionStyleDefault
import platform.UIKit.UIAlertActionStyleDestructive
import platform.UIKit.UIAlertController
import platform.UIKit.UIAlertControllerStyleActionSheet
import platform.UIKit.UIAlertControllerStyleAlert
import platform.UIKit.UIApplication
import platform.UIKit.UIBarButtonItem
import platform.UIKit.UIBarButtonSystemItem
import platform.UIKit.UIColor
import platform.UIKit.UIDatePicker
import platform.UIKit.UIDatePickerMode
import platform.UIKit.UIDatePickerStyle
import platform.UIKit.UIView
import platform.UIKit.UINavigationController
import platform.UIKit.UIPickerView
import platform.UIKit.UIPickerViewDataSourceProtocol
import platform.UIKit.UIPickerViewDelegateProtocol
import platform.UIKit.UIPresentationController
import platform.UIKit.UISheetPresentationControllerDetent
import platform.UIKit.sheetPresentationController
import platform.UIKit.systemBackgroundColor
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.navigationItem
import platform.UIKit.popoverPresentationController
import platform.UIKit.presentationController
import platform.darwin.NSInteger
import platform.darwin.NSObject
import com.sereneflow.timer.model.ReminderSchedule
import com.sereneflow.timer.resources.*
import org.jetbrains.compose.resources.stringResource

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
    val currentOnConfirm by rememberUpdatedState(onConfirm)
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    DisposableEffect(title, message, confirmLabel, destructive, dismissLabel) {
        val alert = UIAlertController.alertControllerWithTitle(title, message, UIAlertControllerStyleAlert)
        alert.addAction(UIAlertAction.actionWithTitle(dismissLabel, UIAlertActionStyleCancel) { currentOnDismiss() })
        alert.addAction(
            UIAlertAction.actionWithTitle(
                confirmLabel,
                if (destructive) UIAlertActionStyleDestructive else UIAlertActionStyleDefault
            ) { currentOnConfirm() }
        )
        present(alert)
        onDispose { alert.dismissIfPresented() }
    }
}

@Composable
actual fun ActionMenu(
    expanded: Boolean,
    title: String?,
    actions: List<MenuAction>,
    onDismiss: () -> Unit
) {
    if (!expanded) return
    val cancelLabel = stringResource(Res.string.action_cancel)
    val currentActions by rememberUpdatedState(actions)
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    DisposableEffect(Unit) {
        val sheet = UIAlertController.alertControllerWithTitle(title, null, UIAlertControllerStyleActionSheet)
        currentActions.forEach { action ->
            sheet.addAction(
                UIAlertAction.actionWithTitle(
                    action.title,
                    if (action.destructive) UIAlertActionStyleDestructive else UIAlertActionStyleDefault
                ) {
                    currentOnDismiss()
                    action.onClick()
                }
            )
        }
        sheet.addAction(UIAlertAction.actionWithTitle(cancelLabel, UIAlertActionStyleCancel) { currentOnDismiss() })
        present(sheet)
        onDispose { sheet.dismissIfPresented() }
    }
}

@Composable
actual fun DurationPicker(
    initialSeconds: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val currentOnConfirm by rememberUpdatedState(onConfirm)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val title = stringResource(Res.string.picker_title)
    // Without arguments the formats come back as written; the wheels fill in each row's number.
    val minutesRow = stringResource(Res.string.picker_minutes_row)
    val secondsRow = stringResource(Res.string.picker_seconds_row)

    // UIKit holds the picker's data source and delegate and the sheet's delegate weakly, so the
    // composition keeps the wheels alive: once collected, rows scrolled into view come up blank.
    val wheels = remember(minutesRow, secondsRow) {
        DurationWheels(minutesRow, secondsRow, onSwipeDismiss = { currentOnDismiss() })
    }

    DisposableEffect(wheels) {
        val picker = UIPickerView()
        picker.dataSource = wheels
        picker.delegate = wheels
        picker.selectRow((initialSeconds / 60).coerceAtMost(MAX_PICKER_MINUTES).toLong(), inComponent = 0, animated = false)
        picker.selectRow((initialSeconds % 60).toLong(), inComponent = 1, animated = false)

        val sheet = presentPickerSheet(title, picker, wheels, onCancel = { currentOnDismiss() }) {
            currentOnConfirm(
                pickedDuration(
                    minutes = picker.selectedRowInComponent(0).toInt(),
                    seconds = picker.selectedRowInComponent(1).toInt()
                )
            )
        }
        onDispose { sheet.dismissIfPresented() }
    }
}

@Composable
actual fun ReminderTimePicker(
    initial: ReminderSchedule,
    onConfirm: (ReminderSchedule) -> Unit,
    onDismiss: () -> Unit
) {
    val currentOnConfirm by rememberUpdatedState(onConfirm)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val title = stringResource(Res.string.reminder_picker_title)
    // Held here: UIKit keeps the sheet's delegate weakly.
    val dismissal = remember { SheetDismissal { currentOnDismiss() } }

    DisposableEffect(dismissal) {
        val calendar = NSCalendar.currentCalendar
        val picker = UIDatePicker()
        picker.datePickerMode = UIDatePickerMode.UIDatePickerModeTime
        picker.preferredDatePickerStyle = UIDatePickerStyle.UIDatePickerStyleWheels
        calendar.dateBySettingHour(initial.hour.toLong(), minute = initial.minute.toLong(), second = 0, ofDate = NSDate(), options = 0u)
            ?.let { picker.setDate(it, animated = false) }

        val sheet = presentPickerSheet(title, picker, dismissal, onCancel = { currentOnDismiss() }) {
            val picked = calendar.components(NSCalendarUnitHour or NSCalendarUnitMinute, fromDate = picker.date)
            currentOnConfirm(ReminderSchedule(picked.hour.toInt(), picked.minute.toInt()))
        }
        onDispose { sheet.dismissIfPresented() }
    }
}

/**
 * Presents a half-height sheet titled [title] with [picker] in the middle and Cancel and Done
 * buttons; [delegate] hears a swipe-down dismissal. Returns it, for dismissing when composed out.
 */
private fun presentPickerSheet(
    title: String,
    picker: UIView,
    delegate: UIAdaptivePresentationControllerDelegateProtocol,
    onCancel: () -> Unit,
    onDone: () -> Unit
): UIViewController {
    val content = UIViewController()
    content.title = title
    content.view.backgroundColor = UIColor.systemBackgroundColor
    picker.translatesAutoresizingMaskIntoConstraints = false
    content.view.addSubview(picker)
    NSLayoutConstraint.activateConstraints(
        listOf(
            picker.leadingAnchor.constraintEqualToAnchor(content.view.leadingAnchor),
            picker.trailingAnchor.constraintEqualToAnchor(content.view.trailingAnchor),
            picker.centerYAnchor.constraintEqualToAnchor(content.view.safeAreaLayoutGuide.centerYAnchor)
        )
    )
    content.navigationItem.leftBarButtonItem = UIBarButtonItem(
        barButtonSystemItem = UIBarButtonSystemItem.UIBarButtonSystemItemCancel,
        primaryAction = UIAction.actionWithHandler { onCancel() }
    )
    content.navigationItem.rightBarButtonItem = UIBarButtonItem(
        barButtonSystemItem = UIBarButtonSystemItem.UIBarButtonSystemItemDone,
        primaryAction = UIAction.actionWithHandler { onDone() }
    )

    val sheet = UINavigationController(rootViewController = content)
    sheet.sheetPresentationController?.let {
        it.detents = listOf(UISheetPresentationControllerDetent.mediumDetent())
        it.prefersGrabberVisible = true
    }
    sheet.presentationController?.delegate = delegate
    present(sheet)
    return sheet
}

/** A picker sheet's swipe-to-dismiss. */
private class SheetDismissal(private val onSwipeDismiss: () -> Unit) : NSObject(),
    UIAdaptivePresentationControllerDelegateProtocol {
    override fun presentationControllerDidDismiss(presentationController: UIPresentationController) {
        onSwipeDismiss()
    }
}

/** Minutes and seconds wheels of [DurationPicker], and the sheet's swipe-to-dismiss. */
private class DurationWheels(
    /** "%1$d min": a row of the minutes wheel. */
    private val minutesRow: String,
    private val secondsRow: String,
    private val onSwipeDismiss: () -> Unit
) : NSObject(), UIPickerViewDataSourceProtocol, UIPickerViewDelegateProtocol,
    UIAdaptivePresentationControllerDelegateProtocol {

    override fun numberOfComponentsInPickerView(pickerView: UIPickerView): NSInteger = 2

    override fun pickerView(pickerView: UIPickerView, numberOfRowsInComponent: NSInteger): NSInteger =
        if (numberOfRowsInComponent == 0L) MAX_PICKER_MINUTES + 1L else 60L

    @ObjCSignatureOverride
    override fun pickerView(pickerView: UIPickerView, titleForRow: NSInteger, forComponent: NSInteger): String =
        (if (forComponent == 0L) minutesRow else secondsRow).replace("%1\$d", titleForRow.toString())

    override fun presentationControllerDidDismiss(presentationController: UIPresentationController) {
        onSwipeDismiss()
    }
}

@Composable
actual fun rememberReduceMotion(): Boolean {
    var reduce by remember { mutableStateOf(UIAccessibilityIsReduceMotionEnabled()) }
    DisposableEffect(Unit) {
        val center = NSNotificationCenter.defaultCenter
        val observer = center.addObserverForName(
            UIAccessibilityReduceMotionStatusDidChangeNotification, null, NSOperationQueue.mainQueue
        ) { _ -> reduce = UIAccessibilityIsReduceMotionEnabled() }
        onDispose { center.removeObserver(observer) }
    }
    return reduce
}

@Composable
actual fun KeepScreenOn(enabled: Boolean) {
    DisposableEffect(enabled) {
        UIApplication.sharedApplication.idleTimerDisabled = enabled
        onDispose { UIApplication.sharedApplication.idleTimerDisabled = false }
    }
}

/**
 * Implemented in Swift (`AppAppearance` in iosApp's ContentView.swift) and registered in
 * [StatusBarRegistry] at launch: the view controller holding the Compose one answers for the status
 * bar's style. Left to the Compose one, it is `.default`, which iOS works out from what it samples
 * under the bar at moments of its own choosing (the launch screen, a frame not yet drawn).
 */
interface StatusBarBridge {
    fun setDarkBackground(dark: Boolean)

    /** What's behind the status bar, for the status bar alone, until [clearStatusBarOverride]. */
    fun overrideStatusBar(dark: Boolean)

    fun clearStatusBarOverride()
}

object StatusBarRegistry {
    var bridge: StatusBarBridge? = null
}

@Composable
actual fun SystemBarAppearance(darkBackground: Boolean) {
    DisposableEffect(darkBackground) {
        StatusBarRegistry.bridge?.setDarkBackground(darkBackground)
        onDispose {}
    }
}

@Composable
actual fun StatusBarContrast(darkBehind: Boolean?) {
    DisposableEffect(darkBehind) {
        val bridge = StatusBarRegistry.bridge
        if (darkBehind != null) bridge?.overrideStatusBar(darkBehind)
        onDispose { if (darkBehind != null) bridge?.clearStatusBarOverride() }
    }
}

actual object PlatformIcons {
    actual val Back: ImageVector = Icons.AutoMirrored.Rounded.ArrowBackIos
    actual val More: ImageVector = Icons.Rounded.MoreHoriz
}

/** Presents [controller] over whatever is on screen, anchored mid-screen where it is a popover (iPad). */
@OptIn(ExperimentalForeignApi::class)
internal fun present(controller: UIViewController) {
    val presenter = topViewController() ?: return
    // iPad presents action sheets as popovers, which need an anchor or UIKit throws.
    controller.popoverPresentationController?.let { popover ->
        val view = presenter.view
        popover.sourceView = view
        view.bounds.useContents {
            popover.sourceRect = CGRectMake(size.width / 2, size.height / 2, 0.0, 0.0)
        }
        popover.permittedArrowDirections = 0u
    }
    presenter.presentViewController(controller, animated = true, completion = null)
}

private fun UIViewController.dismissIfPresented() {
    if (presentingViewController != null && !isBeingDismissed()) {
        dismissViewControllerAnimated(true, completion = null)
    }
}

private fun topViewController(): UIViewController? {
    val window = UIApplication.sharedApplication.connectedScenes
        .filterIsInstance<UIWindowScene>()
        .flatMap { scene -> scene.windows.filterIsInstance<UIWindow>() }
        .firstOrNull { it.isKeyWindow() }
    var top = window?.rootViewController
    // Not onto one on its way out (an action sheet whose action presents something next).
    while (top?.presentedViewController?.isBeingDismissed() == false) {
        top = top.presentedViewController
    }
    return top
}
