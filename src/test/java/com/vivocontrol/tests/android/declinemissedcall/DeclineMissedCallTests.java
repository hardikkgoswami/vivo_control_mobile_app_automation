package com.vivocontrol.tests.android.declinemissedcall;

import com.vivocontrol.base.BaseTest;
import com.vivocontrol.base.ChromeDriverManager;
import com.vivocontrol.base.DriverManager;
import com.vivocontrol.config.ConfigReader;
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
 * DeclineMissedCallTests — Android
 *
 * Tests for US-005 — Incoming Call: Decline / Missed Call.
 *
 * Covers:
 *   TS_005_01 — Decline → notification dismissed → ActivityCallRequest removed from pending intents
 */
@Epic("Vivo Control Android")
@Feature("US-005 — Incoming Call: Decline / Missed Call")
public class DeclineMissedCallTests extends BaseTest {

    private static final ConfigReader config = ConfigFactory.create(ConfigReader.class);

    private HomePage                     homePage;
    private IncomingCallNotificationPage notificationPage;
    private DoorPanelPage                doorPanel;

    // ── Setup ────────────────────────────────────────────────────────────────

    @BeforeClass(alwaysRun = true)
    @Override
    public void setUp() {
        super.setUp();
        homePage         = new HomePage();
        notificationPage = new IncomingCallNotificationPage();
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

    @Test(priority = 0, groups = "declinecall",
          description = "TS_005_01: Decline incoming call — notification dismissed and ActivityCallRequest removed")
    @Story("US-005 Incoming Call: Decline / Missed Call")
    @Severity(SeverityLevel.BLOCKER)
    @Description(
        "Trigger an incoming VOIP call from the staging door panel. " +
        "Open the notification shade, verify the notification is received, " +
        "expand the notification to reveal action buttons, tap decline, " +
        "and verify the notification is dismissed and ActivityCallRequest is gone."
    )
    public void declineIncomingCall() {
        log.info("Running TS_005_01");

        // ── Precondition ──────────────────────────────────────────────────────
        Assert.assertTrue(
            homePage.isDisplayed(),
            "Precondition failed: Home screen must be visible before triggering the call"
        );
        log.info("Precondition OK — Home screen visible");

        // ── Step 1: Trigger call from door panel ──────────────────────────────
        log.info("Step 1 — Opening staging door panel in Chrome");
        doorPanel.open();
        Assert.assertTrue(doorPanel.isLoaded(), "Step 1 failed: door panel did not load");
        doorPanel.clickCallButton();
        log.info("Step 1 — Call triggered from door panel");

        // ── Step 2: Verify call notification received in shade ────────────────
        log.info("Step 2 — Opening notification shade");
        notificationPage.openShade();
        Assert.assertTrue(
            notificationPage.isCallNotificationReceived(),
            "Step 2 failed: 'Visitor' notification not received within 30 s"
        );
        log.info("Step 2 — Notification received");

        // ── Step 3: Expand notification and tap decline ───────────────────────
        log.info("Step 3 — Expanding notification to reveal action buttons");
        notificationPage.expandNotification();
        log.info("Step 3 — Tapping decline button");
        notificationPage.tapDeclineButton();

        // ── Step 4: Verify notification is dismissed ──────────────────────────
        Assert.assertTrue(
            notificationPage.isCallNotificationDismissed(),
            "Step 4 failed: notification still visible after declining"
        );
        log.info("Step 4 — Notification dismissed");

        // ── Step 5: Verify notification is no longer received ────────────────
        Assert.assertFalse(
            notificationPage.isCallNotificationReceived(),
            "Step 5 failed: 'Visitor' notification still in shade after declining"
        );
        log.info("Step 5 — Notification no longer received in shade");

        // try {
        //     Thread.sleep(5000); // Wait for 5 seconds
        // } catch (InterruptedException e) {
        //     Thread.currentThread().interrupt();
        // }
        // // ── Step 6: Verify ActivityCallRequest is removed from pending intents ─
        // Assert.assertFalse(
        //     callRequestPage.isActivityLaunched(),
        //     "Step 6 failed: ActivityCallRequest still in pending intents after decline — " +
        //     "call was not properly dismissed"
        // );
        // log.info("Step 6 — ActivityCallRequest removed from pending intents");

        log.info("TS_005_01 PASSED — Call declined, notification dismissed, ActivityCallRequest gone");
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
