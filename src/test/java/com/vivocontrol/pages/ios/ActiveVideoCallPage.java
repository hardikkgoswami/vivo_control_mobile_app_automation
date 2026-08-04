package com.vivocontrol.pages.ios;

import com.vivocontrol.base.DriverManager;
import com.vivocontrol.utils.WaitUtil;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.ios.IOSDriver;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.PointerInput;
import org.openqa.selenium.interactions.Sequence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;

/**
 * ActiveVideoCallPage — iOS
 *
 * Represents the active in-call screen reached after accepting the CallKit call, and
 * its door-unlock slide gesture. Originally built for US-005 (mirrors Android's
 * IncomingVideoCallPage, US-006, including the W3C PointerInput slide-gesture approach
 * — Selenium-level API, works the same against IOSDriver as it does against
 * AndroidDriver) — now also used by US-009 (IncomingVoipCallTests) for the accept /
 * camera-permission / video-screen and hang-up assertions on this same screen.
 *
 * Locators confirmed via live Appium Inspector XML (2026-07-20). Two structural notes
 * vs. the Android equivalent:
 *   - The "camera permission" prompt is a CUSTOM app-rendered alert ("Turn on camera" /
 *     "Do you want to turn on your camera for this call?" / "Not now" / "Yes") shown
 *     every call — not iOS's one-time native AVFoundation permission dialog.
 *   - The slide-to-unlock control is a single "lock" button + "Slide to open" text
 *     inside one unnamed container, not two separate handle elements like Android's
 *     ivLockIcon/ivGrayLock — so performSlideGesture() computes the end point from the
 *     lock button's parent container width instead of a second track-end element.
 */
public class ActiveVideoCallPage {

    private static final Logger log = LoggerFactory.getLogger(ActiveVideoCallPage.class);

    // Camera permission alert — confirmed via live Appium Inspector XML
    private final By cameraPermissionAlert     = By.xpath("//XCUIElementTypeAlert[@name='Turn on camera']");
    private final By cameraPermissionYesButton = By.xpath(
            "//XCUIElementTypeAlert[@name='Turn on camera']//XCUIElementTypeButton[@name='Yes']");
    private final By cameraPermissionNotNowButton = By.xpath(
            "//XCUIElementTypeAlert[@name='Turn on camera']//XCUIElementTypeButton[@name='Not now']");

    // Active call screen anchor — hang-up button is unique to this screen and always
    // present during an active call
    private final By hangUpButton = AppiumBy.accessibilityId("hang up");

    // Slide-to-open unlock gesture — confirmed via live Appium Inspector XML
    private final By slideLockIcon      = AppiumBy.accessibilityId("lock");
    private final By slideToOpenText    = AppiumBy.accessibilityId("Slide to open");
    private final By slideTrackContainer = By.xpath("//XCUIElementTypeButton[@name='lock']/..");

    // Post-unlock state — confirmed via live Appium Inspector XML (2026-07-22, captured
    // incidentally in a stale-element error dump): after a successful slide, the "lock"
    // button is replaced by one named "unlock", and an "Unlocked" StaticText appears.
    // The latter doubles as the AC-005-B "already triggered" dedup indicator — once
    // shown, the slide-to-open control is gone, so further slide attempts naturally
    // have nothing to act on.
    private final By unlockedButton  = AppiumBy.accessibilityId("unlock");
    private final By alreadyTriggeredMessage = AppiumBy.accessibilityId("Unlocked");

    // "No Internet Connection" alert — confirmed via live Appium Inspector XML
    // (2026-07-23). Appears as an overlay on THIS same active-call screen when
    // returning to the app after a network request failed while offline (e.g. the
    // TS-005-06 slide attempt) — the underlying call-screen elements are still present
    // in the tree (just visible=false) behind it. Same native-alert pattern as
    // cameraPermissionAlert above, not the deep positional xpath from the raw capture —
    // matching directly on @name is far less brittle to internal layout shifts.
    private final By networkErrorAlert = By.xpath("//XCUIElementTypeAlert[@name='No Internet Connection']");
    private final By networkErrorOkayButton = By.xpath(
            "//XCUIElementTypeAlert[@name='No Internet Connection']//XCUIElementTypeButton[@name='Okay']");

    // ── Actions ──────────────────────────────────────────────────────────────

    @Step("Check if active video call screen is displayed")
    public boolean isVideoCallScreenDisplayed() {
        // Visibility-based, not just presence: the hang-up button stays in the tree
        // (visible=false) behind the "No Internet Connection" alert — see class doc —
        // so a bare isElementPresent() would report the screen as displayed even then.
        boolean displayed = WaitUtil.isElementVisible(hangUpButton);
        log.info("Active video call screen displayed: {}", displayed);
        return displayed;
    }

