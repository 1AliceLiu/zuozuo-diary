import LocalAuthentication
import Observation
import Foundation

@Observable @MainActor
final class AppLock {
    var enabled = UserDefaults.standard.bool(forKey: "appLock")
    var unlocked = !UserDefaults.standard.bool(forKey: "appLock")
    var authenticating = false
    var message = ""
    func authenticate() async -> Bool {
        guard !authenticating else { return false }
        authenticating = true; defer { authenticating = false }
        let context = LAContext()
        do {
            let success = try await context.evaluatePolicy(.deviceOwnerAuthentication, localizedReason: "解锁你的宠物照护记录")
            unlocked = success; message = ""; return success
        } catch { message = error.localizedDescription; return false }
    }
    func setEnabled(_ value: Bool) async {
        if await authenticate() { enabled = value; UserDefaults.standard.set(value, forKey: "appLock"); unlocked = true }
    }
    func lock() { if enabled && !authenticating { unlocked = false } }
}
