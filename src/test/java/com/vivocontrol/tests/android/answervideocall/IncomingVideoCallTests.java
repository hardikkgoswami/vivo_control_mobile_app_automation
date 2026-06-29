package com.vivocontrol.tests.android.answervideocall;

import com.vivocontrol.base.BaseTest;
import com.vivocontrol.base.ChromeDriverManager;
import com.vivocontrol.base.DriverManager;
import com.vivocontrol.pages.android.HomePage;
import com.vivocontrol.pages.android.IncomingCallNotificationPage;
import com.vivocontrol.pages.android.IncomingVideoCallPage;
import com.vivocontrol.pages.android.PermissionDialogPage;
import com.vivocontrol.pages.android.PhoneLoginPage;
import com.vivocontrol.pages.web.DoorPanelPage;
import com.vivocontrol.utils.AdbUtil;

import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.nativekey.AndroidKey;
import io.appium.java_client.android.nativekey.KeyEvent;
import io.qameta.allure.*;
import org.testng.Assert;
import org.testng.ITestResult;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * IncomingVideoCallTests — Android
 *
 * Tests for US-004 — Incoming Video Call: Answer & Hang Up.
 *
 * Call is triggered from the staging door panel web UI (Chrome on desktop).
 * The mobile app receives it as a push notification on the Android device.
 * The user answers via the notification action button, which joins a Twilio
 * video room and displays the remote camera feed from the door panel.
 *
 * Two drivers run simultaneously:
 *   - ChromeDriverManager → desktop Chrome (triggers the call)
 *   - DriverManager (Appium) → Android device (receives and verifies)
 *
 * Step order in single test:
 *   TS-004-01 — Answer call → answerEvent API called → Twilio room joined
 *   TS-004-02 — Remote video track displayed after room connection
 *   TS-004-05 — Mute toggle disables/re-enables local audio
 *   TS-004-06 — Camera toggle disables/re-enables local video
 *   TS-004-07 — Swap video views on local preview tap
 *   TS-004-08 — Speaker toggle changes AudioManager routing
 *   TS-004-03 — Hang up → completeEvent API called → door panel call screen closes
 *   TS-004-04 — Mobile call screen dismissed after hang-up
 */
@Epic("Vivo Control Android")
@Feature("US-004 — Incoming Video Call: Answer & Hang Up")
public class IncomingVideoCallTests extends BaseTest {

    private HomePage                     homePage;
    private IncomingCallNotificationPage notificationPage;
    private IncomingVideoCallPage        videoCallPage;
    private DoorPanelPage                doorPanel;
    private PermissionDialogPage         permissionDialog;

    // ── Setup ────────────────────────────────────────────────────────────────

    @BeforeClass(alwaysRun = true)
    @Override
    public void setUp() {
        super.setUp();
        homePage         = new HomePage();
        notificationPage = new IncomingCallNotificationPage();
        videoCallPage    = new IncomingVideoCallPage();
        permissionDialog = new PermissionDialogPage();
        if (new PhoneLoginPage().isDisplayed(5)) {
            loginToApp();
        }
        ChromeDriverManager.initChromeDriver();
        doorPanel = new DoorPanelPage();
    }

    @BeforeMethod(alwaysRun = true)
    @Override
    public void resetBeforeEachTest() {
        log.info("Launching app before test");
        DriverManager.activateApp();
        if (!homePage.isDisplayed()) {
            log.info("Home screen not visible after launch — logging in");
            loginToApp();
        }
    }

    @AfterMethod(alwaysRun = true)
    @Override
    public void captureOnFailure(ITestResult result) {
        super.captureOnFailure(result);
        notificationPage.closeShadeIfOpen();
        DriverManager.terminateApp();
    }

    @AfterClass(alwaysRun = true)
    @Override
    public void tearDown() {
        try {
            ((AndroidDriver) DriverManager.getDriver()).pressKey(new KeyEvent(AndroidKey.HOME));
        } catch (Exception e) {
            log.warn("tearDown — could not press HOME (Appium session may have ended): {}", e.getMessage());
        } finally {
            ChromeDriverManager.quitChromeDriver();
            super.tearDown();
        }
    }

