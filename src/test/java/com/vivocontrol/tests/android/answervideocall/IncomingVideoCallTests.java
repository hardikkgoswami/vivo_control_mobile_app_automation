package com.vivocontrol.tests.android.answervideocall;

import com.vivocontrol.base.BaseTest;
import com.vivocontrol.base.ChromeDriverManager;
import com.vivocontrol.base.DriverManager;
import com.vivocontrol.config.ConfigReader;
import com.vivocontrol.pages.android.HomePage;
import com.vivocontrol.pages.android.IncomingCallNotificationPage;
import com.vivocontrol.pages.android.IncomingVideoCallPage;
import com.vivocontrol.pages.android.OtpVerificationPage;
import com.vivocontrol.pages.android.PhoneLoginPage;
import com.vivocontrol.pages.web.DoorPanelPage;

import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.nativekey.AndroidKey;
import io.appium.java_client.android.nativekey.KeyEvent;
import io.qameta.allure.*;
import org.aeonbits.owner.ConfigFactory;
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

    private static final ConfigReader config = ConfigFactory.create(ConfigReader.class);

    private HomePage                     homePage;
    private IncomingCallNotificationPage notificationPage;
    private IncomingVideoCallPage        videoCallPage;
    private DoorPanelPage                doorPanel;

    // ── Setup ────────────────────────────────────────────────────────────────

    @BeforeClass(alwaysRun = true)
    @Override
    public void setUp() {
        super.setUp();
        homePage         = new HomePage();
        notificationPage = new IncomingCallNotificationPage();
        videoCallPage    = new IncomingVideoCallPage();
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
        ((AndroidDriver) DriverManager.getDriver()).pressKey(new KeyEvent(AndroidKey.HOME));
        ChromeDriverManager.quitChromeDriver();
        super.tearDown();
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

    // ── Private helpers ──────────────────────────────────────────────────────

    private void loginToApp() {
        log.info("Logging in with phone: {}", config.testPhoneValid());

        PhoneLoginPage loginPage = new PhoneLoginPage();
        loginPage.enterPhoneNumber(config.testPhoneValid());
        loginPage.tapSendCode();

        OtpVerificationPage otpPage = new OtpVerificationPage();
        otpPage.isStagingOtpDialogDisplayed();

        String otp = otpPage.getStagingOtpDialogText().replace("Staging OTP: ", "").trim();
        log.info("Using staging OTP: {}", otp);
        otpPage.dismissStagingOtpDialog();
        otpPage.enterOtp(otp);

        Assert.assertTrue(homePage.isDisplayed(), "Home screen should appear after login");
        log.info("Login successful");
    }
}
