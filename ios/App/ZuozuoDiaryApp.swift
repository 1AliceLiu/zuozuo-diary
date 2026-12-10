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
    }
    var body: some Scene {
        WindowGroup {
            ZStack {
                RootView().environment(store).environment(lock)
                    .disabled(lock.enabled && !lock.unlocked)
                if lock.enabled && !lock.unlocked {
                    Color(.systemBackground).ignoresSafeArea()
                    VStack(spacing: 18) {
                        Image(systemName: "lock.shield").font(.system(size: 42)).foregroundStyle(Theme.green)
                        Text("左左日记已锁定").font(.title2.bold())
                        Text(lock.message).font(.footnote).foregroundStyle(.secondary)
                        Button("解锁") { Task { _ = await lock.authenticate() } }.buttonStyle(.borderedProminent).disabled(lock.authenticating)
                    }.padding().task { _ = await lock.authenticate() }
                }
            }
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
                if value == .background { lock.lock() }
                if value == .active { Task { await store.notifications.synchronize(store.data) } }
            }
            .privacySensitive(lock.enabled)
        }
    }
}
