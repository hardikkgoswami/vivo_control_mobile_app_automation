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

    // Delegates to CallBannerUtil, which also backs the standalone call suites that
    // can't extend this base class (see CallBannerUtil's class doc) — kept as a
    // same-signature wrapper so existing callers here (triggerCallFromPanel(), plus
    // IncomingVoipCallTests' TS-009-05) don't need to change.
    protected void tapBannerUntilCallKitAppears(String testId) {
        CallBannerUtil.tapBannerUntilCallKitAppears(incomingCallPage, testId);
    }
}