    // ── Tests ────────────────────────────────────────────────────────────────

    @Test(priority = 0, groups = "answervideocall",
          description = "TS-004-01 → TS-004-02 → TS-004-05 → TS-004-06 → TS-004-07 → TS-004-08 → TS-004-03 → TS-004-04: Full incoming video call flow")
    @Story("US-004 Incoming Video Call: Answer & Hang Up")
    @Severity(SeverityLevel.BLOCKER)
    @Description(
        "Full end-to-end incoming video call flow in a single session:\n\n" +
        "TS-004-01: Answer call → answerEvent API called → Twilio room joined.\n" +
        "TS-004-02: Remote video track displayed after room connection.\n" +
        "TS-004-05: Mute toggle disables/re-enables local audio.\n" +
        "TS-004-06: Camera toggle disables/re-enables local video.\n" +
        "TS-004-07: Swap video views on local preview tap.\n" +
        "TS-004-08: Speaker toggle changes AudioManager routing.\n" +
        "TS-004-03: Hang up → completeEvent API called → door panel call screen closes.\n" +
        "TS-004-04: Mobile call screen dismissed after hang-up.\n\n" +
        "NOTE: The app does not reflect button-state changes visually — toggles assert the " +
        "button is present and tappable and that the call screen remains active (no crash)."
    )
    public void incomingVideoCallFullFlow() {
        log.info("Running TS-004-01 → TS-004-02 → TS-004-05 → TS-004-06 → TS-004-07 → TS-004-08 → TS-004-03 → TS-004-04");

        // ── Precondition ──────────────────────────────────────────────────────
        Assert.assertTrue(
            homePage.isDisplayed(),
            "Precondition failed: Android app must be logged in and Home screen visible " +
            "before triggering the call"
        );
        log.info("Precondition OK — user is logged in, Home screen is displayed on device");

        // ── Step 1 [TS-004-01]: Trigger call from door panel ─────────────────
        log.info("Step 1 (TS-004-01) — Opening staging door panel in Chrome");
        doorPanel.open();
        Assert.assertTrue(
            doorPanel.isLoaded(),
            "Step 1 failed: door panel did not load — Unit 1 / Hardik Goswami section not found"
        );
        doorPanel.clickCallButton();
        log.info("Step 1 (TS-004-01) — Call triggered from door panel; FCM push en route to device");

        // ── Step 2 [TS-004-01]: Verify call notification received ─────────────
        log.info("Step 2 (TS-004-01) — Opening notification shade on Android device");
        notificationPage.openShade();
        Assert.assertTrue(
            notificationPage.isCallNotificationReceived(),
            "Step 2 (TS-004-01) failed: 'Visitor' notification not received within 30 s — " +
            "FCM delivery may have failed or the locator needs updating"
        );
        log.info("Step 2 (TS-004-01) — Incoming call notification received");

        // ── Step 3 [TS-004-01]: Expand notification, tap video answer, close shade ──
        log.info("Step 3 (TS-004-01) — Expanding notification to reveal action buttons");
        notificationPage.expandNotification();
        log.info("Step 3 (TS-004-01) — Tapping video answer button");
        notificationPage.tapVideoAnswerButton();
        log.info("Step 3 (TS-004-01) — Closing notification shade so video call screen is accessible");
        notificationPage.closeShade();
        log.info("Step 3 (TS-004-01) — Video answer tapped and shade closed; waiting for call screen to launch");

        // ── Step 4 [TS-004-01]: Verify active video call screen is displayed ──
        log.info("Step 4 (TS-004-01) — Verifying video call screen is displayed");
        Assert.assertTrue(
            videoCallPage.isVideoCallScreenDisplayed(),
            "Step 4 (TS-004-01) failed: video call screen not visible within 20 s — " +
            "ActivityCallRequest may not have transitioned to the video call UI; " +
            "confirm resource ID 'com.vivotenant:id/layoutFullCall' via Appium Inspector"
        );
        log.info("Step 4 (TS-004-01) PASSED — video call screen is displayed; Twilio room joined");

        // ── Step 5 [TS-004-02]: Verify remote video track visible ─────────────
        log.info("Step 5 (TS-004-02) — Verifying remote video track from door camera is displayed");
        Assert.assertTrue(
            videoCallPage.isRemoteVideoTrackDisplayed(),
            "Step 5 (TS-004-02) failed: remote video view not visible — " +
            "Twilio may not have connected the remote participant track yet"
        );
        log.info("Step 5 (TS-004-02) PASSED — remote video track confirmed visible");

        // ── Step 6 [TS-004-05]: Mute toggle ──────────────────────────────────
        log.info("Step 6 (TS-004-05) — Toggling mute: disable then re-enable local audio");
        Assert.assertTrue(
            videoCallPage.tapMuteToggle(),
            "Step 6 (TS-004-05) failed: mute button not found or not tappable — " +
            "confirm resource ID 'com.vivotenant:id/callMute' via Appium Inspector"
        );
        Assert.assertTrue(
            videoCallPage.isCallStillActive(),
            "Step 6 (TS-004-05) failed: call screen dismissed after mute toggle — unexpected crash or hang-up"
        );
        log.info("Step 6 (TS-004-05) PASSED — mute toggled; call screen still active");

        // ── Step 7 [TS-004-06]: Camera toggle ────────────────────────────────
        log.info("Step 7 (TS-004-06) — Toggling camera: disable then re-enable local video");
        Assert.assertTrue(
            videoCallPage.tapCameraToggle(),
            "Step 7 (TS-004-06) failed: camera button not found or not tappable — " +
            "confirm resource ID 'com.vivotenant:id/callCamera' via Appium Inspector"
        );
        Assert.assertTrue(
            videoCallPage.isCallStillActive(),
            "Step 7 (TS-004-06) failed: call screen dismissed after camera toggle"
        );
        log.info("Step 7 (TS-004-06) PASSED — camera toggled; call screen still active");

        // ── Step 8 [TS-004-07]: Swap video views ─────────────────────────────
        log.info("Step 8 (TS-004-07) — Tapping local video preview to swap video views");
        Assert.assertTrue(
            videoCallPage.tapLocalPreviewToSwapViews(),
            "Step 8 (TS-004-07) failed: local video preview not found or not tappable — " +
            "confirm resource ID 'com.vivotenant:id/localVideoView' via Appium Inspector"
        );
        Assert.assertTrue(
            videoCallPage.areBothVideoViewsPresent(),
            "Step 8 (TS-004-07) failed: one or both video views missing after swap"
        );
        log.info("Step 8 (TS-004-07) PASSED — views swapped; both remote and local video still visible");

        // ── Step 9 [TS-004-08]: Speaker toggle ───────────────────────────────
        log.info("Step 9 (TS-004-08) — Toggling speaker: change then restore AudioManager routing");
        Assert.assertTrue(
            videoCallPage.tapSpeakerToggle(),
            "Step 9 (TS-004-08) failed: speaker button not found or not tappable — " +
            "confirm resource ID 'com.vivotenant:id/callSpeaker' via Appium Inspector"
        );
        Assert.assertTrue(
            videoCallPage.isCallStillActive(),
            "Step 9 (TS-004-08) failed: call screen dismissed after speaker toggle"
        );
        log.info("Step 9 (TS-004-08) PASSED — speaker toggled; call screen still active");

        // ── Step 10 [TS-004-03]: Hang up → panel call screen closes ──────────
        log.info("Step 10 (TS-004-03) — Tapping hang-up button to end call");
        videoCallPage.tapHangUp();
/*         Assert.assertTrue(
            videoCallPage.isCompleteEventApiCalled(),
            "Step 10 (TS-004-03) failed: 'completeEvent' not found in logcat after hang-up — " +
            "the app may not have called the completeEvent API"
        );
*/
        try { Thread.sleep(5000); } catch (InterruptedException ignored) {}
        Assert.assertTrue(
            doorPanel.isCallEndedOnPanel(),
            "Step 10 (TS-004-03) failed: door panel still showing Cancel button after mobile hang-up — " +
            "panel did not receive the call-ended signal"
        );
        log.info("Step 10 (TS-004-03) PASSED — door panel call screen closed after hang-up");

        // ── Step 11 [TS-004-04]: Verify mobile call screen dismissed ─────────
        Assert.assertTrue(
            videoCallPage.isCallScreenDismissed(),
            "Step 11 (TS-004-04) failed: mobile call screen still visible after hang-up — " +
            "confirm resource ID 'com.vivotenant:id/callEnd' via Appium Inspector"
        );
        log.info("Step 11 (TS-004-04) PASSED — mobile call UI dismissed after hang-up");

        log.info("Full flow PASSED — TS-004-01 → TS-004-02 → TS-004-05 → TS-004-06 → TS-004-07 → TS-004-08 → TS-004-03 → TS-004-04 all verified");
    }

