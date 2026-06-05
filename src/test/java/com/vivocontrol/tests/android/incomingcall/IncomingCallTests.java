package com.vivocontrol.tests.android.incomingcall;

import com.vivocontrol.base.BaseTest;
import com.vivocontrol.base.ChromeDriverManager;
import com.vivocontrol.base.DriverManager;
import com.vivocontrol.config.ConfigReader;
import com.vivocontrol.pages.android.ActivityCallRequestPage;
import com.vivocontrol.pages.android.HomePage;
import com.vivocontrol.pages.android.IncomingCallNotificationPage;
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
 * IncomingCallTests — Android
 *
 * Tests for US-003 — FCM VOIP Incoming Call.
 *
 * Call is triggered from the staging door panel web UI (Chrome on desktop).
 * The mobile app receives it as a push notification on the Android device.
 *
 * Two drivers run simultaneously:
 *   - ChromeDriverManager → desktop Chrome (triggers the call)
 *   - DriverManager (Appium) → Android device (receives and verifies)
 *
 * Covers (incrementally — expand after notification locators are confirmed):
 *   TC_003_01 — Call notification received in notification shade
 */
@Epic("Vivo Control Android")
@Feature("US-003 — FCM VOIP Incoming Call")
public class IncomingCallTests extends BaseTest {

    private static final ConfigReader config = ConfigFactory.create(ConfigReader.class);

    private HomePage                   homePage;
    private IncomingCallNotificationPage notificationPage;
    private ActivityCallRequestPage    callRequestPage;
    private DoorPanelPage              doorPanel;

    // ── Setup ────────────────────────────────────────────────────────────────

