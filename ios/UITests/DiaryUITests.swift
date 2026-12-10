import XCTest

final class DiaryUITests: XCTestCase {
    @MainActor func launch(demo: Bool) -> XCUIApplication {
        let app = XCUIApplication(); app.launchArguments = ["--ui-testing", "--reset-ui-data"] + (demo ? ["--demo-data"] : [])
        app.launch(); return app
    }
    @MainActor func shot(_ app: XCUIApplication, _ name: String) {
        let attachment = XCTAttachment(screenshot: app.screenshot()); attachment.name = name; attachment.lifetime = .keepAlways; add(attachment)
    }
    @MainActor func testFourPagesAndReportPreview() throws {
        let app = launch(demo: true)
        XCTAssertTrue(app.buttons["quick-饮食"].waitForExistence(timeout: 15)); shot(app, "today")
        app.tabBars.buttons["记录"].tap(); XCTAssertTrue(app.textFields["record-search"].waitForExistence(timeout: 5)); shot(app, "records")
        app.tabBars.buttons["报告"].tap(); XCTAssertTrue(app.staticTexts["体重变化"].waitForExistence(timeout: 5)); shot(app, "reports")
        let preview = app.buttons["preview-report"]
        for _ in 0..<8 where !preview.isHittable { app.swipeUp() }
        XCTAssertTrue(preview.isHittable); shot(app, "insights"); preview.tap()
        XCTAssertTrue(app.buttons["download-report"].waitForExistence(timeout: 15)); shot(app, "pdf-preview")
        app.buttons["关闭"].tap(); app.tabBars.buttons["宠物"].tap()
        XCTAssertTrue(app.buttons["add-pet"].waitForExistence(timeout: 5)); shot(app, "pets")
    }
    @MainActor func testCreatePetAndWeightPersistsAcrossRelaunch() {
        let app = launch(demo: false); app.tabBars.buttons["宠物"].tap(); app.buttons["add-pet"].tap()
        let name = app.textFields["pet-name"]; XCTAssertTrue(name.waitForExistence(timeout: 5)); name.tap(); name.typeText("Test Cat"); app.buttons["save-pet"].tap()
        app.tabBars.buttons["今天"].tap(); let quick = app.buttons["quick-体重"]; XCTAssertTrue(quick.waitForExistence(timeout: 5)); quick.tap()
        let weight = app.textFields["weight-value"]; XCTAssertTrue(weight.waitForExistence(timeout: 5)); weight.tap(); weight.typeText("3.2"); app.buttons["save-entry"].tap()
        XCTAssertTrue(app.staticTexts["体重 · 3.2 kg"].waitForExistence(timeout: 5))
        app.terminate(); app.launchArguments = ["--ui-testing"]; app.launch()
        XCTAssertTrue(app.staticTexts["体重 · 3.2 kg"].waitForExistence(timeout: 10))
    }
    @MainActor func testLockCoversPresentedEditorAfterBackground() {
        let app = XCUIApplication(); app.launchArguments = ["--ui-testing", "--reset-ui-data", "--demo-data", "--lock-on-background"]; app.launch()
        let quick = app.buttons["quick-体重"]; XCTAssertTrue(quick.waitForExistence(timeout: 15)); quick.tap()
        XCTAssertTrue(app.textFields["weight-value"].waitForExistence(timeout: 5))
        XCUIDevice.shared.press(.home); app.activate()
        XCTAssertTrue(app.staticTexts["privacy-lock-cover"].waitForExistence(timeout: 10))
        XCTAssertFalse(app.textFields["weight-value"].isHittable)
        shot(app, "locked-editor")
    }
}
