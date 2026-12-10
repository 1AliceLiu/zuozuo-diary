import SwiftUI
import ZuozuoCore

@main
struct ZuozuoDiaryApp: App {
    @State private var store: DiaryStore
    @State private var lock = AppLock()
    @Environment(\.scenePhase) private var phase
    init() {
        #if DEBUG
        if ProcessInfo.processInfo.arguments.contains("--ui-testing") {
            let root = FileManager.default.temporaryDirectory.appendingPathComponent("isolated-ui-tests", isDirectory: true)
            if ProcessInfo.processInfo.arguments.contains("--reset-ui-data") { try? FileManager.default.removeItem(at: root) }
            _store = State(initialValue: DiaryStore(root: root))
        } else { _store = State(initialValue: DiaryStore()) }
        #else
        _store = State(initialValue: DiaryStore())
        #endif
        #if DEBUG
        if ProcessInfo.processInfo.arguments.contains("--lock-on-background") {
            let testingLock = AppLock(); testingLock.enabled = true; testingLock.unlocked = true
            _lock = State(initialValue: testingLock)
        }
        #endif
    }
    var body: some Scene {
        WindowGroup {
            RootView().environment(store).environment(lock)
            .background(WindowPrivacyShield(lock: lock, inactive: phase != .active, enabled: lock.enabled, unlocked: lock.unlocked, authenticating: lock.authenticating))
            .tint(Theme.green)
            .environment(\.locale, Locale(identifier: "zh_Hans_CN"))
            .task {
                await store.load()
                #if DEBUG
                if ProcessInfo.processInfo.arguments.contains("--demo-data") && store.data.pets.isEmpty {
                    await store.attempt { try await store.mutate { $0 = DemoData.make() } }
                }
                #endif
            }
            .onChange(of: phase) { _, value in
                if value != .active { lock.lock(background: value == .background) }
                if value == .active && store.loaded && store.loadError == nil { Task { await store.notifications.synchronize(store.data) } }
            }
            .privacySensitive(lock.enabled)
        }
    }
}