    @BeforeClass(alwaysRun = true)
    @Override
    public void setUp() {
        super.setUp();
        homePage         = new HomePage();
        notificationPage = new IncomingCallNotificationPage();
        callRequestPage  = new ActivityCallRequestPage();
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

    @Test(priority = 0, groups = "incomingcall",
          description = "TC_003_01: Incoming call notification received when visitor triggers call from door panel")
    @Story("US-003 FCM VOIP Incoming Call")
    @Severity(SeverityLevel.BLOCKER)
    @Description(
        "Open the staging door panel web UI in Chrome. " +
        "Locate Unit 1 — Hardik Goswami and click the Call button. " +
        "Pull down the Android notification shade and verify that a " +
        "'Visitor / Incoming Video Call' notification has been delivered."
    )
    public void incomingCallNotificationReceived() {
        log.info("Running TC_003_01");

        // ── Precondition: confirm app is logged in and on Home screen ─────────
        // @BeforeMethod already guarantees this; this assert makes it explicit
        // in the Allure report so any failure here is clearly a setup issue.
        Assert.assertTrue(
            homePage.isDisplayed(),
            "Precondition failed: Android app must be logged in and Home screen visible " +
            "before triggering the call"
        );
        log.info("Precondition OK — user is logged in, Home screen is displayed on device");

        // ── Step 1: Trigger call from door panel (Chrome on desktop Mac) ──────
        log.info("Step 1 — Opening staging door panel in Chrome");
        doorPanel.open();
        Assert.assertTrue(
            doorPanel.isLoaded(),
            "Step 1 failed: door panel page did not load — " +
            "'Hardik Goswami / Unit 1' section not found"
        );
        log.info("Step 1 — Door panel loaded. Clicking Call button for Unit 1");
        doorPanel.clickCallButton();
        log.info("Step 1 — Call button clicked. FCM push is on its way to the device");

        // ── Step 2: Verify call notification on Android device (Appium) ───────
        log.info("Step 2 — Pulling down notification shade on Android device");
        notificationPage.openShade();

        // Waits up to 30 s for FCM delivery before failing
        Assert.assertTrue(
            notificationPage.isCallNotificationReceived(),
            "Step 2 failed: 'Visitor' notification not received within 30 s — " +
            "FCM delivery may have failed or the locator needs updating"
        );
        log.info("Step 2 — Notification title 'Visitor' confirmed");

        Assert.assertTrue(
            notificationPage.isIncomingVideoCallSubtextDisplayed(),
            "Step 2 failed: notification subtext should read 'Incoming Video Call'"
        );
        log.info("Step 2 — Notification subtext 'Incoming Video Call' confirmed");

        // ── Step 3: Verify ActivityCallRequest is registered in pending intents ─
        log.info("Step 3 — Verifying ActivityCallRequest is registered for incoming call");
        Assert.assertTrue(
            callRequestPage.isActivityLaunched(),
            "Step 3 failed: ActivityCallRequest not found in pending intents — " +
            "FCM notification may not have set up the call intent correctly"
        );
        log.info("Step 3 — ActivityCallRequest confirmed in pending intents");

        // Allow the browser call to stay active briefly before teardown closes Chrome
        try { Thread.sleep(5000); } catch (InterruptedException ignored) {}

        log.info("TC_003_01 PASSED — VOIP notification received and ActivityCallRequest launched");
    }

    @Test(priority = 1, groups = "incomingcall",
          description = "TC_003_02: cancel_call / hangup notification dismisses incoming call UI")
    @Story("US-003 FCM VOIP Incoming Call")
    @Severity(SeverityLevel.BLOCKER)
    @Description(
        "Trigger an incoming VOIP call from the staging door panel to put the device into ringing state. " +
        "Then click Cancel on the door panel, which sends an FCM message with " +
        "notificationType 'cancel_call' or 'hangup' to the device. " +
        "Verify that VoipCallHelper.hangupCall() is invoked and the incoming call " +
        "notification is no longer present in the Android notification shade."
    )
    public void cancelOrHangupDismissesCallUi() {
        log.info("Running TC_003_02");

        // ── Precondition ──────────────────────────────────────────────────────
        Assert.assertTrue(
            homePage.isDisplayed(),
            "Precondition failed: Android app must be logged in and Home screen visible " +
            "before triggering the call"
        );
        log.info("Precondition OK — user is logged in, Home screen visible");

        // ── Step 1: Trigger incoming call from door panel ─────────────────────
        log.info("Step 1 — Opening staging door panel in Chrome");
        doorPanel.open();
        Assert.assertTrue(
            doorPanel.isLoaded(),
            "Step 1 failed: door panel did not load — Unit 1 / Hardik Goswami section not found"
        );
        doorPanel.clickCallButton();
        log.info("Step 1 — Call triggered from door panel; FCM push en route to device");

        // ── Step 2: Verify incoming call notification is ringing on device ────
        log.info("Step 2 — Opening notification shade to confirm call is ringing");
        notificationPage.openShade();
        Assert.assertTrue(
            notificationPage.isCallNotificationReceived(),
            "Step 2 failed: 'Visitor' notification not received within 30 s — " +
            "call is not in ringing state, cannot proceed with cancel / hangup test"
        );
        log.info("Step 2 — Incoming call confirmed ringing on device");

        // ── Step 3: Cancel call from door panel (triggers cancel_call FCM) ────
        log.info("Step 3 — Closing shade and cancelling call from door panel");
        notificationPage.closeShade();
        doorPanel.clickCancelButton();
        log.info("Step 3 — Cancel clicked; server sending cancel_call / hangup FCM to device");

        // ── Step 4: Verify incoming call notification is dismissed ────────────
        log.info("Step 4 — Re-opening notification shade to verify call UI is dismissed");
        notificationPage.openShade();
        Assert.assertTrue(
            notificationPage.isCallNotificationDismissed(),
            "Step 4 failed: incoming call notification still visible after cancel_call / hangup FCM — " +
            "VoipCallHelper.hangupCall() may not have been invoked"
        );
        log.info("Step 4 — Notification dismissed — VoipCallHelper.hangupCall() confirmed via side-effect");

        log.info("TC_003_02 PASSED — cancel_call / hangup notification dismissed the incoming call UI");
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
