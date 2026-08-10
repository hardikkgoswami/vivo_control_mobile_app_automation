package com.vivocontrol.pages.ios;

import com.vivocontrol.base.DriverManager;
import com.vivocontrol.utils.WaitUtil;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.ios.IOSDriver;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.interactions.PointerInput;
import org.openqa.selenium.interactions.Sequence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;

/**
 * IncomingCallPage — iOS
 *
 * Represents the native CallKit incoming-call surface shown when a VOIP push arrives.
 * Originally built for US-005 (DoorZoneUnlockTests), but this surface is US-009's
 * (IncomingVoipCallTests) primary subject — that suite tests the call-receipt surface
 * itself (this page), where US-005 just passes through it en route to the active call
 * screen. Two distinct presentations:
 *   1. Compact in-app banner (shown first, while the app is foregrounded) — NOT
 *      reachable via the accessibility tree despite repeated capture attempts (both
 *      full source dumps and Inspector's click-to-select came back empty/pointed at an
 *      unrelated element). tapBannerByCoordinates() is a coordinate-based tap as the
 *      only available workaround — originally an ESTIMATE derived from a screenshot's
 *      proportions scaled to the confirmed 414x896pt device screen, now CONFIRMED
 *      WORKING on a real run (2026-07-22): (140, 90) successfully reached the
 *      full-screen call UI end to end. This remains the suite's one known flakiness
 *      source (see class doc in DoorZoneUnlockTests/IncomingVoipCallTests). The tap
 *      point is stored as a fraction of screen width/height, derived at runtime from
 *      driver.manage().window().getSize(), rather than the hardcoded (140, 90) XR
 *      pixel pair — so it survives a device swap instead of silently mis-tapping on a
 *      different screen size.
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

    // CONFIRMED WORKING (2026-07-22) on iPhone XR (414x896pt) at the absolute point
    // (140, 90) — tap point on the compact banner's body, chosen to avoid the
    // Decline/Accept circles. Originally estimated from screenshot proportions scaled
    // to 414x896pt; a real run confirmed it successfully reaches the full-screen call
    // UI. Stored here as fractions of screen width/height (not a hardcoded pixel pair)
    // so it survives a device swap — these fractions are exactly what (140, 90) worked
    // out to on the 414x896pt XR screen, kept as the confirmed reference point.
    private static final double BANNER_TAP_X_FRACTION = 140.0 / 414.0;
    private static final double BANNER_TAP_Y_FRACTION = 90.0 / 896.0;

    // Confirmed via live Appium Inspector XML (2026-07-20)
    private final By acceptButton   = AppiumBy.accessibilityId("Accept");
    private final By declineButton  = AppiumBy.accessibilityId("Decline");
    private final By remindMeButton = AppiumBy.accessibilityId("Remind Me");
    private final By callerLabel    = AppiumBy.accessibilityId("PHMarqueeView");

    // US-011 / AC-011-D — a standard iOS alert-style banner would surface as an
    // XCUIElementTypeAlert in the tree; VoIP pushes are delivered directly to
    // PushKit and never raise one. Not yet confirmed live on this device.
    private final By systemAlert = By.xpath("//XCUIElementTypeAlert");

    // ── Actions ──────────────────────────────────────────────────────────────

    @Step("Tap the compact in-app banner (coordinate-based — not accessibility-reachable)")
    public void tapBannerByCoordinates() {
        IOSDriver driver = (IOSDriver) DriverManager.getDriver();

        // Derived from the actual device screen size rather than hardcoded XR pixels,
        // so this survives a device swap — see field doc for the confirmed reference
        // point these fractions were measured from.
        Dimension screenSize = driver.manage().window().getSize();
        int tapX = (int) Math.round(screenSize.getWidth() * BANNER_TAP_X_FRACTION);
        int tapY = (int) Math.round(screenSize.getHeight() * BANNER_TAP_Y_FRACTION);
        log.info("Tapping incoming call banner via coordinates ({}, {}) — derived from {}x{}pt screen",
                tapX, tapY, screenSize.getWidth(), screenSize.getHeight());

        PointerInput finger = new PointerInput(PointerInput.Kind.TOUCH, "finger");
        Sequence tap = new Sequence(finger, 1);
        tap.addAction(finger.createPointerMove(Duration.ZERO, PointerInput.Origin.viewport(), tapX, tapY));
        tap.addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()));
        tap.addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()));
        driver.perform(List.of(tap));
    }

    @Step("Wait up to 30 s for the full-screen incoming call UI to appear")
    public boolean isDisplayed() {
        return isDisplayed(CALL_TIMEOUT_SEC);
    }

    // Shorter-timeout variant for the banner-tap retry loop (IOSCallFlowBaseTest), which
    // needs to fail fast per attempt rather than burning the full 30s on each of several
    // retries.
    @Step("Wait up to {timeoutSeconds} s for the full-screen incoming call UI to appear")
    public boolean isDisplayed(int timeoutSeconds) {
        try {
            WaitUtil.waitForVisible(acceptButton, timeoutSeconds);
            log.info("Full-screen incoming call UI displayed");
            return true;
        } catch (Exception e) {
            log.warn("Full-screen incoming call UI not displayed within {} s", timeoutSeconds);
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

    @Step("Check whether a standard iOS alert/banner is displayed (used to confirm VoIP pushes stay silent)")
    public boolean isStandardNotificationAlertDisplayed() {
        IOSDriver driver = (IOSDriver) DriverManager.getDriver();
        boolean present = !driver.findElements(systemAlert).isEmpty();
        log.info("Standard iOS alert element present: {}", present);
        return present;
    }
}
