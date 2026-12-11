import SwiftUI
import UIKit
import ComposeApp

/// Swift side of the Kotlin `StatusBarBridge`: the status bar's style follows the app's palette,
/// light content on a dark palette and dark content on a light one (Midnight Starlight is dark in
/// light mode too), or what a screen says is behind it (the timer's water).
final class AppAppearance: NSObject, StatusBarBridge {
    static let shared = AppAppearance()

    /// Whether the palette is dark, as the shared code last reported; nil until it has.
    private var darkPalette: Bool?
    /// What a screen draws behind the status bar, when it says (the timer's water).
    private var statusBarOverride: Bool?
    /// The controller iOS asks for the style; it asks again on `setNeedsStatusBarAppearanceUpdate`.
    weak var host: StatusBarHostController?

    /// nil leaves the style to UIKit, which goes by the system's light or dark mode.
    var statusBarStyle: UIStatusBarStyle? {
        (statusBarOverride ?? darkPalette).map { $0 ? .lightContent : .darkContent }
    }

    func setDarkBackground(dark: Bool) {
        onMain { self.darkPalette = dark }
    }

    func overrideStatusBar(dark: Bool) {
        onMain { self.statusBarOverride = dark }
    }

    func clearStatusBarOverride() {
        onMain { self.statusBarOverride = nil }
    }

    private func onMain(_ update: @escaping () -> Void) {
        let apply = {
            update()
            self.host?.setNeedsStatusBarAppearanceUpdate()
        }
        if Thread.isMainThread { apply() } else { DispatchQueue.main.async(execute: apply) }
    }
}

/// Holds the Compose view controller and answers for the status bar's style, which iOS asks of
/// this controller (SwiftUI passes the question to it); everything else stays the Compose one's.
final class StatusBarHostController: UIViewController {
    private let content: UIViewController

    init(content: UIViewController) {
        self.content = content
        super.init(nibName: nil, bundle: nil)
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) { fatalError("init(coder:) is not used") }

    override func viewDidLoad() {
        super.viewDidLoad()
        addChild(content)
        content.view.frame = view.bounds
        content.view.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        view.addSubview(content.view)
        content.didMove(toParent: self)
    }

    override var preferredStatusBarStyle: UIStatusBarStyle {
        AppAppearance.shared.statusBarStyle ?? content.preferredStatusBarStyle
    }

    override var childForStatusBarHidden: UIViewController? { content }
    override var childForHomeIndicatorAutoHidden: UIViewController? { content }
    override var childForScreenEdgesDeferringSystemGestures: UIViewController? { content }
}

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        let host = StatusBarHostController(content: MainViewControllerKt.MainViewController())
        AppAppearance.shared.host = host
        return host
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea(.all)
            // A .sereneflow routine file opened with the app (Files, Mail, AirDrop), or a
            // sereneflow://start link from the widget. See IncomingURL (QuickActions.swift).
            .onOpenURL { url in IncomingURL.handle(url) }
    }
}
