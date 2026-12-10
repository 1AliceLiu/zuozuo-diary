import SwiftUI
import UIKit

/// A separate higher-level window also covers presented editors, file pickers and PDF sheets.
struct WindowPrivacyShield: UIViewRepresentable {
    let lock: AppLock
    let inactive: Bool
    func makeCoordinator() -> Coordinator { Coordinator() }
    func makeUIView(context: Context) -> Probe {
        let probe = Probe(); let coordinator = context.coordinator
        probe.onAttach = { [weak coordinator, weak probe] in if let probe { coordinator?.render(probe: probe) } }
        return probe
    }
    func updateUIView(_ probe: Probe, context: Context) {
        context.coordinator.lock = lock
        context.coordinator.inactive = inactive
        context.coordinator.render(probe: probe)
    }
    static func dismantleUIView(_ uiView: Probe, coordinator: Coordinator) { coordinator.dismiss() }
    final class Probe: UIView {
        var onAttach: (() -> Void)?
        override func didMoveToWindow() { super.didMoveToWindow(); onAttach?() }
    }
    @MainActor final class Coordinator {
        var lock: AppLock?
        var inactive = false
        var shield: UIWindow?
        weak var original: UIWindow?
        func render(probe: Probe) {
            guard let lock, let window = probe.window, let scene = window.windowScene else { return }
            original = window
            let covered = lock.enabled && (inactive || !lock.unlocked)
            if shield == nil && covered {
                let cover = UIWindow(windowScene: scene)
                cover.windowLevel = .alert + 1
                cover.accessibilityViewIsModal = true
                shield = cover
            }
            if let shield {
                let content = LockCover(lock: lock, inactive: inactive)
                if let host = shield.rootViewController as? UIHostingController<LockCover> { host.rootView = content }
                else { shield.rootViewController = UIHostingController(rootView: content) }
                shield.isHidden = !covered
            }
            window.isUserInteractionEnabled = !covered
            window.accessibilityElementsHidden = covered
        }
        func dismiss() {
            shield?.isHidden = true; shield = nil
            original?.isUserInteractionEnabled = true; original?.accessibilityElementsHidden = false
        }
    }
}

private struct LockCover: View {
    let lock: AppLock
    let inactive: Bool
    var body: some View {
        ZStack {
            Color(.systemBackground).ignoresSafeArea()
            VStack(spacing: 18) {
                Image(systemName: "lock.shield").font(.system(size: 42)).foregroundStyle(Theme.green)
                Text("左左日记已锁定").font(.title2.bold()).accessibilityIdentifier("privacy-lock-cover")
                if !inactive {
                    Text(lock.message).font(.footnote).foregroundStyle(.secondary)
                    Button("解锁") { Task { _ = await lock.authenticate() } }.buttonStyle(.borderedProminent).disabled(lock.authenticating)
                }
            }.padding(28)
        }
        .task(id: inactive) { if !inactive && !lock.unlocked { _ = await lock.authenticate() } }
    }
}
