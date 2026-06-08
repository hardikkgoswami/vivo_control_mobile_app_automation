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
 * Covers:
 *   TS-004-01 — Answer call → answerEvent API called → Twilio room joined
 *   TS-004-02 — Remote video track displayed after room connection (combined with TS-004-01)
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
          description = "TS-004-01 + TS-004-02: Answer call → Twilio room joined → remote video track displayed → hang up")
    @Story("US-004 Incoming Video Call: Answer & Hang Up")
    @Severity(SeverityLevel.BLOCKER)
    @Description(
        "Covers TS-004-01 (Answer call → answerEvent API called → Twilio room joined) and " +
        "TS-004-02 (Remote video track displayed after room connection) in a single flow — " +
        "both test cases share the same setup and teardown so they are intentionally combined.\n\n" +
        "TS-004-01: Trigger an incoming VOIP call from the staging door panel web UI in Chrome. " +
        "Open the Android notification shade, verify the call notification is received, " +
        "expand the notification, tap the video answer button, and close the shade. " +
        "Verify the active video call screen appears.\n\n" +
        "TS-004-02: After the Twilio room is joined, verify the remote video track " +
        "(door camera feed — com.vivotenant:id/callerVideoView) is visible on screen. " +
        "Hang up via com.vivotenant:id/callEnd and verify the call screen is dismissed."
    )
    public void answerCallVideoConnectsAndTwilioRoomJoined() {
        log.info("Running TS-004-01 + TS-004-02");

        // ── Precondition ──────────────────────────────────────────────────────
        Assert.assertTrue(
            homePage.isDisplayed(),
            "Precondition failed: Android app must be logged in and Home screen visible " +
            "before triggering the call"
        );
        log.info("Precondition OK — user is logged in, Home screen is displayed on device");

        // ── Step 1: Trigger call from door panel ──────────────────────────────
        log.info("Step 1 — Opening staging door panel in Chrome");
        doorPanel.open();
        Assert.assertTrue(
            doorPanel.isLoaded(),
            "Step 1 failed: door panel did not load — Unit 1 / Hardik Goswami section not found"
        );
        doorPanel.clickCallButton();
        log.info("Step 1 — Call triggered from door panel; FCM push en route to device");

        // ── Step 2: Verify call notification received in notification shade ───
        log.info("Step 2 — Opening notification shade on Android device");
        notificationPage.openShade();
        Assert.assertTrue(
            notificationPage.isCallNotificationReceived(),
            "Step 2 failed: 'Visitor' notification not received within 30 s — " +
            "FCM delivery may have failed or the locator needs updating"
        );
        log.info("Step 2 — Incoming call notification received");

        // ── Step 3: Expand notification, tap video answer, close shade ──────────
        log.info("Step 3 — Expanding notification to reveal action buttons");
        notificationPage.expandNotification();
        log.info("Step 3 — Tapping video answer button");
        notificationPage.tapVideoAnswerButton();
        log.info("Step 3 — Closing notification shade so video call screen is accessible");
        notificationPage.closeShade();
        log.info("Step 3 — Video answer tapped and shade closed; waiting for call screen to launch");

        // ── Step 4: Verify active video call screen is displayed ──────────────
        log.info("Step 4 — Verifying video call screen is displayed");
        Assert.assertTrue(
            videoCallPage.isVideoCallScreenDisplayed(),
            "Step 4 failed: video call screen not visible within 20 s — " +
            "ActivityCallRequest may not have transitioned to the video call UI; " +
            "confirm resource ID 'com.vivotenant:id/layoutFullCall' via Appium Inspector"
        );
        log.info("Step 4 — Video call screen is displayed");

        // ── Step 5 [TS-004-02]: Verify remote video track (door camera) is visible after room join ──
        log.info("Step 5 (TS-004-02) — Verifying remote video track from door camera is displayed");
        Assert.assertTrue(
            videoCallPage.isRemoteVideoTrackDisplayed(),
            "Step 5 failed: remote video view not visible — " +
            "Twilio may not have connected the remote participant track yet"
        );
        log.info("Step 5 — Remote video track confirmed visible");

        // ── Step 6: Verify answerEvent API was called ─────────────────────────
        log.info("Step 6 — Verifying answerEvent API call in device logcat");
        Assert.assertTrue(
            videoCallPage.isAnswerEventApiCalled(),
            "Step 6 failed: 'answerEvent' not found in logcat — " +
            "the app may not have called the answerEvent API after the user answered"
        );
        log.info("Step 6 — answerEvent API call confirmed in logcat");

        // ── Step 7: Hang up and verify call screen is dismissed ───────────────
        log.info("Step 7 — Tapping hang-up button to end call");
        videoCallPage.tapHangUp();
        Assert.assertTrue(
            videoCallPage.isCallScreenDismissed(),
            "Step 7 failed: call screen still visible after hang-up — " +
            "confirm resource ID 'com.vivotenant:id/callEnd' via Appium Inspector"
        );
        log.info("Step 7 — Call screen dismissed after hang-up");

        log.info("TS-004-01 + TS-004-02 PASSED — Call answered, video screen displayed, remote video track visible, hung up");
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
