package com.vivocontrol.tests.android.doorunlockshortcut;

import com.vivocontrol.base.BaseTest;
import com.vivocontrol.base.DriverManager;
import com.vivocontrol.pages.android.DoorShortcutPage;
import com.vivocontrol.pages.android.HomePage;
import com.vivocontrol.pages.android.PhoneLoginPage;
import com.vivocontrol.utils.AdbUtil;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.nativekey.AndroidKey;
import io.appium.java_client.android.nativekey.KeyEvent;
import io.qameta.allure.*;
import org.testng.Assert;
import org.testng.ITestResult;
import org.testng.annotations.*;

/**
 * DoorUnlockShortcutTests — Android
 *
 * Tests for US-007 — Door Unlock via App Shortcut (non-voice scenarios).
 *
 * Covers:
 *   TS-007-01 — Slide shortcut dispatches triggerZone API call
 *   TS-007-02 — Success overlay shows correct door name
 *   TS-007-03 — Success overlay auto-dismisses within ~3 seconds
 *   TS-007-05 — Lock screen shows overlay without keyguard dismiss
 *   TS-007-08 — API failure (airplane mode) shows error overlay
 *   TS-007-09 — Unauthenticated user is redirected to login screen
 *
 * PREREQUISITES before running:
 *   1. Verify overlay resource-ids in DoorShortcutPage via Appium Inspector on a live unlock.
 *   2. Set ZONE_ID / ZONE_NAME to a real zone in your staging environment.
 *   3. The app is single-activity (/.ui.MainActivity). AdbUtil.launchUnlockActivity()
 *      targets MainActivity — confirm intent extras match the app's shortcut intent structure.
 */
@Epic("Vivo Control Android")
@Feature("US-007 — Door Unlock via App Shortcut")
public class DoorUnlockShortcutTests extends BaseTest {

    // Update these with real staging values — verify via Appium Inspector / backend team
    private static final String ZONE_ID   = "zone-1";
    private static final String ZONE_NAME = "Front Door";

    private HomePage         homePage;
    private DoorShortcutPage shortcutPage;

    // ── Setup ────────────────────────────────────────────────────────────────

    @BeforeClass(alwaysRun = true)
    @Override
    public void setUp() {
        super.setUp();
        homePage     = new HomePage();
        shortcutPage = new DoorShortcutPage();
        if (new PhoneLoginPage().isDisplayed(5)) {
            loginToApp();
        }
    }

    @BeforeMethod(alwaysRun = true)
    @Override
    public void resetBeforeEachTest() {
        log.info("Pre-test check — ensuring user is logged in");
        DriverManager.activateApp();
        ensureLoggedIn();
    }

    /**
     * Guarantees the app is on the Home screen before each test.
     *
     * Decision tree:
     *   1. Home screen visible                          → already logged in, continue
     *   2. Login screen visible                         → login and continue
     *   3. Unexpected screen (mid-flow after failure)   → terminate + relaunch + repeat check
     *
     * This handles the normal case (stay logged in between tests), the TS-007-09 case
     * (app data was cleared → login screen shows on next activate), and any unexpected
     * state left behind by a previous test failure.
     */
    private void ensureLoggedIn() {
        // Case 1: already on Home screen — nothing to do
        if (homePage.isDisplayed()) {
            log.info("Login check PASSED — Home screen visible, user is logged in");
            return;
        }

        // Case 2: Login screen is visible — log in now
        if (new PhoneLoginPage().isDisplayed(5)) {
            log.info("Login check: Login screen detected — proceeding with login");
            loginToApp();
            log.info("Login check PASSED — logged in successfully");
            return;
        }

        // Case 3: App is on an unexpected screen (e.g., mid-flow after a test failure)
        log.warn("Login check: Unexpected screen state — resetting app and re-checking");
        DriverManager.terminateApp();
        DriverManager.activateApp();

        if (new PhoneLoginPage().isDisplayed(10)) {
            log.info("Login check: Login screen visible after reset — logging in");
            loginToApp();
            log.info("Login check PASSED — logged in successfully after reset");
        } else {
            Assert.assertTrue(
                homePage.isDisplayed(10),
                "Pre-test login check failed: neither Home nor Login screen is reachable " +
                "after app reset — check for unexpected dialogs or crash state"
            );
            log.info("Login check PASSED — Home screen visible after reset");
        }
    }

    @AfterMethod(alwaysRun = true)
    @Override
    public void captureOnFailure(ITestResult result) {
        super.captureOnFailure(result);
        DriverManager.terminateApp();
    }

    @AfterClass(alwaysRun = true)
    @Override
    public void tearDown() {
        try {
            ((AndroidDriver) DriverManager.getDriver()).pressKey(new KeyEvent(AndroidKey.HOME));
        } catch (Exception e) {
            log.warn("tearDown — could not press HOME: {}", e.getMessage());
        } finally {
            super.tearDown();
        }
    }

