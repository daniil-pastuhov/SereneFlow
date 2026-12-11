import ComposeApp
import SwiftUI

@main
struct SereneFlowApp: App {
    // Home Screen quick actions (QuickActions.swift).
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var appDelegate

    init() {
        // Lets the shared timer session drive the Live Activity / Dynamic Island.
        LiveActivityRegistry.shared.bridge = LiveActivityManager()
        // Lets Settings → App icon switch the alternate app icons.
        AppIconRegistry.shared.bridge = AppIconManager()
        // Lets the status bar follow the app's palette (ContentView.swift).
        StatusBarRegistry.shared.bridge = AppAppearance.shared
        // Lets the routine list ask for the App Store's rating prompt.
        StoreReviewRegistry.shared.bridge = StoreReviewManager()
        // Lets the tip jar sell its coffees (in-app purchases) and finish late purchases.
        TipStoreRegistry.shared.bridge = TipStoreManager()
        // Lets the session show on the Apple Watch app (SereneFlowWatch).
        let watch = WatchSessionManager()
        WatchRegistry.shared.bridge = watch
        // A routine left running when the app was killed never told the watch it ended; no session
        // survives a launch, so clear it (sent once WatchConnectivity has activated).
        if TimerSession.shared.active.value == nil { watch.end() }
        // Siri / Shortcuts / Live Activity buttons (TimerControlIntents.swift) and the watch app's
        // buttons (WatchSessionManager.swift) reach the session.
        TimerControl.handler = { control in
            let session = TimerSession.shared
            guard session.active.value != nil else { return false }
            switch control {
            case .toggle: session.togglePlayPause()
            case .pause: session.pause()
            case .resume: session.resume()
            case .skip: session.skipStep()
            case .end: session.stop()
            }
            return true
        }
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
