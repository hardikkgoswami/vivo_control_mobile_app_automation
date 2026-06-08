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

    @Test(priority = 2, groups = "incomingcall",
          description = "TC_003_03: Missed call notification shows in status bar when incoming call is not answered")
    @Story("US-003 FCM VOIP Incoming Call")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
        "Trigger an incoming VOIP call from the staging door panel. " +
        "Verify the incoming call notification arrives in the shade. " +
        "Leave the call unanswered and wait up to 90 s for it to auto-disconnect " +
        "(call status: ringing → missed). " +
        "Verify that the device logcat contains the FCM notificationType 'missed_call'. " +
        "Finally verify that MissedCallNotification is displayed in the Android status bar."
    )
    public void missedCallNotificationShownInStatusBar() {
        log.info("Running TC_003_03");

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

        // ── Step 2: Verify incoming call notification is ringing ──────────────
        log.info("Step 2 — Opening notification shade to confirm call is ringing on device");
        notificationPage.openShade();
        Assert.assertTrue(
            notificationPage.isCallNotificationReceived(),
            "Step 2 failed: 'Visitor' notification not received within 30 s — " +
            "call is not in ringing state, cannot proceed with missed call test"
        );
        log.info("Step 2 — Incoming call confirmed ringing on device");

        // ── Step 3: Leave call unanswered — verify call status changes ─────────
        // Shade stays open so WebDriverWait can poll the ringing notification.
        // Disappearance of the "Visitor" notification confirms the call is no
        // longer active (status: disconnected / missed) before we check for
        // the missed_call FCM notification.
        log.info("Step 3 — Leaving call unanswered; waiting up to 90 s for call to auto-disconnect");
        Assert.assertTrue(
            notificationPage.waitForIncomingCallToAutoDisconnect(),
            "Step 3 failed: incoming call notification still visible after 90 s — " +
            "call status did not change to disconnected; server ring timeout may be longer than expected"
        );
        log.info("Step 3 — Call status confirmed: no longer ringing (auto-disconnected)");

        // ── Step 4: Verify notificationType 'missed_call' received in device logs
        log.info("Step 4 — Verifying FCM notificationType 'missed_call' in device logcat");
        Assert.assertTrue(
            notificationPage.isMissedCallNotificationTypeInLogs(),
            "Step 4 failed: 'missed_call' notificationType not found in device logcat — " +
            "server may not have sent the missed_call FCM, or the app does not log the FCM type"
        );
        log.info("Step 4 — FCM notificationType 'missed_call' confirmed in device logs");

        // ── Step 5: Verify MissedCallNotification in status bar ───────────────
        log.info("Step 5 — Verifying MissedCallNotification is displayed in status bar");
        Assert.assertTrue(
            notificationPage.isMissedCallNotificationDisplayed(),
            "Step 5 failed: 'Missed Call' notification not found in status bar within 30 s — " +
            "notification text locator may need updating via Appium Inspector"
        );
        log.info("Step 5 — MissedCallNotification confirmed in status bar");
        notificationPage.closeShade();

        log.info("TC_003_03 PASSED — Missed call notification displayed after call auto-disconnected unanswered");
    }

    @Test(priority = 99, groups = "incomingcall",
          description = "TC_003_08: VOIP notification wakes screen when device is locked")
    @Story("US-003 FCM VOIP Incoming Call")
    @Severity(SeverityLevel.NORMAL)
    @Description(
        "Lock the device screen, then trigger an incoming VOIP call from the staging door panel. " +
        "Verify that the VOIP notification wakes the screen and launches the full-screen " +
        "ActivityCallRequest UI showing caller name 'Visitor' and subtitle 'Incoming Video Call'. " +
        "Tap Decline to clean up after verification."
    )
    public void voipNotificationWakesLockedScreen() {
        log.info("Running TC_003_08");

        // ── Precondition ──────────────────────────────────────────────────────
        Assert.assertTrue(
            homePage.isDisplayed(),
            "Precondition failed: Home screen must be visible before locking the device"
        );
        log.info("Precondition OK — Home screen visible");

        // ── Step 1: Lock the device screen ────────────────────────────────────
        log.info("Step 1 — Locking device screen via Power key");
        notificationPage.lockScreen();
        log.info("Step 1 — Device screen locked");

        // ── Step 2: Trigger incoming VOIP call from door panel ────────────────
        log.info("Step 2 — Triggering VOIP call from staging door panel");
        doorPanel.open();
        Assert.assertTrue(
            doorPanel.isLoaded(),
            "Step 2 failed: door panel did not load — Unit 1 / Hardik Goswami section not found"
        );
        doorPanel.clickCallButton();
        log.info("Step 2 — Call triggered; FCM push en route to locked device");

        // ── Step 3: Verify screen woke up with full-screen call UI ────────────
        try { Thread.sleep(3000); } catch (InterruptedException ignored) {}
        log.info("Step 3 — Verifying screen woke up and full-screen call UI is displayed");
        Assert.assertTrue(
            notificationPage.isLockScreenCallUiDisplayed(),
            "Step 3 failed: full-screen call UI not visible within 30 s — " +
            "screen did not wake up or ActivityCallRequest was not launched over lock screen"
        );
        log.info("Step 3 — Screen woke up, full-screen call UI is visible");

        // ── Step 4: Verify caller name and call subtitle on lock screen ───────
        try { Thread.sleep(3000); } catch (InterruptedException ignored) {}
        log.info("Step 4 — Verifying caller name and subtitle on lock screen call UI");
        Assert.assertTrue(
            notificationPage.isLockScreenCallerNameCorrect(),
            "Step 4 failed: caller name is not 'Visitor' on lock screen call UI"
        );
        Assert.assertTrue(
            notificationPage.isLockScreenCallSubtitleCorrect(),
            "Step 4 failed: call subtitle is not 'Incoming Video Call' on lock screen call UI"
        );
        log.info("Step 4 — Caller name 'Visitor' and subtitle 'Incoming Video Call' confirmed");

        // ── Step 5: Decline call and wake screen for next test ───────────────
        try { Thread.sleep(5000); } catch (InterruptedException ignored) {}
        log.info("Step 5 — Declining call to clean up");
        notificationPage.tapLockScreenDecline();
        log.info("Step 5 — Call declined");

        // Wake and unlock the device so the next test's @BeforeMethod
        // can activate the app without hitting the lock screen.
        ((AndroidDriver) DriverManager.getDriver()).pressKey(new KeyEvent(AndroidKey.POWER));
        ((AndroidDriver) DriverManager.getDriver()).unlockDevice();
        log.info("Step 5 — Screen woken up and device unlocked, ready for next test");

        log.info("TC_003_08 PASSED — VOIP notification woke locked screen and displayed full-screen call UI");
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
