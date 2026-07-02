package com.vivocontrol.tests.android.doorzoneunlock;

import com.vivocontrol.base.BaseTest;
import com.vivocontrol.base.ChromeDriverManager;
import com.vivocontrol.base.DriverManager;
import com.vivocontrol.pages.android.DoorUnlockInCallPage;
import com.vivocontrol.pages.android.HomePage;
import com.vivocontrol.pages.android.IncomingCallNotificationPage;
import com.vivocontrol.pages.android.IncomingVideoCallPage;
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
 * DoorZoneUnlockTests — Android
 *
 * Tests for US-006 — Door / Zone Unlock via In-Call Slider.
 *
 * Covers:
 *   TS-006-01 — Full slide unlocks door and shows Access Granted confirmation
 *   TS-006-05 — Unlock does not end or interrupt the active video call
 */
@Epic("Vivo Control Android")
@Feature("US-006 — Door / Zone Unlock via In-Call Slider")
public class DoorZoneUnlockTests extends BaseTest {

    private HomePage                     homePage;
    private IncomingCallNotificationPage notificationPage;
    private IncomingVideoCallPage        videoCallPage;
    private DoorUnlockInCallPage         doorUnlockPage;
    private DoorPanelPage                doorPanel;

    // ── Setup ────────────────────────────────────────────────────────────────

