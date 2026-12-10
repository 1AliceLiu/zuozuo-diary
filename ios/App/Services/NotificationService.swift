import UserNotifications
import ZuozuoCore

@MainActor
final class NotificationService {
    private let center = UNUserNotificationCenter.current()
    func requestPermission() async throws -> Bool {
        try await center.requestAuthorization(options: [.alert, .sound, .badge])
    }
    func status() async -> UNAuthorizationStatus { await center.notificationSettings().authorizationStatus }
    func synchronize(_ data: DiaryData) async {
        // iOS keeps a bounded number of pending local notifications; schedule the nearest occurrences.
        let pending = await center.pendingNotificationRequests()
        center.removePendingNotificationRequests(withIdentifiers: pending.filter { $0.identifier.hasPrefix("diary-") }.map(\.identifier))
        let settings = await center.notificationSettings()
        guard [.authorized, .provisional, .ephemeral].contains(settings.authorizationStatus) else { return }
        let list = data.reminders.filter { $0.status == "待办" }.sorted { $0.due < $1.due }.prefix(60)
        for reminder in list {
            guard let due = DiaryDate.parseTime(reminder.due) else { continue }
            let content = UNMutableNotificationContent()
            content.title = "左左日记 · " + reminder.title
            content.body = (data.pets.first { $0.id == reminder.petId }?.name ?? "宠物") + "的照护事项，打开应用查看"
            content.sound = .default
            let date = max(due, Date().addingTimeInterval(5))
            let parts = DiaryDate.calendar.dateComponents([.year, .month, .day, .hour, .minute, .second], from: date)
            let request = UNNotificationRequest(identifier: "diary-" + reminder.id, content: content, trigger: UNCalendarNotificationTrigger(dateMatching: parts, repeats: false))
            try? await center.add(request)
        }
    }
    func test() async throws {
        guard try await requestPermission() else { throw DiaryError("通知未获允许，请到系统设置中开启") }
        let content = UNMutableNotificationContent(); content.title = "左左日记"; content.body = "测试通知已送达"; content.sound = .default
        try await center.add(UNNotificationRequest(identifier: "diary-test", content: content, trigger: UNTimeIntervalNotificationTrigger(timeInterval: 5, repeats: false)))
    }
}
