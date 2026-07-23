package com.vivocontrol.pages.ios;

import com.vivocontrol.base.DriverManager;
import com.vivocontrol.utils.WaitUtil;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.ios.IOSDriver;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.interactions.PointerInput;
import org.openqa.selenium.interactions.Sequence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;

/**
 * IncomingCallPage — iOS
 *
 * Represents the native CallKit incoming-call surface shown when a VOIP push arrives
 * — US-005. Two distinct presentations:
 *   1. Compact in-app banner (shown first, while the app is foregrounded) — NOT
 *      reachable via the accessibility tree despite repeated capture attempts (both
 *      full source dumps and Inspector's click-to-select came back empty/pointed at an
 *      unrelated element). tapBannerByCoordinates() is a coordinate-based tap as the
 *      only available workaround — originally an ESTIMATE derived from a screenshot's
 *      proportions scaled to the confirmed 414x896pt device screen, now CONFIRMED
 *      WORKING on a real run (2026-07-22): (140, 90) successfully reached the
 *      full-screen call UI end to end.
 *   2. Full-screen "Decline / Accept / Remind Me" screen (reached after tapping the
 *      banner) — its own process, bundleId com.apple.InCallService. Confirmed via live
 *      Appium Inspector XML (2026-07-20) that this one IS reachable via normal
 *      accessibility locators:
 *        XCUIElementTypeButton[@name='Decline']
 *        XCUIElementTypeButton[@name='Accept']      (label="Answer call")
 *        XCUIElementTypeButton[@name='Remind Me']
 *        XCUIElementTypeStaticText[@name='PHMarqueeView']  value="Visitor"
 */
public class IncomingCallPage {

    private static final Logger log = LoggerFactory.getLogger(IncomingCallPage.class);

    // FCM/VOIP push delivery can take a few seconds after the call is triggered —
    // same rationale as Android's NOTIFICATION_TIMEOUT_SEC. Also covers the time for
    // the compact banner to render before we blind-tap it.
    private static final int CALL_TIMEOUT_SEC = 30;

    // CONFIRMED WORKING (2026-07-22) — tap point on the compact banner's body, chosen
    // to avoid the Decline/Accept circles. Originally estimated from screenshot
    // proportions scaled to 414x896pt; a real run confirmed it successfully reaches the
    // full-screen call UI.
    private static final int BANNER_TAP_X = 140;
    private static final int BANNER_TAP_Y = 90;

    // Confirmed via live Appium Inspector XML (2026-07-20)
    private final By acceptButton   = AppiumBy.accessibilityId("Accept");
    private final By declineButton  = AppiumBy.accessibilityId("Decline");
    private final By remindMeButton = AppiumBy.accessibilityId("Remind Me");
    private final By callerLabel    = AppiumBy.accessibilityId("PHMarqueeView");

    // ── Actions ──────────────────────────────────────────────────────────────

    @Step("Tap the compact in-app banner (coordinate-based — not accessibility-reachable)")
    public void tapBannerByCoordinates() {
        log.info("Tapping incoming call banner via coordinates ({}, {})",
                BANNER_TAP_X, BANNER_TAP_Y);
        IOSDriver driver = (IOSDriver) DriverManager.getDriver();
        PointerInput finger = new PointerInput(PointerInput.Kind.TOUCH, "finger");
        Sequence tap = new Sequence(finger, 1);
        tap.addAction(finger.createPointerMove(Duration.ZERO, PointerInput.Origin.viewport(), BANNER_TAP_X, BANNER_TAP_Y));
        tap.addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()));
        tap.addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()));
        driver.perform(List.of(tap));
    }

    @Step("Wait up to 30 s for the full-screen incoming call UI to appear")
    public boolean isDisplayed() {
        try {
            WaitUtil.waitForVisible(acceptButton, CALL_TIMEOUT_SEC);
            log.info("Full-screen incoming call UI displayed");
            return true;
        } catch (Exception e) {
            log.warn("Full-screen incoming call UI not displayed within {} s", CALL_TIMEOUT_SEC);
            return false;
        }
    }

    @Step("Tap Accept on the incoming call")
    public void tapAccept() {
        log.info("Tapping Accept button on incoming call");
        WaitUtil.waitForClickable(acceptButton).click();
    }

    @Step("Tap Decline on the incoming call")
    public void tapDecline() {
        log.info("Tapping Decline button on incoming call");
        WaitUtil.waitForClickable(declineButton).click();
    }

    @Step("Tap Remind Me on the incoming call")
    public void tapRemindMe() {
        log.info("Tapping Remind Me button on incoming call");
        WaitUtil.waitForClickable(remindMeButton).click();
    }

    @Step("Get caller label text on the incoming call screen")
    public String getCallerLabelText() {
        return WaitUtil.waitForVisible(callerLabel).getText();
    }
}