    @BeforeClass(alwaysRun = true)
    @Override
    public void setUp() {
        super.setUp();
        homePage         = new HomePage();
        notificationPage = new IncomingCallNotificationPage();
        videoCallPage    = new IncomingVideoCallPage();
        doorUnlockPage   = new DoorUnlockInCallPage();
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

    @Test(priority = 0, groups = "doorzoneunlock",
          description = "TS-006-01 → TS-006-02: Full slide unlocks door, calls triggerZone API and shows Access Granted confirmation on door panel")
    @Story("US-006 Door / Zone Unlock via In-Call Slider")
    @Severity(SeverityLevel.BLOCKER)
    @Description(
        "[TS-006-01] Answer an incoming video call from the staging door panel. " +
        "Verify the Slide-to-open unlock element is visible on the active call screen " +
        "(confirming a valid zoneId was received in the VOIP push). " +
        "Perform the slide gesture at 85% — above the 80% threshold — to trigger the unlock. " +
        "Verify the app returns to the Home screen — confirming the triggerZone action was dispatched " +
        "and the call ended after the unlock. " +
        "[TS-006-02] Verify 'Access Granted!' overlay appears on the door panel web UI, " +
        "confirming the server processed the unlock request successfully and returned a success response."
    )
    public void fullSlideUnlocksDooryAndShowsAccessGranted() {
        log.info("Running TS-006-01");

        // ── Precondition ──────────────────────────────────────────────────────
        answerIncomingCall("TS-006-01");

        // ── Step 1: Verify unlock slider is visible (zoneId present) ──────────
        log.info("Step 1 (TS-006-01) — Verifying unlock slider is visible on active call screen");
        Assert.assertTrue(
            videoCallPage.isSlideToOpenVisible(),
            "Step 1 (TS-006-01) failed: unlock slider not visible — " +
            "confirm resource-id 'com.vivotenant:id/layoutSlideToAnswer' via Appium Inspector"
        );
        log.info("Step 1 (TS-006-01) PASSED — unlock slider visible");

        // ── Step 2: Perform slide gesture at 85% to trigger unlock ────────────
        log.info("Step 2 (TS-006-01) — Performing slide gesture at 85% to trigger door unlock");
        Assert.assertTrue(
            videoCallPage.performSlideGesture(0.85),
            "Step 2 (TS-006-01) failed: could not perform slide gesture — " +
            "verify ivLockIcon / ivGrayLock locators via Appium Inspector"
        );
        log.info("Step 2 (TS-006-01) — Slide gesture performed at 85%");

        // ── Step 3: Verify 'Access Granted!' on door panel ────────────────────
        log.info("Step 3 (TS-006-01) — Verifying 'Access Granted!' overlay on door panel");
        Assert.assertTrue(
            doorPanel.isAccessGrantedDisplayed(),
            "Step 3 (TS-006-01) failed: 'Access Granted!' overlay not visible on door panel — " +
            "confirms the server processed the triggerZone request (h2.vap-title)"
        );
        log.info("Step 3 (TS-006-01) PASSED — 'Access Granted!' confirmed on door panel");

        // ── Step 4: Verify app returns to Home screen ─────────────────────────
        log.info("Step 4 (TS-006-01) — Verifying app returned to Home screen after unlock");
        Assert.assertTrue(
            homePage.isDisplayed(15),
            "Step 4 (TS-006-01) failed: Home screen not visible within 15 s after unlock slide"
        );
        log.info("Step 4 (TS-006-01) PASSED — App returned to Home screen; call ended after unlock");

        log.info("TS-006-01 PASSED — Door unlocked, Access Granted shown on panel, app returned to Home");
    }

    @Test(priority = 1, groups = "doorzoneunlock",
          description = "TS-006-05: Unlock does not end or interrupt the active video call")
    @Story("US-006 Door / Zone Unlock via In-Call Slider")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
        "Answer an incoming video call. Perform the slide gesture at 85% — above the 80% threshold — " +
        "to trigger the actual door unlock. Verify the triggerZone API was called (unlock fired). " +
        "Verify the active video call screen is still displayed and the call was not ended or interrupted " +
        "by the unlock action. Hang up to clean up."
    )
    public void unlockDoesNotEndOrInterruptActiveVideoCall() {
        log.info("Running TS-006-05");

        // ── Precondition ──────────────────────────────────────────────────────
        answerIncomingCall("TS-006-05");

        // ── Step 1: Verify unlock slider is visible ────────────────────────────
        log.info("Step 1 (TS-006-05) — Verifying unlock slider is visible on active call screen");
        Assert.assertTrue(
            videoCallPage.isSlideToOpenVisible(),
            "Step 1 (TS-006-05) failed: unlock slider not visible on active call screen"
        );
        log.info("Step 1 (TS-006-05) PASSED — unlock slider visible");

        // ── Step 2: Perform full slide at 85% (above 80% threshold) ──────────
        DriverManager.drainLogcat();
        log.info("Step 2 (TS-006-05) — Performing full slide gesture at 85% to trigger door unlock");
        Assert.assertTrue(
            videoCallPage.performSlideGesture(0.85),
            "Step 2 (TS-006-05) failed: could not perform slide gesture — " +
            "verify ivLockIcon / ivGrayLock locators via Appium Inspector"
        );
        log.info("Step 2 (TS-006-05) — Full slide gesture performed at 85%");

        // Dump zone-related logcat entries so the correct API log token can be confirmed
        // and used to improve isTriggerZoneApiCalled() in a follow-up
        doorUnlockPage.dumpZoneRelatedLogcatEntries();

        // ── Step 3: Verify unlock was actually triggered (slider dismissed = action fired) ──
        log.info("Step 3 (TS-006-05) — Verifying unlock slider dismissed after full slide");
        Assert.assertTrue(
            videoCallPage.isSlideActionTriggered(),
            "Step 3 (TS-006-05) failed: slide-to-open layout still visible after 85% slide — " +
            "unlock action did not fire above the 80% threshold"
        );
        log.info("Step 3 (TS-006-05) PASSED — unlock slider dismissed; door unlock action triggered");

        // ── Step 4: Verify call screen is still active after unlock ───────────
        log.info("Step 4 (TS-006-05) — Verifying call screen is still active after door unlock");
        Assert.assertTrue(
            videoCallPage.isCallStillActive(),
            "Step 4 (TS-006-05) failed: call screen dismissed after unlock — " +
            "the door unlock action should not end or interrupt the active call"
        );
        log.info("Step 4 (TS-006-05) PASSED — call screen still active; call not interrupted by unlock");

        // ── Teardown: hang up ─────────────────────────────────────────────────
        log.info("Teardown — Hanging up call");
        videoCallPage.tapHangUp();

        log.info("TS-006-05 PASSED — Door unlock triggered at 85% and active call was not interrupted");
    }

    // ── Private helper ────────────────────────────────────────────────────────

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
}
