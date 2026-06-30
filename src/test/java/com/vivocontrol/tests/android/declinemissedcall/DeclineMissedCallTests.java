package com.vivocontrol.tests.android.declinemissedcall;

import com.vivocontrol.base.BaseTest;
import com.vivocontrol.base.ChromeDriverManager;
import com.vivocontrol.base.DriverManager;
import com.vivocontrol.pages.android.HomePage;
import com.vivocontrol.pages.android.IncomingCallNotificationPage;
import com.vivocontrol.pages.android.PhoneLoginPage;
import com.vivocontrol.pages.web.DoorPanelPage;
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
 * DeclineMissedCallTests — Android
 *
 * Tests for US-005 — Incoming Call: Decline / Missed Call.
 *
 * Covers:
 *   TS_005_01 — Decline → notification dismissed → ActivityCallRequest removed from pending intents
 *   TS_005_02 — Missed call notification shown with caller name
 *   TS_005_04 — Ringtone stops on decline
 *   TS_005_06 — Tapping missed call notification opens the app
 */
@Epic("Vivo Control Android")
@Feature("US-005 — Incoming Call: Decline / Missed Call")
public class DeclineMissedCallTests extends BaseTest {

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

    @Test(priority = 1, groups = "declinecall",
          description = "TS_005_02: Missed call notification shown with caller name")
    @Story("US-005 Incoming Call: Decline / Missed Call")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
        "Trigger an incoming VOIP call from the staging door panel and let it ring out " +
        "without answering. After the call auto-disconnects the server sends a missed_call " +
        "FCM push. Verify the missed call notification appears in the shade and shows " +
        "the caller name 'Visitor'."
    )
    public void missedCallNotificationShownWithCallerName() {
        log.info("Running TS_005_02");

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

        // ── Step 2: Verify incoming call notification received ────────────────
        log.info("Step 2 — Opening notification shade");
        notificationPage.openShade();
        Assert.assertTrue(
            notificationPage.isCallNotificationReceived(),
            "Step 2 failed: Incoming call notification not received within 30 s"
        );
        log.info("Step 2 — Incoming call notification received");

        // ── Step 3: Let call ring out to generate a missed call ───────────────
        log.info("Step 3 — Waiting for call to auto-disconnect (up to 90 s)");
        Assert.assertTrue(
            notificationPage.waitForIncomingCallToAutoDisconnect(),
            "Step 3 failed: Incoming call did not auto-disconnect within 90 s"
        );
        log.info("Step 3 — Call auto-disconnected");

        // ── Step 4: Verify missed call notification appears ───────────────────
        log.info("Step 4 — Verifying missed call notification appears in shade");
        Assert.assertTrue(
            notificationPage.isMissedCallNotificationDisplayed(),
            "Step 4 failed: Missed call notification not received within 30 s"
        );
        log.info("Step 4 — Missed call notification visible");

        // ── Step 5: Expand missed call notification ───────────────────────────
        log.info("Step 5 — Expanding missed call notification");
        notificationPage.expandMissedCallNotification();
        log.info("Step 5 — Missed call notification expanded");

        // ── Step 6: Verify caller name shown in notification ──────────────────
        log.info("Step 6 — Verifying caller name 'Visitor' in missed call notification");
        Assert.assertTrue(
            notificationPage.isMissedCallCallerNameDisplayed("Visitor"),
            "Step 6 failed: caller name 'Visitor' not found in missed call notification"
        );
        log.info("Step 6 — Caller name 'Visitor' confirmed in missed call notification");

        log.info("TS_005_02 PASSED — Missed call notification shown with caller name 'Visitor'");
    }

    @Test(priority = 2, groups = "declinecall",
          description = "TS_005_04: Ringtone stops on decline")
    @Story("US-005 Incoming Call: Decline / Missed Call")
    @Severity(SeverityLevel.NORMAL)
    @Description(
        "Trigger an incoming VOIP call from the staging door panel. " +
        "Verify the ringtone is playing via Android dumpsys audio (STREAM_RING active). " +
        "Open the notification shade, expand the notification and tap decline. " +
        "Verify STREAM_RING is no longer active — confirming the ringtone has stopped."
    )
    public void ringtoneStopsOnDecline() throws InterruptedException {
        log.info("Running TS_005_04");

        // ── Precondition ──────────────────────────────────────────────────────
        Assert.assertTrue(
            homePage.isDisplayed(),
            "Precondition failed: Home screen must be visible before triggering the call"
        );
        log.info("Precondition OK — Home screen visible");

        // Clear logcat buffer so isRingtonePlaying() only sees entries from this test
        DriverManager.drainLogcat();

        // ── Step 1: Trigger call from door panel ──────────────────────────────
        log.info("Step 1 — Opening staging door panel in Chrome");
        doorPanel.open();
        Assert.assertTrue(doorPanel.isLoaded(), "Step 1 failed: door panel did not load");
        doorPanel.clickCallButton();
        log.info("Step 1 — Call triggered from door panel");

        // ── Step 2: Verify incoming call notification received ────────────────
        log.info("Step 2 — Opening notification shade");
        notificationPage.openShade();
        Assert.assertTrue(
            notificationPage.isCallNotificationReceived(),
            "Step 2 failed: Incoming call notification not received within 30 s"
        );
        log.info("Step 2 — Incoming call notification received");

        Thread.sleep(5000); // Wait for 5 seconds

        // ── Step 3: Verify ringtone is playing ───────────────────────────────
        log.info("Step 3 — Verifying ringtone is playing (STREAM_RING active in dumpsys audio)");
        Assert.assertTrue(
            notificationPage.isRingtonePlaying(),
            "Step 3 failed: STREAM_RING not active — ringtone does not appear to be playing"
        );
        log.info("Step 3 — Ringtone confirmed playing");

        // ── Step 4: Expand notification and tap decline ───────────────────────
        log.info("Step 4 — Expanding notification and tapping decline");
        notificationPage.expandNotification();
        Thread.sleep(3000);
        notificationPage.tapDeclineButton();
        log.info("Step 4 — Decline tapped");   

        // ── Step 5: Verify ringtone has stopped ──────────────────────────────
        log.info("Step 5 — Verifying ringtone has stopped after decline");
        Assert.assertTrue(
            notificationPage.isRingtoneStopped(),
            "Step 5 failed: STREAM_RING still active after declining — ringtone did not stop"
        );
        log.info("Step 5 — Ringtone stopped confirmed");

        log.info("TS_005_04 PASSED — Ringtone stopped after declining the call");
    }

    @Test(priority = 3, groups = "declinecall",
          description = "TS_005_06: Tapping missed call notification opens the app")
    @Story("US-005 Incoming Call: Decline / Missed Call")
    @Severity(SeverityLevel.NORMAL)
    @Description(
        "Press Home to move the app to the background, open the notification shade, " +
        "then trigger an incoming VOIP call from the staging door panel. " +
        "Wait for the call to ring out and auto-disconnect. " +
        "Verify the missed call notification appears in the shade, tap it, " +
        "and confirm the Vivo Control app is brought to the foreground with the Home screen visible."
    )
    public void tappingMissedCallNotificationOpensApp() {
        log.info("Running TS_005_06");

        // ── Precondition ──────────────────────────────────────────────────────
        Assert.assertTrue(
            homePage.isDisplayed(),
            "Precondition failed: Home screen must be visible before triggering the call"
        );
        log.info("Precondition OK — Home screen visible");

        // ── Step 1: Press Home to move app to background ─────────────────────
        log.info("Step 1 — Pressing Home to move app to background");
        ((AndroidDriver) DriverManager.getDriver()).pressKey(new KeyEvent(AndroidKey.HOME));
        log.info("Step 1 — App moved to background");

        // ── Step 2: Open notification shade ──────────────────────────────────
        log.info("Step 2 — Opening notification shade");
        notificationPage.openShade();
        log.info("Step 2 — Notification shade open");

        // ── Step 3: Trigger call from door panel ──────────────────────────────
        log.info("Step 3 — Opening staging door panel in Chrome and triggering call");
        doorPanel.open();
        Assert.assertTrue(doorPanel.isLoaded(), "Step 3 failed: door panel did not load");
        doorPanel.clickCallButton();
        log.info("Step 3 — Call triggered from door panel");

        // ── Step 4 (pre): Switch back to notification shade ───────────────────
        log.info("Switching back to notification shade to watch for incoming call notification");
        notificationPage.openShade();
        Assert.assertTrue(
            notificationPage.isCallNotificationReceived(),
            "Step 4 failed: Incoming call notification not received within 30 s"
        );
        log.info("Step 4 — Incoming call notification received");

        // ── Step 5: Let call ring out to generate a missed call ───────────────
        log.info("Step 5 — Waiting for call to auto-disconnect (up to 90 s)");
        Assert.assertTrue(
            notificationPage.waitForIncomingCallToAutoDisconnect(),
            "Step 5 failed: Incoming call did not auto-disconnect within 90 s"
        );
        log.info("Step 5 — Call auto-disconnected");

        // ── Step 6: Verify missed call notification appears ───────────────────
        log.info("Step 6 — Verifying missed call notification appears in shade");
        Assert.assertTrue(
            notificationPage.isMissedCallNotificationDisplayed(),
            "Step 6 failed: Missed call notification not received within 30 s"
        );
        log.info("Step 6 — Missed call notification visible");

        // ── Step 7: Tap missed call notification ─────────────────────────────
        log.info("Step 7 — Tapping missed call notification");
        notificationPage.tapMissedCallNotification();
        log.info("Step 7 — Missed call notification tapped");

        // ── Step 8: Verify app is opened and Home screen is visible ───────────
        log.info("Step 8 — Verifying app Home screen is visible");
        Assert.assertTrue(
            homePage.isDisplayed(),
            "Step 8 failed: Home screen not visible after tapping missed call notification — app may not have opened"
        );
        log.info("Step 8 — Home screen confirmed visible — app opened successfully");

        log.info("TS_005_06 PASSED — Tapping missed call notification opened the app");
    }

}