    @Step("Check if camera permission alert is displayed")
    public boolean isCameraPermissionAlertDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(cameraPermissionAlert);
        log.info("Camera permission alert displayed: {}", displayed);
        return displayed;
    }

    @Step("Tap Yes on camera permission alert")
    public void allowCameraPermission() {
        log.info("Tapping Yes on camera permission alert");
        WaitUtil.waitForClickable(cameraPermissionYesButton).click();
    }

    @Step("Tap Not now on camera permission alert")
    public void declineCameraPermission() {
        log.info("Tapping Not now on camera permission alert");
        WaitUtil.waitForClickable(cameraPermissionNotNowButton).click();
    }

    @Step("Check if Slide-to-open element is visible on active call screen")
    public boolean isSlideToOpenVisible() {
        boolean displayed = WaitUtil.isElementPresent(slideLockIcon) && WaitUtil.isElementPresent(slideToOpenText);
        log.info("Slide-to-open visible: {}", displayed);
        return displayed;
    }

    @Step("Check if the post-unlock 'unlock' button is displayed")
    public boolean isUnlockedButtonDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(unlockedButton);
        log.info("Post-unlock 'unlock' button displayed: {}", displayed);
        return displayed;
    }

    @Step("Perform slide gesture at {percentage}% of total distance (0.0-1.0)")
    public boolean performSlideGesture(double percentage) {
        try {
            IOSDriver driver = (IOSDriver) DriverManager.getDriver();
            WebElement lockIcon = driver.findElement(slideLockIcon);
            WebElement track    = driver.findElement(slideTrackContainer);

            int startX = lockIcon.getLocation().getX() + lockIcon.getSize().getWidth() / 2;
            int startY = lockIcon.getLocation().getY() + lockIcon.getSize().getHeight() / 2;
            int trackEndX = track.getLocation().getX() + track.getSize().getWidth() - lockIcon.getSize().getWidth() / 2;
            int endX = startX + (int) ((trackEndX - startX) * percentage);

            PointerInput finger = new PointerInput(PointerInput.Kind.TOUCH, "finger");
            Sequence swipe = new Sequence(finger, 1);
            swipe.addAction(finger.createPointerMove(Duration.ZERO, PointerInput.Origin.viewport(), startX, startY));
            swipe.addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()));
            // Slow movement (~800 ms) to simulate a deliberate human gesture
            swipe.addAction(finger.createPointerMove(Duration.ofMillis(800), PointerInput.Origin.viewport(), endX, startY));
            swipe.addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()));
            driver.perform(List.of(swipe));

            log.info("Slide gesture performed at {}% — start x={} end x={}", (int) (percentage * 100), startX, endX);
            return true;
        } catch (Exception e) {
            log.warn("Slide gesture failed: {}", e.getMessage());
            return false;
        }
    }

    @Step("Wait up to 15 s for Slide-to-open to be dismissed (action triggered by full slide)")
    public boolean isSlideActionTriggered() {
        try {
            WaitUtil.waitForInvisible(slideLockIcon);
            log.info("Slide-to-open dismissed — door unlock action triggered");
            return true;
        } catch (Exception e) {
            log.warn("Slide-to-open still visible after full slide — action may not have fired");
            return false;
        }
    }

    @Step("Check if active call screen is still displayed (call not dropped)")
    public boolean isCallStillActive() {
        return WaitUtil.isElementPresent(hangUpButton);
    }

    @Step("Check if the video call screen's lock button is displayed (app reopened to call screen)")
    public boolean isLockButtonDisplayed() {
        // Visibility-based, not just presence — same rationale as isVideoCallScreenDisplayed():
        // this is exactly the state TS-005-06 probes right after dismissing the
        // "No Internet Connection" alert, where present-but-invisible is a real possibility.
        boolean displayed = WaitUtil.isElementVisible(slideLockIcon);
        log.info("Video call screen 'lock' button displayed: {}", displayed);
        return displayed;
    }

    @Step("Check if the 'already triggered' dedup message is displayed")
    public boolean isAlreadyTriggeredMessageDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(alreadyTriggeredMessage);
        log.info("'Already triggered' dedup message displayed: {}", displayed);
        return displayed;
    }

    @Step("Tap hang-up button to end the active call")
    public void tapHangUp() {
        log.info("Tapping hang-up button");
        WaitUtil.waitForClickable(hangUpButton).click();
    }

    @Step("Check if 'No Internet Connection' alert is displayed")
    public boolean isNetworkErrorAlertDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(networkErrorAlert);
        log.info("'No Internet Connection' alert displayed: {}", displayed);
        return displayed;
    }

    @Step("Dismiss 'No Internet Connection' alert")
    public void dismissNetworkErrorAlert() {
        log.info("Tapping Okay to dismiss 'No Internet Connection' alert");
        WaitUtil.waitForClickable(networkErrorOkayButton).click();
    }
}