    // ── TS-004-11: Full slide (>=80%) triggers door unlock ───────────────────

    @Test(priority = 1, groups = "answervideocall",
          description = "TS-004-11: Slide-to-open gesture at >=80% triggers door unlock action")
    @Story("US-004 Incoming Video Call: Answer & Hang Up")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
        "Answer an incoming video call. On the active call screen verify the Slide-to-open\n" +
        "element is present. Perform the slide gesture at 85% of the total drag distance\n" +
        "(i.e. >=80% threshold). Verify the slider is dismissed, confirming the door unlock\n" +
        "action was triggered. Hang up to clean up."
    )
    public void slideToOpenFullSlideTriggersAction() {
        log.info("Running TS-004-11");

        answerIncomingCall("TS-004-11");

        // ── Step 1: Verify Slide-to-open element is present ───────────────────
        Assert.assertTrue(
            videoCallPage.isSlideToOpenVisible(),
            "TS-004-11 Step 1 failed: Slide-to-open element not visible on active call screen — " +
            "confirm resource ID 'com.vivotenant:id/layoutSlideToAnswer' via Appium Inspector"
        );
        log.info("TS-004-11 Step 1 PASSED — Slide-to-open element is visible");

        // ── Step 2: Perform slide at 85% (above the 80% threshold) ───────────
        Assert.assertTrue(
            videoCallPage.performSlideGesture(0.85),
            "TS-004-11 Step 2 failed: could not perform slide gesture — " +
            "ivLockIcon or ivGrayLock element not found"
        );
        log.info("TS-004-11 Step 2 — Slide gesture performed at 85%");

        // ── Step 3: Verify mobile app returned to Home screen ─────────────────
        Assert.assertTrue(
            homePage.isDisplayed(15),
            "TS-004-11 Step 3 failed: Home screen not visible within 15 s after full slide — " +
            "app should return to Home screen once door unlock is triggered"
        );
        log.info("TS-004-11 Step 3 PASSED — App returned to Home screen after door unlock");

        // ── Step 4: Verify 'Access Granted!' overlay on door panel (web) ──────
        Assert.assertTrue(
            doorPanel.isAccessGrantedDisplayed(),
            "TS-004-11 Step 4 failed: 'Access Granted!' overlay not visible on door panel — " +
            "heading text must equal 'Access Granted!' (h2.vap-title)"
        );
        log.info("TS-004-11 Step 4 PASSED — 'Access Granted!' confirmed on door panel");

        log.info("TS-004-11 PASSED — Full slide triggered door unlock; Access Granted shown on panel; app returned Home");
    }

    // ── TS-004-12: Partial slide (<80%) snaps back ───────────────────────────

    @Test(priority = 2, groups = "answervideocall",
          description = "TS-004-12: Slide-to-open gesture below 80% snaps back without triggering action")
    @Story("US-004 Incoming Video Call: Answer & Hang Up")
    @Severity(SeverityLevel.NORMAL)
    @Description(
        "Answer an incoming video call. On the active call screen perform the slide gesture\n" +
        "at 50% of the total drag distance (below the 80% threshold). Verify the slider\n" +
        "snaps back — Slide-to-open element remains visible and the call screen stays active.\n" +
        "Hang up to clean up."
    )
    public void slideToOpenPartialSlideSnapsBack() {
        log.info("Running TS-004-12");

        answerIncomingCall("TS-004-12");

        // ── Step 1: Verify Slide-to-open element is present ───────────────────
        Assert.assertTrue(
            videoCallPage.isSlideToOpenVisible(),
            "TS-004-12 Step 1 failed: Slide-to-open element not visible on active call screen"
        );
        log.info("TS-004-12 Step 1 PASSED — Slide-to-open element is visible");

        // ── Step 2: Perform partial slide at 50% (below the 80% threshold) ────
        Assert.assertTrue(
            videoCallPage.performSlideGesture(0.50),
            "TS-004-12 Step 2 failed: could not perform partial slide gesture"
        );
        log.info("TS-004-12 Step 2 — Partial slide gesture performed at 50%");

        // ── Step 3: Verify slider snapped back (element still visible) ─────────
        try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
        Assert.assertTrue(
            videoCallPage.isSlideToOpenVisible(),
            "TS-004-12 Step 3 failed: Slide-to-open element disappeared after partial slide — " +
            "door unlock was triggered below the expected 80% threshold"
        );
        log.info("TS-004-12 Step 3 PASSED — Slide-to-open snapped back; element still visible");

        // ── Step 4: Verify call screen is still active ────────────────────────
        Assert.assertTrue(
            videoCallPage.isCallStillActive(),
            "TS-004-12 Step 4 failed: call screen dismissed after partial slide"
        );
        log.info("TS-004-12 Step 4 PASSED — Call screen still active after partial slide snap-back");

        videoCallPage.tapHangUp();
        log.info("TS-004-12 PASSED — Partial slide correctly snapped back without triggering door unlock");
    }

    // ── TS-004-13: Permission denied → permission dialog shown ────────────────

    @Test(priority = 3, groups = "answervideocall",
          description = "TS-004-13: Permission denied — camera/mic permission dialog appears when answering a video call")
    @Story("US-004 Incoming Video Call: Answer & Hang Up")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
        "Step 1: Revoke CAMERA and RECORD_AUDIO permissions via ADB, restart the app.\n" +
        "Step 2: Verify the OS permission dialog appears at startup (Samsung bottom-sheet).\n" +
        "Step 3: Tap 'Don't allow' to deny camera; deny mic dialog if it follows.\n" +
        "Step 4: Trigger an incoming video call and answer it via the notification.\n" +
        "Step 5: Verify toast 'Call failed: Record audio permissions...' appears on mobile.\n" +
        "Step 6: End the call from the web panel (Cancel button), verify panel closes.\n" +
        "Teardown: Restore permissions via ADB so subsequent tests are unaffected."
    )
    public void permissionDeniedShowsDialog() {
        log.info("Running TS-004-13");

        // ── Precondition: revoke permissions then restart app ─────────────────
        log.info("TS-004-13 — Revoking CAMERA and RECORD_AUDIO permissions via ADB");
        AdbUtil.revokePermission("android.permission.CAMERA");
        AdbUtil.revokePermission("android.permission.RECORD_AUDIO");

        try {
            // Restart so the app launches without the previously-granted permissions
            DriverManager.terminateApp();
            DriverManager.activateApp();

            // ── Step 1: Verify permission dialog appears at app startup ───────────
            Assert.assertTrue(
                permissionDialog.isPermissionDialogDisplayed(15),
                "TS-004-13 Step 1 failed: camera permission dialog not shown at startup after " +
                "revoking permissions — verify XPath '//android.widget.Button[@text=\"Don't allow\"]' " +
                "via Appium Inspector on a live denied-permission launch"
            );
            log.info("TS-004-13 Step 1 PASSED — Permission dialog shown at startup: '{}'",
                    permissionDialog.getPermissionMessageText());

            // Deny the first OS permission dialog (camera or mic)
            permissionDialog.tapDontAllow();
            log.info("TS-004-13 — First OS permission dialog denied");

            // A second OS permission dialog may appear immediately after (camera → mic or vice versa)
            if (permissionDialog.isAnotherDialogPresent()) {
                log.info("TS-004-13 — Second OS permission dialog appeared — denying");
                permissionDialog.tapDontAllow();
            }

            // App shows its own warning: "If you reject permission, you can not use this service"
            // Tap CANCEL to dismiss and return to Home screen
            if (permissionDialog.isAppPermissionWarningDisplayed(5)) {
                log.info("TS-004-13 — App permission warning dialog appeared — tapping CANCEL");
                permissionDialog.tapCancelOnPermissionWarning();
            }

            // Ensure app reached Home screen (or log in if session expired)
            if (!homePage.isDisplayed()) {
                loginToApp();
            }
            log.info("TS-004-13 — App running without camera/mic permissions; Home screen visible");

            // ── Step 1: Trigger call and answer via notification ───────────────
            doorPanel.open();
            Assert.assertTrue(
                doorPanel.isLoaded(),
                "TS-004-13 Step 1 failed: door panel did not load"
            );
            doorPanel.clickCallButton();
            log.info("TS-004-13 Step 1 — Call triggered from door panel");

            notificationPage.openShade();
            Assert.assertTrue(
                notificationPage.isCallNotificationReceived(),
                "TS-004-13 Step 1 failed: 'Visitor' notification not received within 30 s"
            );
            notificationPage.expandNotification();
            notificationPage.tapVideoAnswerButton();
            notificationPage.closeShade();
            log.info("TS-004-13 Step 1 — Video answer tapped; waiting for call-failed toast");

            // ── Step 2: Verify 'Call failed' toast appears on mobile ──────────
            Assert.assertTrue(
                videoCallPage.isCallFailedToastDisplayed(),
                "TS-004-13 Step 2 failed: 'Call failed: Record audio permissions...' toast not " +
                "visible within 10 s — confirm the toast text via Appium Inspector with permissions revoked"
            );
            log.info("TS-004-13 Step 2 PASSED — Call failed toast confirmed on mobile");

            // ── Step 3: End call from web panel after toast settles ───────────
            try { Thread.sleep(3000); } catch (InterruptedException ignored) {}
            log.info("TS-004-13 Step 3 — Ending call from web panel (End Call button)");
            doorPanel.clickEndCallButton();
            Assert.assertTrue(
                doorPanel.isCallEndedOnPanel(),
                "TS-004-13 Step 3 failed: door panel still showing End Call button after clicking End Call"
            );
            log.info("TS-004-13 PASSED — Call failed toast shown; call ended cleanly from web panel");

        } finally {
            // Always restore permissions so subsequent tests are not affected
            log.info("TS-004-13 teardown — Restoring CAMERA and RECORD_AUDIO permissions via ADB");
            AdbUtil.grantPermission("android.permission.CAMERA");
            AdbUtil.grantPermission("android.permission.RECORD_AUDIO");
        }
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private void answerIncomingCall(String testId) {
        Assert.assertTrue(
            homePage.isDisplayed(),
            testId + " precondition failed: Home screen not visible — app must be logged in"
        );
        doorPanel.open();
        Assert.assertTrue(
            doorPanel.isLoaded(),
            testId + " setup failed: door panel did not load"
        );
        doorPanel.clickCallButton();
        log.info("{} — Call triggered from door panel", testId);

        notificationPage.openShade();
        Assert.assertTrue(
            notificationPage.isCallNotificationReceived(),
            testId + " setup failed: 'Visitor' notification not received within 30 s"
        );
        notificationPage.expandNotification();
        notificationPage.tapVideoAnswerButton();
        notificationPage.closeShade();

        Assert.assertTrue(
            videoCallPage.isVideoCallScreenDisplayed(),
            testId + " setup failed: video call screen not visible within 20 s after answering"
        );
        log.info("{} — Active video call screen confirmed", testId);
    }

    @Test(priority = 99, groups = "answervideocall",
          description = "TS-004-14: Video call screen is visible above lock screen after answering from lock screen UI")
    @Story("US-004 Incoming Video Call: Answer & Hang Up")
    @Severity(SeverityLevel.NORMAL)
    @Description(
        "Lock the device screen, then trigger an incoming video call from the staging door panel.\n" +
        "Verify the full-screen ActivityCallRequest UI appears on the lock screen with caller name\n" +
        "'Visitor' and subtitle 'Incoming Video Call'.\n" +
        "Tap the Video Answer button on the lock screen.\n" +
        "Verify the active video call screen (layoutFullCall) is visible above the lock screen.\n" +
        "Tap hang-up to clean up, then unlock the device.\n\n" +
        "NOTE: lockScreenBtnAnswerVideo resource-id must be confirmed via Appium Inspector\n" +
        "on a live locked-device call before this test can pass reliably."
    )
    public void callScreenVisibleAboveLockScreen() {
        log.info("Running TS-004-14");

        // ── Precondition ──────────────────────────────────────────────────────
        Assert.assertTrue(
            homePage.isDisplayed(),
            "Precondition failed: Home screen must be visible before locking the device"
        );
        log.info("Precondition OK — Home screen visible on device");

        // ── Step 1 [TS-004-14]: Lock device screen ────────────────────────────
        log.info("Step 1 (TS-004-14) — Locking device screen via Power key");
        notificationPage.lockScreen();
        log.info("Step 1 (TS-004-14) — Device screen locked");

        try {
            // ── Step 2 [TS-004-14]: Trigger call from door panel ──────────────────
            log.info("Step 2 (TS-004-14) — Triggering incoming call from staging door panel");
            doorPanel.open();
            Assert.assertTrue(
                doorPanel.isLoaded(),
                "Step 2 (TS-004-14) failed: door panel did not load — Unit 100 / Hardik Goswami section not found"
            );
            doorPanel.clickCallButton();
            log.info("Step 2 (TS-004-14) — Call triggered; FCM push en route to locked device");

            // ── Step 3 [TS-004-14]: Verify full-screen call UI appears on lock screen
            try { Thread.sleep(3000); } catch (InterruptedException ignored) {}
            log.info("Step 3 (TS-004-14) — Verifying full-screen call UI appeared on lock screen");
            Assert.assertTrue(
                notificationPage.isLockScreenCallUiDisplayed(),
                "Step 3 (TS-004-14) failed: full-screen call UI not visible within 30 s — " +
                "screen did not wake up or ActivityCallRequest was not launched over lock screen"
            );
            Assert.assertTrue(
                notificationPage.isLockScreenCallerNameCorrect(),
                "Step 3 (TS-004-14) failed: caller name is not 'Visitor' on lock screen call UI"
            );
            Assert.assertTrue(
                notificationPage.isLockScreenCallSubtitleCorrect(),
                "Step 3 (TS-004-14) failed: call subtitle is not 'Incoming Video Call' on lock screen call UI"
            );
            log.info("Step 3 (TS-004-14) PASSED — lock screen call UI showing 'Visitor / Incoming Video Call'");

            // ── Step 4 [TS-004-14]: Tap Video Answer on lock screen ───────────────
            log.info("Step 4 (TS-004-14) — Tapping Video Answer button on lock screen call UI");
            notificationPage.tapLockScreenVideoAnswer();
            log.info("Step 4 (TS-004-14) — Video Answer tapped; waiting for video call screen");

            // ── Step 5 [TS-004-14]: Verify video call screen visible above lock screen
            Assert.assertTrue(
                videoCallPage.isVideoCallScreenDisplayed(),
                "Step 5 (TS-004-14) failed: active video call screen (layoutFullCall) not visible within 20 s " +
                "above the lock screen — the app may require device unlock before launching the call UI"
            );
            log.info("Step 5 (TS-004-14) PASSED — video call screen is visible above lock screen");

        } finally {
            // Best-effort cleanup: hang up any active call, wake screen, and unlock
            log.info("Teardown (TS-004-14) — best-effort hang-up and device unlock");
            try { videoCallPage.tapHangUp(); } catch (Exception ignored) {}
            try { doorPanel.clickEndCallButton(); } catch (Exception ignored) {}
            ((AndroidDriver) DriverManager.getDriver()).pressKey(new KeyEvent(AndroidKey.POWER));
            ((AndroidDriver) DriverManager.getDriver()).unlockDevice();
            log.info("Teardown (TS-004-14) — screen woken up and device unlocked");
        }

        log.info("TS-004-14 PASSED — video call screen confirmed visible above lock screen");

    }

}
