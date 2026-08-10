package com.vivocontrol.pages.ios;

import com.vivocontrol.base.DriverManager;
import com.vivocontrol.utils.WaitUtil;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.ios.IOSDriver;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * SettingsPage — iOS
 *
 * Drives the stock iOS Settings app (bundleId com.apple.Preferences) to toggle
 * Airplane Mode and Wi-Fi via normal UI interaction — the portable alternative to
 * `mobile: setConnectivity`, which fails on real devices without the app holding the
 * networkextension entitlement (see IOSBaseTest.enableAirplaneMode()'s doc, and
 * memory: mobile:setConnectivity is unsupported on this real device).
 *
 * This works the same way a user would manually enable airplane mode, so it requires
 * no special driver capability, no entitlement, and no machine-specific config —
 * portable across any device/machine/CI running this suite, unlike the network-IP-
 * dependent approaches used elsewhere in this project's iOS setup.
 *
 * Trade-off vs. mobile: setConnectivity: this briefly backgrounds the app under test
 * to reach Settings, then reactivates it — a real (if brief) app backgrounding, not a
 * silent driver-level flag flip. Callers should reactivate the app under test
 * immediately after toggling (see DoorZoneUnlockTests for the pattern).
 *
 * IMPORTANT: toggling Airplane Mode alone is not guaranteed to disable Wi-Fi — Apple's
 * documented behavior lets Wi-Fi/Bluetooth stay on in flight mode (e.g. for in-flight
 * Wi-Fi) if the user has previously opted in on this device. In practice, on two live
 * runs against this device (2026-08-04), enabling Airplane Mode disabled Wi-Fi on its
 * own both times — contradicting an earlier (2026-07-22) observation that it hadn't.
 * Both are real, device-state-dependent outcomes, not a contradiction in the code: call
 * enableAirplaneMode() AND disableWifi() together regardless, so the test doesn't depend
 * on which behavior the device happens to be in.
 *
 * AIRPLANE MODE LOCATOR — confirmed via live Appium Inspector XML (2026-07-22, iOS
 * 18.6, iPhone XR). The real structure has TWO nested Switch elements plus a
 * StaticText, all at the same row position:
 *   XCUIElementTypeSwitch name="com.apple.settings.airplaneMode" label="Airplane Mode"
 *                          value="0" accessible="true", x=20 y=456 w=374 h=45 (FULL ROW)
 *     StaticText name="Airplane Mode" label="Airplane Mode" accessible="false"
 *     XCUIElementTypeSwitch accessible="false", no name, x=325 y=463 w=51 h=31 (KNOB ONLY)
 * Three failed attempts before landing on the fix (see memory for full history):
 *   1. accessibilityId("Airplane Mode") matched the StaticText — read/tap both no-ops.
 *   2. Type-qualified to Switch@name='Airplane Mode' — matched nothing (real `name` is
 *      the internal identifier "com.apple.settings.airplaneMode"; "Airplane Mode" is
 *      only the `label`).
 *   3. `.click()` on the outer row Switch, then a raw W3C PointerInput tap at the inner
 *      knob's computed center coordinates — both landed correctly but never flipped it.
 * Fixed by calling `.click()` directly on the located INNER knob WebElement (letting
 * WDA/XCUITest's native tap handling manage hit-testing) instead of clicking the outer
 * row or manually computing raw touch coordinates — UISwitch controls need XCUITest's
 * own `.tap()` semantics, not a synthesized touch pair, to register a real toggle.
 * CONFIRMED WORKING 2026-07-22.
 *
 * WI-FI LOCATOR — confirmed via live Appium Inspector XML (2026-07-22) of the Wi-Fi
 * detail screen (reached by tapping the Wi-Fi row on the main Settings list). Unlike
 * Airplane Mode, the accessible Switch here is ALREADY sized to just the knob
 * (x=323 y=348 w=51 h=32, not a full-row wrapper), so a direct `.click()` on it works
 * without the nested-child workaround. Note the name uses a non-breaking hyphen
 * (U+2011, "Wi‑Fi"), not a regular hyphen — must match exactly.
 *
 * NAVIGATION STATE GOTCHA (found 2026-07-22): Settings.app does not reset its screen on
 * activateApp() — it resumes wherever it was last left, including mid-navigation on the
 * Wi-Fi detail screen if a prior run/failure never made it back to the root list. This
 * caused a real failure: open() landed on the Wi-Fi detail screen instead of the main
 * list, so the Airplane Mode row (main-list-only) was never found. open() now
 * terminates + relaunches Settings every call to guarantee a clean root-screen start
 * regardless of history — don't revert to a plain activateApp()-only open().
 */
public class SettingsPage {

    private static final Logger log = LoggerFactory.getLogger(SettingsPage.class);
    private static final String SETTINGS_BUNDLE_ID = "com.apple.Preferences";

    // Outer row — accurate for reading state, but NOT for tapping (see class doc)
    private final By airplaneModeRow = By.xpath(
            "//XCUIElementTypeSwitch[@name='com.apple.settings.airplaneMode' or @label='Airplane Mode']");
    // Inner knob — the real tap target, nested inside the row above
    private final By airplaneModeKnob = By.xpath(
            "//XCUIElementTypeSwitch[@name='com.apple.settings.airplaneMode' or @label='Airplane Mode']" +
            "/XCUIElementTypeSwitch");

    // Main Settings list — Wi-Fi row, navigates to the Wi-Fi detail screen
    private final By wifiRow = AppiumBy.accessibilityId("com.apple.settings.wifi");
    // Wi-Fi detail screen — the switch itself (note: non-breaking hyphen in "Wi‑Fi")
    private final By wifiSwitch = By.xpath("//XCUIElementTypeSwitch[@name='Wi‑Fi' or @label='Wi‑Fi']");
    // Wi-Fi detail screen — nav bar back button, returns to the main Settings list
    private final By wifiDetailBackButton = AppiumBy.accessibilityId("Settings");

    // US-011 / TS-011-05 — Settings > Notifications > Vivo Control > Allow Notifications.
    // Neither the Notifications row (main Settings list) nor the Vivo Control row
    // (Notifications app list) is visible without scrolling on this device — both
    // reached via scrollDownUntilVisible() (see openAppNotificationsDetail()).
    // notificationsRow's real `name` is the internal identifier
    // "com.apple.settings.notifications", not the visible "Notifications" label — same
    // name-vs-label mismatch as Airplane Mode above. All three locators confirmed via
    // live Appium Inspector XML (2026-08-03).
    private final By notificationsRow = By.xpath("//XCUIElementTypeButton[@name=\"com.apple.settings.notifications\"]");
    private final By appNotificationsRow = By.xpath("//XCUIElementTypeStaticText[@name=\"com.vivo.tenant.VivoTenant\"]");
    private final By allowNotificationsSwitch = By.xpath("//XCUIElementTypeSwitch[@name=\"Allow Notifications\"]");

    @Step("Open the iOS Settings app fresh (terminate + relaunch, guarantees root screen)")
    public void open() {
        // Settings.app does NOT reset navigation state on activateApp() alone — it just
        // resumes whatever screen it was last left on (e.g. stuck mid-navigation on the
        // Wi-Fi detail screen from an earlier run/failure). Terminating first forces a
        // fresh launch at the root screen every time, regardless of prior history.
        log.info("Restarting Settings app fresh ({})", SETTINGS_BUNDLE_ID);
        IOSDriver driver = (IOSDriver) DriverManager.getDriver();
        driver.terminateApp(SETTINGS_BUNDLE_ID);
        driver.activateApp(SETTINGS_BUNDLE_ID);
    }

    @Step("Check if Airplane Mode is currently on")
    public boolean isAirplaneModeOn() {
        WebElement toggle = WaitUtil.waitForVisible(airplaneModeRow);
        boolean on = "1".equals(toggle.getAttribute("value"));
        log.info("Airplane Mode currently on: {}", on);
        return on;
    }

    @Step("Turn Airplane Mode on (no-op if already on)")
    public void enableAirplaneMode() {
        open();
        if (!isAirplaneModeOn()) {
            log.info("Tapping Airplane Mode knob to turn it on");
            WaitUtil.waitForClickable(airplaneModeKnob).click();
        } else {
            log.info("Airplane Mode already on — no action needed");
        }
    }

    @Step("Turn Airplane Mode off (no-op if already off)")
    public void disableAirplaneMode() {
        open();
        if (isAirplaneModeOn()) {
            log.info("Tapping Airplane Mode knob to turn it off");
            WaitUtil.waitForClickable(airplaneModeKnob).click();
        } else {
            log.info("Airplane Mode already off — no action needed");
        }
    }

    @Step("Navigate to the Wi-Fi detail screen")
    private void openWifiDetail() {
        open();
        log.info("Tapping Wi-Fi row to open Wi-Fi detail screen");
        WaitUtil.waitForClickable(wifiRow).click();

        // Static wait to let the push-transition/layout fully settle before touching the
        // switch — a tap issued too early during navigation may not land where expected.
        log.info("Waiting 5s for Wi-Fi detail screen to settle before interacting with the toggle");
        try {
            Thread.sleep(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Step("Return to the main Settings list from the Wi-Fi detail screen")
    private void backToSettingsRoot() {
        log.info("Tapping back button to return to main Settings list");
        WaitUtil.waitForClickable(wifiDetailBackButton).click();
    }

    // Callers outside this class (e.g. test assertions made after enableWifi()/
    // disableWifi() already returned to the main list) need a self-contained read
    // that navigates to the Wi-Fi detail screen itself — see isWifiOn(). Internal
    // callers that are already on the detail screen use this instead, to avoid
    // enableWifi()/disableWifi() re-navigating there and back mid-toggle.
    private boolean isWifiOnCurrentScreen() {
        WebElement toggle = WaitUtil.waitForVisible(wifiSwitch);
        boolean on = "1".equals(toggle.getAttribute("value"));
        log.info("Wi-Fi currently on: {}", on);
        return on;
    }

    @Step("Check if Wi-Fi is currently on")
    public boolean isWifiOn() {
        openWifiDetail();
        boolean on = isWifiOnCurrentScreen();
        backToSettingsRoot();
        return on;
    }

    // Turn Wi-Fi on/off and return the post-toggle state, read while still on the detail
    // screen — callers should assert on this return value instead of making a separate
    // isWifiOn() call afterward, since by the time these methods return via
    // backToSettingsRoot() the wifiSwitch locator no longer exists on the main list.
    @Step("Turn Wi-Fi on (no-op if already on)")
    public boolean enableWifi() {
        openWifiDetail();
        boolean on = isWifiOnCurrentScreen();
        if (!on) {
            log.info("Tapping Wi-Fi switch to turn it on");
            tapWifiSwitch();
            on = waitAndReReadWifiState();
        } else {
            log.info("Wi-Fi already on — no action needed");
        }
        backToSettingsRoot();
        return on;
    }

    @Step("Turn Wi-Fi off (no-op if already off)")
    public boolean disableWifi() {
        openWifiDetail();
        boolean on = isWifiOnCurrentScreen();
        if (on) {
            log.info("Tapping Wi-Fi switch to turn it off");
            tapWifiSwitch();
            on = waitAndReReadWifiState();
        } else {
            log.info("Wi-Fi already off — no action needed");
        }
        backToSettingsRoot();
        return on;
    }

    // Brief settle wait before re-reading the switch's `value` attribute post-tap — same
    // rationale as the 5s settle wait in openWifiDetail() for the screen transition itself.
    private boolean waitAndReReadWifiState() {
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return isWifiOnCurrentScreen();
    }

    /**
     * `WebElement.click()` on the Wi-Fi switch never registered a real toggle (2026-07-22
     * real run), even though the element is already correctly sized/positioned — unlike
     * Airplane Mode, there's no nested child to dig into here. Using `mobile: tap` (a
     * different WDA code path than both .click() and raw W3C pointer actions) as the
     * next attempt at getting a real flip.
     *
     * STILL UNVERIFIED (2026-08-04): two live TS-005-06 runs over the USB WDA tunnel both
     * found Wi-Fi already off by the time this would be called — Airplane Mode disabled it
     * first on both runs — so this method's actual tap-to-toggle behavior has never been
     * exercised. See DoorZoneUnlockTests' class doc for the full finding.
     */
    private void tapWifiSwitch() {
        WebElement toggle = WaitUtil.waitForVisible(wifiSwitch);
        int x = toggle.getLocation().getX() + toggle.getSize().getWidth() / 2;
        int y = toggle.getLocation().getY() + toggle.getSize().getHeight() / 2;
        ((IOSDriver) DriverManager.getDriver()).executeScript("mobile: tap", Map.of("x", x, "y", y));
    }

    @Step("Navigate to Settings > Notifications > Vivo Control")
    private void openAppNotificationsDetail() {
        open();

        log.info("Scrolling down until the Notifications row is visible");
        scrollDownUntilVisible(notificationsRow);
        log.info("Tapping Notifications row");
        WaitUtil.waitForClickable(notificationsRow).click();

        // Polling scrollDownUntilVisible() with findElements() wasn't reliably finding
        // the Vivo Control row (2026-08-03 live run) — switched to a fixed scroll count
        // instead, which then lets the normal WaitUtil.waitForClickable() below find it.
        log.info("Scrolling down 4 times to reveal the Vivo Control row");
        scrollDown(4);
        log.info("Tapping Vivo Control row in the Notifications list");
        WaitUtil.waitForClickable(appNotificationsRow).click();
    }

    // mobile: scroll with a "name" predicate failed live (2026-08-03) — "'Notifications'
    // identifier didn't match any elements". Scrolling by direction and then polling for
    // the locator sidesteps that instead of relying on mobile: scroll's name-matching.
    private void scrollDownUntilVisible(By locator) {
        IOSDriver driver = (IOSDriver) DriverManager.getDriver();
        for (int i = 0; i < 6 && driver.findElements(locator).isEmpty(); i++) {
            driver.executeScript("mobile: scroll", Map.of("direction", "down"));
        }
    }

    private void scrollDown(int times) {
        IOSDriver driver = (IOSDriver) DriverManager.getDriver();
        for (int i = 0; i < times; i++) {
            driver.executeScript("mobile: scroll", Map.of("direction", "down"));
        }
    }

    @Step("Check if Notifications permission is currently allowed for the app")
    public boolean isNotificationPermissionAllowed() {
        WebElement toggle = WaitUtil.waitForVisible(allowNotificationsSwitch);
        boolean on = "1".equals(toggle.getAttribute("value"));
        log.info("Notifications permission currently allowed: {}", on);
        return on;
    }

    @Step("Turn off Notifications permission for the app (no-op if already off)")
    public void disableNotificationPermission() {
        openAppNotificationsDetail();
        if (isNotificationPermissionAllowed()) {
            log.info("Tapping Allow Notifications switch to turn it off");
            tapAllowNotificationsSwitch();
        } else {
            log.info("Notifications permission already off — no action needed");
        }
    }

    @Step("Turn on Notifications permission for the app (no-op if already on)")
    public void enableNotificationPermission() {
        openAppNotificationsDetail();
        if (!isNotificationPermissionAllowed()) {
            log.info("Tapping Allow Notifications switch to turn it on");
            tapAllowNotificationsSwitch();
        } else {
            log.info("Notifications permission already on — no action needed");
        }
    }

    // Locator confirmed (see field doc above), but the tap mechanism itself is NOT YET
    // VERIFIED for this switch specifically. Defaulting to the same mobile:tap approach
    // as tapWifiSwitch() since a plain WebElement.click() didn't register a real toggle
    // there, and this is a similarly plain (non-nested) top-level UISwitch — revisit if
    // a live run shows this needs the Airplane-Mode-style nested-knob workaround instead.
    private void tapAllowNotificationsSwitch() {
        WebElement toggle = WaitUtil.waitForVisible(allowNotificationsSwitch);
        int x = toggle.getLocation().getX() + toggle.getSize().getWidth() / 2;
        int y = toggle.getLocation().getY() + toggle.getSize().getHeight() / 2;
        ((IOSDriver) DriverManager.getDriver()).executeScript("mobile: tap", Map.of("x", x, "y", y));
    }
}