    // ── Tests ────────────────────────────────────────────────────────────────

    @Test(priority = 0, groups = "doorunlockshortcut",
          description = "TS-007-01: Slide shortcut dispatches door unlock API call")
    @Story("US-007 — Door Unlock via App Shortcut")
    @Severity(SeverityLevel.BLOCKER)
    @Description(
        "Given the user is logged in and the home screen door shortcut is visible, " +
        "perform the slide-to-open gesture at 85% (above the 80% unlock threshold). " +
        "Verify the 'Door Opened' toast appears — the toast is only rendered after the backend " +
        "processes the unlock request and returns a success response, confirming the API was dispatched."
    )
    public void slideShortcutCallsTriggerZoneApi() {
        log.info("Running TS-007-01");

        // ── Step 1: Verify shortcut visible ──────────────────────────────────
        Assert.assertTrue(
            shortcutPage.isDoorShortcutVisible(),
            "TS-007-01 Step 1 failed: 'Slide to Open' shortcut not visible on Home screen"
        );
        log.info("TS-007-01 Step 1 PASSED — Door shortcut visible");

        // ── Step 2: Perform slide gesture at 85% ─────────────────────────────
        Assert.assertTrue(
            shortcutPage.performSlideGesture(0.85),
            "TS-007-01 Step 2 failed: Slide gesture could not be performed"
        );
        log.info("TS-007-01 Step 2 — Slide gesture performed at 85%");

        // ── Step 3: Verify 'Door Opened' toast appears ────────────────────────
        // The toast is rendered only after the backend processes the unlock API request.
        // Its appearance is direct proof that the shortcut wired up to the API and got a response.
        Assert.assertTrue(
            shortcutPage.isSuccessOverlayDisplayed(),
            "TS-007-01 Step 3 failed: 'Door Opened' toast did not appear within 5 s — " +
            "the slide may not have reached the unlock threshold, or the backend did not respond. " +
            "Confirm startX/endX in logs cover the full slide track, and check network connectivity."
        );
        log.info("TS-007-01 PASSED — 'Door Opened' toast confirmed; unlock API was dispatched and processed");
    }

