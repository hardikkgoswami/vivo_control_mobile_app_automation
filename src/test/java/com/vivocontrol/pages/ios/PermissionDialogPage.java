package com.vivocontrol.pages.ios;

import com.vivocontrol.base.DriverManager;
import io.appium.java_client.ios.IOSDriver;
import io.qameta.allure.Step;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

/**
 * PermissionDialogPage — iOS
 *
 * Handles the native, OS-level "Would Like to Access..." permission alerts — US-013
 * (Native Bridge Components), TS-013-01. Distinct from ActiveVideoCallPage's
 * cameraPermissionAlert, which is a CUSTOM app-rendered "Turn on camera" / "Yes" /
 * "Not now" prompt shown every call — these are the standard one-time iOS
 * AVFoundation dialogs, shown only until the user makes a decision, after which iOS
 * never re-prompts without the permission being reset (see
 * DriverManager.resetIosCameraAndMicrophonePermissions()).
 *
 * ORIGINAL APPROACH (2026-08-07) used By.xpath("//XCUIElementTypeAlert...") locators —
 * FAILED live: the user ran the test and the alert never showed up in findElement
 * queries at all, despite being visibly on screen. Root cause (confirmed via Appium
 * XCUITest driver docs/troubleshooting, 2026-08-07): unlike ActiveVideoCallPage's
 * "Turn on camera" alert and the "No Internet Connection" alert (both app-rendered
 * UIAlertControllers owned by the Vivo Control process itself, hence visible in its
 * own accessibility tree), the OS-level camera/microphone permission dialog is owned
 * by com.apple.springboard on a real device — a different process from the app under
 * test. Since Appium XCUITest driver v6+, findElement/page-source queries are scoped
 * to whichever app the driver currently considers "active," and springboard-owned
 * alerts are excluded from that unless specifically detected — so a plain
 * XCUIElementTypeAlert xpath scoped to the AUT's tree never matches it, regardless of
 * how the locator itself is written.
 *
 * FIX: use the "mobile: alert" execute-method instead of element locators entirely.
 * It talks to whichever system alert WDA currently has active, independent of which
 * process owns it or whether the driver's active-app detection would surface it —
 * sidesteps the scoping problem instead of working around it. Confirmed via the
 * official Appium XCUITest driver execute-methods reference (2026-08-07):
 *   - action "getButtons" returns the current alert's button labels (used here both
 *     to detect presence — no alert means it throws/returns empty — and to avoid a
 *     silent no-op tap if the button label ever changes).
 *   - action "accept" with a "buttonLabel" taps that specific button (used for
 *     "Allow"), rather than "accept" alone, which would hit the alert's default
 *     button — for this dialog that happens to also be "Allow" per Apple's HIG, but
 *     naming it explicitly makes the intent unambiguous and correct even if that
 *     default ever differs.
 * Alert TEXT (to confirm it's specifically the camera vs. microphone dialog, not some
 * other alert) comes from the standard Selenium Alert API (driver.switchTo().alert()),
 * which — like "mobile: alert" — talks to WDA's alert-specific endpoint rather than
 * the element tree, so it isn't subject to the same active-app scoping issue.
 *
 * NOT YET run against the device with this fix — the original xpath approach's
 * failure is confirmed live (2026-08-07); this rewrite addresses the confirmed root
 * cause per Appium's own docs, but the fix itself has not yet been re-run.
 */
public class PermissionDialogPage {

    private static final Logger log = LoggerFactory.getLogger(PermissionDialogPage.class);

    private static final int POLL_INTERVAL_MS = 500;

    @Step("Wait up to {timeoutSeconds} s for a native system permission alert to appear")
    public boolean isSystemAlertDisplayed(int timeoutSeconds) {
        long deadline = System.currentTimeMillis() + timeoutSeconds * 1000L;
        do {
            List<String> buttons = getSystemAlertButtons();
            if (!buttons.isEmpty()) {
                log.info("Native system alert present — buttons: {}", buttons);
                return true;
            }
            try {
                Thread.sleep(POLL_INTERVAL_MS);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                break;
            }
        } while (System.currentTimeMillis() < deadline);
        log.warn("Native system alert not displayed within {} s", timeoutSeconds);
        return false;
    }

    @Step("Get the native system alert's button labels via 'mobile: alert'")
    @SuppressWarnings("unchecked")
    public List<String> getSystemAlertButtons() {
        try {
            IOSDriver driver = (IOSDriver) DriverManager.getDriver();
            Object result = driver.executeScript("mobile: alert", Map.of("action", "getButtons"));
            return result instanceof List ? (List<String>) result : List.of();
        } catch (Exception e) {
            return List.of();
        }
    }

    @Step("Get the native system alert's title/message text")
    public String getSystemAlertText() {
        try {
            return ((IOSDriver) DriverManager.getDriver()).switchTo().alert().getText();
        } catch (Exception e) {
            log.warn("Could not read native system alert text: {}", e.getMessage());
            return null;
        }
    }

    @Step("Check whether the currently displayed native system alert is the camera permission dialog")
    public boolean isCameraPermissionAlertText() {
        String text = getSystemAlertText();
        boolean isCamera = text != null && text.contains("Camera");
        log.info("Native system alert text: '{}' — is camera permission dialog: {}", text, isCamera);
        return isCamera;
    }

    @Step("Check whether the currently displayed native system alert is the microphone permission dialog")
    public boolean isMicrophonePermissionAlertText() {
        String text = getSystemAlertText();
        boolean isMicrophone = text != null && text.contains("Microphone");
        log.info("Native system alert text: '{}' — is microphone permission dialog: {}", text, isMicrophone);
        return isMicrophone;
    }

    @Step("Tap 'Allow' on the currently displayed native system alert via 'mobile: alert'")
    public void allowSystemAlert() {
        log.info("Tapping 'Allow' on native system alert via 'mobile: alert'");
        IOSDriver driver = (IOSDriver) DriverManager.getDriver();
        driver.executeScript("mobile: alert", Map.of("action", "accept", "buttonLabel", "Allow"));
    }

    @Step("Tap 'Don't Allow' on the currently displayed native system alert via 'mobile: alert'")
    public void denySystemAlert() {
        log.info("Tapping 'Don't Allow' on native system alert via 'mobile: alert'");
        IOSDriver driver = (IOSDriver) DriverManager.getDriver();
        driver.executeScript("mobile: alert", Map.of("action", "accept", "buttonLabel", "Don't Allow"));
    }
}
