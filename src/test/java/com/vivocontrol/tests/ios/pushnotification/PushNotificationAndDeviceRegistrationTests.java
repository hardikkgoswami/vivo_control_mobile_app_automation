package com.vivocontrol.tests.ios.pushnotification;

import com.vivocontrol.base.CallBannerUtil;
import com.vivocontrol.base.ChromeDriverManager;
import com.vivocontrol.base.DriverManager;
import com.vivocontrol.base.IOSBaseTest;
import com.vivocontrol.pages.ios.AccountPage;
import com.vivocontrol.pages.ios.HomePage;
import com.vivocontrol.pages.ios.IncomingCallPage;
import com.vivocontrol.pages.ios.NotificationCenterPage;
import com.vivocontrol.pages.ios.PhoneLoginPage;
import com.vivocontrol.pages.ios.SettingsPage;
import com.vivocontrol.pages.web.DoorPanelPage;
import io.qameta.allure.*;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * PushNotificationAndDeviceRegistrationTests — iOS
 *
 * Test suite for US-011 — Push Notification and Device Registration (P4). Reuses the
 * same IncomingCallPage/DoorPanelPage infra proven out for US-009
 * (tests/ios/incomingcall/IncomingVoipCallTests.java) — the trigger mechanism (web door
 * panel places a call → VoIP push) is identical; this class checks the push's silent
 * delivery characteristics rather than the call-receipt surface itself.
 *
 * Covers (of the tracker's 6 TS-011 scenarios, these 4 are feasible black-box — see
 * below for why the other 2 aren't):
 *   TS-011-03 — PROXY — unanswered VoIP call → missed-call notification in Notification Center
 *              (known-bug — EXPECTED TO FAIL, see below)
 *   TS-011-04 — VoIP push received → no standard alert/banner shown, CallKit used instead
 *   TS-011-05 — PARTIAL — Notifications permission denied → app doesn't crash
 *   TS-011-06 — PROXY — logout → device stops receiving VoIP push
 *
 * NOT automated (feasibility analysis, 2026-08-03):
 *   TS-011-01 (register device API called with push+VoIP tokens on first login) — no
 *   known /api/v1/app_devices/register endpoint confirmed on staging, and no
 *   proxy/mitm/log-capture infra in this suite to observe the app's own outgoing
 *   network calls. Same gap already documented for TS-009-08 in IncomingVoipCallTests.
 *   TS-011-02 (APNs token rotates → update device API called) — same observability gap
 *   as TS-011-01, compounded by no way to force an APNs token rotation on demand; it's
 *   entirely OS-controlled.
 *
 * TS-011-04's negative assertion (IncomingCallPage.isStandardNotificationAlertDisplayed())
 * checks for the absence of an XCUIElementTypeAlert element during the push-delivery
 * window — a real, checkable proxy for "no standard alert/banner," but it can't rule out
 * a Notification Center list entry or an app-icon badge, since neither requires an
 * XCUIElementTypeAlert and this suite doesn't inspect the locked/backgrounded state.
 * The positive half — CallKit's full-screen UI appearing instead — reuses
 * IncomingCallPage.isDisplayed(), already proven in TS-009-01. AC-011-D's "no alert,
 * banner, or badge" is also largely an OS/PushKit guarantee for VoIP pushes rather than
 * app-controlled behavior, so this test is best read as a smoke check on that contract,
 * not a deep app-logic test. Confirmed via live run (2026-08-10) — the alert-presence
 * check via findElements(By.xpath("//XCUIElementTypeAlert")) is a new pattern for this
 * suite (no prior class queried elements this way), and the locator and timing hold up.
 *
 * TS-011-05 is PARTIAL by design: it can only prove the "no crash" half of the AC.
 * "Registration not attempted" hits the same client-observability gap as TS-011-01 —
 * nothing to assert against without a backend hook. It uses new SettingsPage methods
 * (disableNotificationPermission()/enableNotificationPermission()) that navigate
 * Settings > Notifications > Vivo Control > Allow Notifications, modeled on the same
 * app-approach as the existing Airplane Mode/Wi-Fi toggles. The Vivo Control cell and
 * Allow Notifications switch locators are confirmed via live Appium Inspector XML
 * (2026-08-03) — see SettingsPage's field doc. Still NOT YET VERIFIED live: the
 * `mobile: scroll` calls used to reach both the Notifications row (main Settings list)
 * and the Vivo Control row (Notifications app list), neither of which is visible
 * without scrolling on this device, and the mobile:tap mechanism used to flip the
 * switch (borrowed from the Wi-Fi switch's working approach, but not yet confirmed for
 * this specific switch — see SettingsPage.tapAllowNotificationsSwitch()'s comment).
 * Turning notification permission off does NOT need an app reinstall — unlike the initial
 * first-launch permission prompt, it's revocable any time via Settings, the same way
 * Airplane Mode is (see SettingsPage's own class doc for that precedent). The test
 * restores permission to ON afterward in a finally block so it doesn't leave the
 * device in an altered state for other classes (e.g. TS-011-04, US-009) that assume
 * standard notification behavior.
 *
 * TS-011-03 is a PROXY, not a direct test of AC-011-C: the AC describes a server-
 * pushed "standard remote push" notification, but no push-injection capability exists
 * in this suite to originate one (see the NOT-automated notes this class used to carry
 * for this gap). What's actually exercised instead — proposed by the user (2026-08-03)
 * — is a locally-generated missed-call notification: trigger a call from the door
 * panel, deliberately never touch the incoming-call UI, then cancel the call from the
 * panel side (DoorPanelPage.clickCancelButton(), already proven for TS-009-style
 * flows) to end the unanswered call deterministically rather than waiting on an
 * unknown/unconfirmed ring-timeout duration. CONFIRMED live (2026-09-17): cancelling
 * from the panel side while the device never interacts does NOT produce a missed-call
 * notification — per the user, this is a real product bug (an unanswered/cancelled
 * call should leave one), not a test-approach problem, so this test is now tagged
 * groups={"known-bug"} and EXPECTED TO FAIL until the app is fixed (excluded from the
 * default suite run — see testng-ios.xml). NotificationCenterPage's swipe-down/up
 * gestures and notification-cell locator are otherwise confirmed working (the swipe
 * itself completes and Notification Center opens/closes correctly); only the presence
 * check for a Vivo Control notification comes back false.
 *
 * TS-011-06 is a PROXY, not a direct test of "device unregister API called": no
 * backend endpoint exists to verify device-registry state from the client — the same
 * gap SignOutApiTests.java already documents for US-004's TS-004-04. Re-testing that
 * logout itself succeeds (already fully covered by US-004's SignOutTests.java) would
 * add no new signal about unregistration specifically, so this test does something
 * different: it checks the functional CONSEQUENCE of unregistration instead of the API
 * call itself. After logging out, it triggers a call from the web door panel and
 * verifies no CallKit incoming-call UI appears — the backend should stop routing push
 * notifications to a device it no longer has registered for that unit. IMPORTANT
 * caveat: this can't distinguish "the unregister API fired correctly" from "the
 * backend declines to route calls to a logged-out session for some other reason
 * entirely unrelated to device registration" — a false pass is possible if the backend
 * gates call routing on session/auth state rather than device-registry state. Logs
 * back in afterward in a finally block to restore session state for later tests (also
 * redundant with resetBeforeEachTest()'s own re-login check, kept explicit here for
 * clarity when this test is run standalone). NOT YET VERIFIED live.
 */
@Epic("Vivo Control iOS")
@Feature("US-011 — Push Notification and Device Registration")
public class PushNotificationAndDeviceRegistrationTests extends IOSBaseTest {

    private HomePage              homePage;
    private IncomingCallPage      incomingCallPage;
    private DoorPanelPage         doorPanel;
    private SettingsPage          settingsPage;
    private NotificationCenterPage notificationCenterPage;

    // ── Setup / Teardown ─────────────────────────────────────────────────────

    @BeforeClass(alwaysRun = true)
    @Override
    public void setUp() {
        super.setUp();
        homePage               = new HomePage();
        incomingCallPage       = new IncomingCallPage();
        settingsPage           = new SettingsPage();
        notificationCenterPage = new NotificationCenterPage();
        if (new PhoneLoginPage().isDisplayed(5)) {
            loginToApp();
        }
        ChromeDriverManager.initChromeDriver();
        doorPanel = new DoorPanelPage();
    }

    @BeforeMethod(alwaysRun = true)
    @Override
    public void resetBeforeEachTest() {
        log.info("Step 1 — launching app");
        DriverManager.activateApp();
        if (!homePage.isDisplayed()) {
            log.info("Step 2 — login screen detected, logging in");
            loginToApp();
        } else {
            log.info("Step 2 — already logged in, skipping login");
        }
    }

    @AfterClass(alwaysRun = true)
    @Override
    public void tearDown() {
        try {
            ChromeDriverManager.quitChromeDriver();
        } finally {
            super.tearDown();
        }
    }

    // ── TS-011-04 ────────────────────────────────────────────────────────────
    // AC-011-D: a VoIP push must not generate a standard iOS alert, banner, or badge —
    // it's handled silently and presented via CallKit instead.

    @Test(priority = 0,
          description = "TS-011-04: VoIP push received → no standard alert/banner shown, CallKit used instead")
    @Story("US-011 Push Notification and Device Registration")
    @Severity(SeverityLevel.NORMAL)
    @Description("AC-011-D: Trigger a call from the web door panel and, during the push-delivery " +
                 "window before interacting with the call UI, verify no standard XCUIElementTypeAlert " +
                 "element is present. Then verify the CallKit full-screen incoming call UI appears " +
                 "instead, confirming the push was handled silently via CallKit. Does not rule out a " +
                 "Notification Center entry or app-icon badge — see class doc.")
    public void voipPushShowsNoStandardAlertAndUsesCallKitInstead() {
        log.info("Running TS-011-04");

        log.info("Verifying Home screen is displayed");
        Assert.assertTrue(homePage.isDisplayed(),
                "TS-011-04 precondition failed: Home screen not visible — app must be logged in");

        log.info("Calling from the web door panel");
        doorPanel.open();
        Assert.assertTrue(doorPanel.isLoaded(), "TS-011-04 setup failed: door panel did not load");
        doorPanel.clickCallButton();

        log.info("Waiting for the VoIP push delivery window before checking for a standard alert");
        try { Thread.sleep(4000); } catch (InterruptedException ignored) {}

        log.info("Verifying no standard iOS alert/banner is shown for the VoIP push");
        Assert.assertFalse(incomingCallPage.isStandardNotificationAlertDisplayed(),
                "TS-011-04: a VoIP push must not raise a standard iOS alert/banner element");

        log.info("Waiting for the incoming call banner and tapping it, retrying up to 3x — see " +
                "CallBannerUtil");
        CallBannerUtil.tapBannerUntilCallKitAppears(incomingCallPage, "TS-011-04",
                "TS-011-04: CallKit full-screen incoming call UI never appeared after 3 banner-tap " +
                "attempts — the VoIP push was not handled via CallKit as AC-011-D requires");

        log.info("Declining to leave the device in a stable state");
        incomingCallPage.tapDecline();

        log.info("TS-011-04 PASSED");
    }

    // ── TS-011-05 (PARTIAL) ──────────────────────────────────────────────────
    // AC-011: denying push permission must not crash the app. "Registration not
    // attempted" is not verifiable here — see class doc.

    @Test(priority = 1,
          description = "TS-011-05 (PARTIAL): Notifications permission denied → app doesn't crash")
    @Story("US-011 Push Notification and Device Registration")
    @Severity(SeverityLevel.NORMAL)
    @Description("PARTIAL — only covers the 'no crash' half of the AC; 'registration not attempted' " +
                 "is not client-observable (see class doc). Turns off Notifications permission for the " +
                 "app via Settings, reactivates the app and confirms Home still loads, then triggers a " +
                 "call from the door panel and confirms the app stays stable and reaches CallKit rather " +
                 "than crashing. Restores Notifications permission to ON afterward regardless of outcome.")
    public void notificationPermissionDeniedDoesNotCrashApp() {
        log.info("Running TS-011-05 (PARTIAL)");

        try {
            log.info("Turning off Notifications permission via Settings");
            settingsPage.disableNotificationPermission();

            log.info("Reactivating Vivo Control after the Settings detour");
            DriverManager.activateApp();

            log.info("Verifying Home screen still loads with notifications denied — no crash on relaunch");
            Assert.assertTrue(homePage.isDisplayed(),
                    "TS-011-05: Home screen must still load after denying Notifications permission");

            log.info("Calling from the web door panel with notifications denied");
            doorPanel.open();
            Assert.assertTrue(doorPanel.isLoaded(), "TS-011-05 setup failed: door panel did not load");
            doorPanel.clickCallButton();

            log.info("Waiting for the incoming call banner and tapping it, retrying up to 3x — see " +
                    "CallBannerUtil. Reaching CallKit this way also confirms the app stayed stable " +
                    "rather than crashing.");
            CallBannerUtil.tapBannerUntilCallKitAppears(incomingCallPage, "TS-011-05",
                    "TS-011-05: CallKit full-screen incoming call UI never appeared after 3 banner-tap " +
                    "attempts with Notifications permission denied — the app failed to reach CallKit " +
                    "(possibly crashed) rather than a banner-tap calibration issue");

            log.info("Declining to leave the device in a stable state");
            incomingCallPage.tapDecline();

            log.info("TS-011-05 PASSED (partial — see class doc)");
        } finally {
            log.info("Restoring Notifications permission to ON");
            settingsPage.enableNotificationPermission();
            DriverManager.activateApp();
        }
    }

    // ── TS-011-03 (PROXY) ────────────────────────────────────────────────────
    // AC-011-C: a push notification must be displayed. Exercised here via a
    // locally-generated missed-call notification rather than a server-pushed standard
    // remote push — see class doc for why, and for what's not yet verified.
    //
    // CONFIRMED live (2026-09-17): cancelling the call from the panel side does NOT
    // produce a missed-call notification in Notification Center — per the user, this
    // is a real product bug (an unanswered/cancelled call should leave a missed-call
    // notification), not a test-approach problem, so no fallback (e.g. waiting out a
    // real ring-timeout instead of Cancel) is being tried. groups={"known-bug"} —
    // EXPECTED TO FAIL until the app is fixed; excluded from the default suite run
    // (see testng-ios.xml's <groups><run><exclude name="known-bug"/></run></groups>).
    // Run deliberately with `mvn test -Dplatform=ios -Dgroups=known-bug`.

    @Test(priority = 2, groups = {"known-bug"},
          description = "TS-011-03 (PROXY): Unanswered VoIP call → missed-call notification shown in Notification Center")
    @Story("US-011 Push Notification and Device Registration")
    @Severity(SeverityLevel.NORMAL)
    @Description("PROXY for AC-011-C using a locally-generated missed-call notification, not a " +
                 "server-pushed remote push (see class doc). Triggers a call from the web door panel, " +
                 "deliberately never interacts with the incoming-call UI, cancels the call from the " +
                 "panel side to end it as unanswered, then opens Notification Center and verifies a " +
                 "Vivo Control notification is present. EXPECTED TO FAIL: confirmed live (2026-09-17) " +
                 "that no missed-call notification appears after a panel-cancelled unanswered call — a " +
                 "real product bug, not a test defect. EXCLUDED from the default iOS suite run via the " +
                 "'known-bug' group (see testng-ios.xml) — run explicitly with -Dgroups=known-bug.")
    public void unansweredCallShowsMissedCallNotification() {
        log.info("Running TS-011-03 (PROXY)");

        log.info("Verifying Home screen is displayed");
        Assert.assertTrue(homePage.isDisplayed(),
                "TS-011-03 precondition failed: Home screen not visible — app must be logged in");

        log.info("Calling from the web door panel");
        doorPanel.open();
        Assert.assertTrue(doorPanel.isLoaded(), "TS-011-03 setup failed: door panel did not load");
        doorPanel.clickCallButton();

        log.info("Waiting for the VoIP push delivery window — deliberately not touching the incoming call UI");
        try { Thread.sleep(8000); } catch (InterruptedException ignored) {}

        log.info("Cancelling the call from the panel side — caller ends the unanswered call");
        doorPanel.clickCancelButton();

        log.info("Verifying the panel's ringing/Cancel state clears");
        Assert.assertTrue(doorPanel.isRingingClearedOnPanel(),
                "TS-011-03: door panel's ringing/Cancel UI must clear after cancelling the unanswered call");

        log.info("Opening Notification Center to check for a missed-call notification");
        notificationCenterPage.open();

        try {
            log.info("Verifying a Vivo Control notification is present in Notification Center");
            Assert.assertTrue(notificationCenterPage.isVivoControlNotificationDisplayed(),
                    "TS-011-03: a Vivo Control missed-call notification must be shown in Notification " +
                    "Center after an unanswered call");
        } finally {
            log.info("Closing Notification Center to leave the device in a stable state");
            notificationCenterPage.close();
        }

        log.info("TS-011-03 PASSED (proxy — see class doc)");
    }

    // ── TS-011-06 (PROXY) ────────────────────────────────────────────────────
    // Device unregister API call isn't client-observable (same gap as TS-004-04).
    // Checks the functional consequence instead — see class doc for the caveat.

    @Test(priority = 3,
          description = "TS-011-06 (PROXY): Logout → device stops receiving VoIP push")
    @Story("US-011 Push Notification and Device Registration")
    @Severity(SeverityLevel.NORMAL)
    @Description("PROXY — no backend endpoint exists to verify device-registry state directly (see " +
                 "class doc). Logs out, then triggers a call from the web door panel and verifies no " +
                 "CallKit incoming-call UI appears — the functional consequence of the backend no " +
                 "longer routing push notifications to an unregistered device. Cannot distinguish this " +
                 "from the backend gating call routing on session/auth state instead of device " +
                 "registration — see class doc caveat. Logs back in afterward regardless of outcome.")
    public void logoutStopsIncomingVoipPush() {
        log.info("Running TS-011-06 (PROXY)");
        boolean callKitAppeared = false;

        try {
            log.info("Verifying Home screen is displayed before logging out");
            Assert.assertTrue(homePage.isDisplayed(),
                    "TS-011-06 precondition failed: Home screen not visible — app must be logged in");

            log.info("Navigating to Account screen to log out");
            AccountPage accountPage = homePage.navigateToAccountScreen();
            accountPage.tapSignOutButton();

            PhoneLoginPage loginPage;
            if (accountPage.isSignOutDialogDisplayed()) {
                log.info("Sign Out confirmation dialog appeared — confirming");
                loginPage = accountPage.confirmSignOut();
            } else {
                loginPage = new PhoneLoginPage();
            }
            Assert.assertTrue(loginPage.isDisplayed(),
                    "TS-011-06: Phone Login screen must appear after signing out");

            log.info("Calling from the web door panel while logged out");
            doorPanel.open();
            Assert.assertTrue(doorPanel.isLoaded(), "TS-011-06 setup failed: door panel did not load");
            doorPanel.clickCallButton();

            log.info("Waiting up to 15s to confirm no CallKit incoming-call UI appears while logged out");
            callKitAppeared = incomingCallPage.isDisplayed(15);

            Assert.assertFalse(callKitAppeared,
                    "TS-011-06: CallKit incoming call UI must NOT appear after logout — the device " +
                    "should no longer be registered to receive push notifications for this unit");

            log.info("TS-011-06 PASSED (proxy — see class doc)");
        } finally {
            if (callKitAppeared) {
                log.info("CallKit UI appeared unexpectedly — declining it to leave the device stable");
                try {
                    incomingCallPage.tapDecline();
                } catch (Exception e) {
                    log.warn("Failed to decline incoming call during cleanup", e);
                }
            }
            log.info("Cancelling the call from the panel side to leave it in a stable state");
            try {
                doorPanel.clickCancelButton();
            } catch (Exception e) {
                log.warn("Failed to cancel call on panel during cleanup (may have already cleared)", e);
            }

            log.info("Logging back in to restore session state for subsequent tests");
            try {
                if (new PhoneLoginPage().isDisplayed(5)) {
                    loginToApp();
                }
            } catch (Exception e) {
                log.warn("Failed to log back in during cleanup", e);
            }
        }
    }
}
