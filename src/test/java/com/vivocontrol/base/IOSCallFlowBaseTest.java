package com.vivocontrol.base;

import com.vivocontrol.pages.ios.ActiveVideoCallPage;
import com.vivocontrol.pages.ios.HomePage;
import com.vivocontrol.pages.ios.IncomingCallPage;
import com.vivocontrol.pages.ios.PhoneLoginPage;
import com.vivocontrol.pages.web.DoorPanelPage;
import org.testng.Assert;
import org.testng.ITestResult;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;

/**
 * IOSCallFlowBaseTest
 *
 * Shared setup/teardown/call-trigger for iOS test classes that place a call from the
 * web door panel and answer it on-device (DoorZoneUnlockTests — US-005,
 * IncomingVoipCallTests — US-009). Both classes drove near-identical
 * setUp/resetBeforeEachTest/tearDown/captureOnFailure and a call-trigger helper before
 * this was extracted — same pattern as the Android BaseTest refactor (commit 7b4f666).
 *
 * captureOnFailure() terminates the app and cancels any ringing call on the door panel
 * after every test (not just failures) — without it, a failure mid-call leaves an
 * active call on-device and a ringing panel that bleed into the next test.
 */
public abstract class IOSCallFlowBaseTest extends IOSBaseTest {

    protected HomePage           homePage;
    protected IncomingCallPage   incomingCallPage;
    protected ActiveVideoCallPage activeCallPage;
    protected DoorPanelPage      doorPanel;

    @BeforeClass(alwaysRun = true)
    @Override
    public void setUp() {
        super.setUp();
        homePage         = new HomePage();
        incomingCallPage = new IncomingCallPage();
        activeCallPage   = new ActiveVideoCallPage();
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

    @AfterMethod(alwaysRun = true)
    @Override
    public void captureOnFailure(ITestResult result) {
        super.captureOnFailure(result);
        DriverManager.terminateApp();
        try {
            doorPanel.open();
            // isCallRinging() is a non-waiting check — most tests end with the call
            // already answered/ended/declined normally, so this avoids clickCancelButton()
            // burning its full wait timeout (and logging a misleading warning) for the
            // common case where there's nothing to cancel.
            if (doorPanel.isLoaded() && doorPanel.isCallRinging()) {
                doorPanel.clickCancelButton();
            }
        } catch (Exception e) {
            log.warn("captureOnFailure cleanup — could not cancel on door panel: {}", e.getMessage());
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

    /**
     * Verifies Home, then triggers a call from the web door panel and taps the banner
     * until the full-screen CallKit UI actually appears (or fails the test if it never
     * does). Guarantees incomingCallPage.isDisplayed() is true by the time this returns —
     * callers don't need to re-check it.
     */
    protected void triggerCallFromPanel(String testId) {
        log.info("Verifying Home screen is displayed");
        Assert.assertTrue(homePage.isDisplayed(),
                testId + " precondition failed: Home screen not visible — app must be logged in");

        log.info("Calling from the web door panel");
        doorPanel.open();
        Assert.assertTrue(doorPanel.isLoaded(), testId + " setup failed: door panel did not load");
        doorPanel.clickCallButton();

        tapBannerUntilCallKitAppears(testId);
    }

    // The compact in-app banner isn't accessibility-reachable (see IncomingCallPage's
    // class doc), so there's no locator to wait on before tapping it — only a fixed delay
    // estimate. VOIP push delivery timing varies enough that a single fixed-delay blind
    // tap sometimes lands before the banner has actually rendered, missing it entirely
    // (observed live, 2026-08-04: 8s wait + tap, banner hadn't appeared yet, full-screen
    // UI never showed within the following 30s wait). Retrying the wait+tap+check cycle
    // absorbs that variance without paying one long fixed delay on every run regardless
    // of how quickly the push actually arrives.
    protected void tapBannerUntilCallKitAppears(String testId) {
        int maxAttempts = 3;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            int waitSeconds = attempt == 1 ? 8 : 5;
            log.info("Banner tap attempt {}/{} — waiting {}s before tapping", attempt, maxAttempts, waitSeconds);
            try {
                Thread.sleep(waitSeconds * 1000L);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            }

            incomingCallPage.tapBannerByCoordinates();

            if (incomingCallPage.isDisplayed(10)) {
                log.info("Full-screen incoming call UI displayed on attempt {}/{}", attempt, maxAttempts);
                return;
            }
            log.warn("Full-screen incoming call UI not displayed after banner-tap attempt {}/{}",
                    attempt, maxAttempts);
        }
        Assert.fail(testId + " setup failed: full-screen incoming call UI never appeared after " +
                maxAttempts + " banner-tap attempts — banner tap coordinates in IncomingCallPage may " +
                "need calibration, or the VOIP push never arrived");
    }
}