    @Test(priority = 1, groups = "doorunlockshortcut",
          description = "TS-007-02: Success overlay shows correct door name after slide unlock")
    @Story("US-007 — Door Unlock via App Shortcut")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
        "Given the user is logged in and the home screen door shortcut is visible, " +
        "perform the slide-to-open gesture at 85%. " +
        "Verify the unlock success overlay appears and displays the correct door name " +
        "matching the label shown on the home screen shortcut."
    )
    public void successOverlayShowsCorrectDoorName() {
        log.info("Running TS-007-02");

        // ── Step 1: Verify shortcut visible and capture door name ─────────────
        Assert.assertTrue(
            shortcutPage.isDoorShortcutVisible(),
            "TS-007-02 Step 1 failed: 'Slide to Open' shortcut not visible on Home screen"
        );
        String expectedDoorName = shortcutPage.getDoorName();
        log.info("TS-007-02 Step 1 PASSED — Door name on shortcut: '{}'", expectedDoorName);

        // ── Step 2: Perform slide gesture ────────────────────────────────────
        Assert.assertTrue(
            shortcutPage.performSlideGesture(0.85),
            "TS-007-02 Step 2 failed: Slide gesture could not be performed"
        );
        log.info("TS-007-02 Step 2 — Slide gesture performed at 85%");

        // ── Step 3: Verify success overlay appears ────────────────────────────
        Assert.assertTrue(
            shortcutPage.isSuccessOverlayDisplayed(),
            "TS-007-02 Step 3 failed: Success overlay not displayed after slide gesture — " +
            "verify overlay resource-ids via Appium Inspector on a live unlock"
        );
        log.info("TS-007-02 Step 3 PASSED — Success overlay visible");

        // ── Step 4: Verify overlay shows correct door name ────────────────────
        String overlayDoorName = shortcutPage.getSuccessOverlayDoorName();
        Assert.assertFalse(
            overlayDoorName.isEmpty(),
            "TS-007-02 Step 4 failed: Door name is empty on success overlay — " +
            "verify tvUnlockDoorName resource-id via Appium Inspector"
        );
        if (!expectedDoorName.isEmpty()) {
            Assert.assertEquals(
                overlayDoorName, expectedDoorName,
                "TS-007-02 Step 4 failed: Overlay door name '" + overlayDoorName +
                "' does not match shortcut label '" + expectedDoorName + "'"
            );
        }
        log.info("TS-007-02 PASSED — Success overlay shows correct door name: '{}'", overlayDoorName);
    }

    @Test(priority = 2, groups = "doorunlockshortcut",
          description = "TS-007-03: Success overlay auto-dismisses within ~3 seconds")
    @Story("US-007 — Door Unlock via App Shortcut")
    @Severity(SeverityLevel.NORMAL)
    @Description(
        "Given the user performs a successful slide unlock on the home screen shortcut, " +
        "the success overlay should automatically disappear within approximately 3 seconds. " +
        "Verify the overlay appears after the gesture and disappears within 8 seconds " +
        "(5 s above the expected ~3 s gives tolerance for device lag). " +
        "Verify the home screen shortcut is accessible again after dismissal."
    )
    public void overlayAutoDismissesAfterThreeSeconds() {
        log.info("Running TS-007-03");

        // ── Step 1: Verify shortcut visible ──────────────────────────────────
        Assert.assertTrue(
            shortcutPage.isDoorShortcutVisible(),
            "TS-007-03 Step 1 failed: 'Slide to Open' shortcut not visible on Home screen"
        );
        log.info("TS-007-03 Step 1 PASSED — Door shortcut visible");

        // ── Step 2: Perform slide gesture ────────────────────────────────────
        Assert.assertTrue(
            shortcutPage.performSlideGesture(0.85),
            "TS-007-03 Step 2 failed: Slide gesture could not be performed"
        );
        log.info("TS-007-03 Step 2 — Slide gesture performed at 85%");

        // ── Step 3: Wait for overlay to appear then auto-dismiss (measures elapsed) ─
        long elapsedMs = shortcutPage.waitForOverlayToAutoDismiss(8);
        Assert.assertNotEquals(elapsedMs, -1L,
            "TS-007-03 Step 3 failed: Overlay did not appear or did not auto-dismiss within 8 s — " +
            "expected auto-dismiss at approximately 3 s; " +
            "verify overlay locators via Appium Inspector"
        );
        log.info("TS-007-03 Step 3 PASSED — Overlay auto-dismissed after {} ms", elapsedMs);

        if (elapsedMs > 5000) {
            log.warn("TS-007-03 timing note: overlay dismissed after {} ms — expected ~3000 ms", elapsedMs);
        }

        // ── Step 4: Verify home screen shortcut is restored ───────────────────
        Assert.assertTrue(
            shortcutPage.isHomeShortcutRestoredAfterDismiss(),
            "TS-007-03 Step 4 failed: Home screen shortcut not visible after overlay dismissed"
        );
        log.info("TS-007-03 PASSED — Overlay auto-dismissed in {} ms; Home shortcut restored", elapsedMs);
    }

    @Test(priority = 3, groups = "doorunlockshortcut",
          description = "TS-007-05: Lock screen shows unlock overlay without requiring keyguard dismiss")
    @Story("US-007 — Door Unlock via App Shortcut")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
        "Lock the device, then start MainActivity via ADB with door intent extras " +
        "(simulating a lock screen shortcut tap). " +
        "Verify the 'Door Opened' toast is visible over the lock screen " +
        "without the user having to unlock the device first. " +
        "UiAutomator2 can inspect elements displayed over the keyguard without dismissing it."
    )
    public void lockScreenShowsOverlayWithoutKeyguardDismiss() {
        log.info("Running TS-007-05");

        AndroidDriver android = (AndroidDriver) DriverManager.getDriver();

        // ── Step 1: Lock the device ───────────────────────────────────────────
        log.info("TS-007-05 Step 1 — Locking device");
        android.pressKey(new KeyEvent(AndroidKey.POWER));
        try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
        log.info("TS-007-05 Step 1 PASSED — Device locked");

        try {
            // ── Step 2: Launch UnlockDoorActivity via ADB ─────────────────────────
            log.info("TS-007-05 Step 2 — Launching UnlockDoorActivity via ADB intent");
            AdbUtil.launchUnlockActivity(ZONE_ID, ZONE_NAME);
            try { Thread.sleep(1500); } catch (InterruptedException ignored) {}
            log.info("TS-007-05 Step 2 — UnlockDoorActivity intent fired");

            // ── Step 3: Verify overlay visible over lock screen ───────────────────
            log.info("TS-007-05 Step 3 — Checking for unlock overlay over lock screen");
            Assert.assertTrue(
                shortcutPage.isOverlayVisibleOverLockScreen(),
                "TS-007-05 Step 3 failed: 'Door Opened' toast not visible over lock screen — " +
                "confirm the app's MainActivity or its window flags allow display over the keyguard"
            );
            log.info("TS-007-05 PASSED — Unlock overlay visible over lock screen without keyguard dismiss");

        } finally {
            // ── Cleanup: wake and unlock device ──────────────────────────────────
            android.pressKey(new KeyEvent(AndroidKey.POWER));
            try { Thread.sleep(500); } catch (InterruptedException ignored) {}
            try {
                android.unlockDevice();
            } catch (Exception e) {
                log.warn("TS-007-05 cleanup — unlockDevice failed: {}", e.getMessage());
            }
            log.info("TS-007-05 cleanup — Device woken and unlocked");
        }
    }

    @Test(priority = 4, groups = "doorunlockshortcut",
          description = "TS-007-08: API failure (airplane mode) shows error overlay on the shortcut screen")
    @Story("US-007 — Door Unlock via App Shortcut")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
        "Enable airplane mode to cut all network access. " +
        "Perform the slide-to-open gesture on the home screen shortcut. " +
        "Verify an error overlay is shown indicating the unlock request failed. " +
        "Disable airplane mode in cleanup to restore connectivity for subsequent tests."
    )
    public void apiFailureShowsErrorOverlay() {
        log.info("Running TS-007-08");

        // ── Step 1: Enable airplane mode ─────────────────────────────────────
        log.info("TS-007-08 Step 1 — Enabling airplane mode to simulate API failure");
        AdbUtil.enableAirplaneMode();
        try { Thread.sleep(1500); } catch (InterruptedException ignored) {}
        log.info("TS-007-08 Step 1 PASSED — Airplane mode enabled");

        try {
            // ── Step 2: Verify shortcut still visible ─────────────────────────────
            Assert.assertTrue(
                shortcutPage.isDoorShortcutVisible(),
                "TS-007-08 Step 2 failed: 'Slide to Open' shortcut not visible after enabling airplane mode"
            );
            log.info("TS-007-08 Step 2 PASSED — Door shortcut visible with no network");

            // ── Step 3: Perform slide gesture ────────────────────────────────────
            Assert.assertTrue(
                shortcutPage.performSlideGesture(0.85),
                "TS-007-08 Step 3 failed: Slide gesture could not be performed"
            );
            log.info("TS-007-08 Step 3 — Slide gesture performed at 85% with no network");

            // ── Step 4: Verify error overlay appears ──────────────────────────────
            Assert.assertTrue(
                shortcutPage.isErrorOverlayDisplayed(),
                "TS-007-08 Step 4 failed: Error overlay not displayed after slide with no network — " +
                "verify error overlay resource-ids via Appium Inspector"
            );
            log.info("TS-007-08 PASSED — Error overlay shown when API call fails due to airplane mode");

        } finally {
            // ── Cleanup: restore network ──────────────────────────────────────────
            AdbUtil.disableAirplaneMode();
            try { Thread.sleep(2000); } catch (InterruptedException ignored) {}
            log.info("TS-007-08 cleanup — Airplane mode disabled; network restored");
        }
    }

    @Test(priority = 5, groups = "doorunlockshortcut",
          description = "TS-007-09: Unauthenticated user is redirected to login screen when shortcut is tapped")
    @Story("US-007 — Door Unlock via App Shortcut")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
        "Clear all app data to simulate an unauthenticated or expired session. " +
        "Launch UnlockDoorActivity directly via ADB intent, simulating a shortcut tap " +
        "from a device where the user is not logged in. " +
        "Verify the app redirects to the Phone Number Login screen rather than showing the unlock overlay. " +
        "NOTE: This test clears app data — it is ordered last (priority 5). " +
        "The @BeforeMethod for subsequent tests will re-login automatically if needed."
    )
    public void unauthenticatedUserRedirectedToLogin() {
        log.info("Running TS-007-09");

        // ── Step 1: Clear all app data to remove auth tokens ──────────────────
        log.info("TS-007-09 Step 1 — Clearing app data to simulate logged-out state");
        AdbUtil.clearAppData();
        try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
        log.info("TS-007-09 Step 1 PASSED — App data cleared; auth tokens removed");

        // ── Step 2: Launch UnlockDoorActivity via ADB (simulates shortcut tap) ─
        log.info("TS-007-09 Step 2 — Launching UnlockDoorActivity as unauthenticated user");
        AdbUtil.launchUnlockActivity(ZONE_ID, ZONE_NAME);
        log.info("TS-007-09 Step 2 — UnlockDoorActivity intent fired");

        // ── Step 3: Verify redirect to login screen ───────────────────────────
        Assert.assertTrue(
            new PhoneLoginPage().isDisplayed(10),
            "TS-007-09 Step 3 failed: Phone Login screen not displayed within 10 s — " +
            "unauthenticated users must be redirected to login before accessing the unlock overlay"
        );
        log.info("TS-007-09 PASSED — Unauthenticated user redirected to Phone Login screen");
    }
}
