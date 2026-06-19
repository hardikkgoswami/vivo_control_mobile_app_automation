package com.vivocontrol.pages.android;

import com.vivocontrol.base.DriverManager;
import io.appium.java_client.android.AndroidDriver;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.PointerInput;
import org.openqa.selenium.interactions.Sequence;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;

/**
 * IncomingVideoCallPage — Android
 *
 * Represents the active video call screen that appears after the user answers
 * an incoming VOIP call. The app launches a video call activity (via Twilio)
 * where the remote camera feed from the door panel is displayed.
 *
 * Resource IDs confirmed via Appium Inspector XML captured on a live call.
 */
public class IncomingVideoCallPage {

    private static final Logger log = LoggerFactory.getLogger(IncomingVideoCallPage.class);

    private static final int VIDEO_CONNECT_TIMEOUT_SEC = 20;
    private static final int HANGUP_TIMEOUT_SEC        = 20;

    // ── Active call screen locators (confirmed from Appium Inspector) ────────
    private final By fullCallLayout  = By.id("com.vivotenant:id/layoutFullCall");
    private final By remoteVideoView = By.id("com.vivotenant:id/liveKitCallerVideoView");
    private final By hangUpButton    = By.id("com.vivotenant:id/callEnd");
    private final By callerName      = By.id("com.vivotenant:id/tvCallerName");
    private final By callTimer       = By.id("com.vivotenant:id/tvCallerCallTime");

    // ── In-call control button locators (confirmed from Appium Inspector) ────
    // Note: app does not reflect enabled/disabled state via attributes — same
    // ID and attribute values are present regardless of toggle state.
    private final By cameraButton      = By.id("com.vivotenant:id/ivCameraIcon");
    private final By videoToggleButton = By.id("com.vivotenant:id/ivVideoIcon");
    private final By muteButton        = By.id("com.vivotenant:id/ivMicIcon");
    private final By speakerButton     = By.id("com.vivotenant:id/speakerIcon");
    private final By localVideoView    = By.id("com.vivotenant:id/cvLocalPreview");

    // ── Slide-to-open locators (door unlock gesture on active call screen) ───
    private final By slideToOpenLayout = By.id("com.vivotenant:id/layoutSlideToAnswer");
    private final By slideLockIcon     = By.id("com.vivotenant:id/ivLockIcon");
    private final By slideGrayLock     = By.id("com.vivotenant:id/ivGrayLock");

    // ── Actions ──────────────────────────────────────────────────────────────

    @Step("Wait up to 20 s for active video call screen to appear")
    public boolean isVideoCallScreenDisplayed() {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(VIDEO_CONNECT_TIMEOUT_SEC))
                    .until(ExpectedConditions.visibilityOfElementLocated(fullCallLayout));
            log.info("Video call screen is displayed — layoutFullCall visible");
            return true;
        } catch (Exception e) {
            log.warn("Video call screen not visible within {} s", VIDEO_CONNECT_TIMEOUT_SEC);
            return false;
        }
    }

    @Step("Get caller name shown on active call screen")
    public String getCallerName() {
        try {
            String name = DriverManager.getDriver().findElement(callerName).getText();
            log.info("Caller name on active call screen: '{}'", name);
            return name;
        } catch (Exception e) {
            log.warn("Could not read caller name: {}", e.getMessage());
            return "";
        }
    }

    @Step("Verify call timer is running (non-empty)")
    public boolean isCallTimerRunning() {
        try {
            String timer = DriverManager.getDriver().findElement(callTimer).getText();
            boolean running = timer != null && !timer.isEmpty();
            log.info("Call timer text: '{}' — running: {}", timer, running);
            return running;
        } catch (Exception e) {
            log.warn("Could not read call timer: {}", e.getMessage());
            return false;
        }
    }

    @Step("Verify remote video track (door camera feed) is visible")
    public boolean isRemoteVideoTrackDisplayed() {
        try {
            boolean displayed = DriverManager.getDriver()
                    .findElement(remoteVideoView)
                    .isDisplayed();
            log.info("Remote video track displayed: {}", displayed);
            return displayed;
        } catch (Exception e) {
            log.warn("Remote video view not found: {}", e.getMessage());
            return false;
        }
    }

    // ── TS-004-05: Mute toggle ────────────────────────────────────────────────

    @Step("TS-004-05: Tap mute button to disable local audio, then tap again to re-enable")
    public boolean tapMuteToggle() {
        try {
            WebDriverWait wait = new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(10));
            wait.until(ExpectedConditions.elementToBeClickable(muteButton)).click();
            log.info("Mute tapped — local audio track disabled");
            try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
            wait.until(ExpectedConditions.elementToBeClickable(muteButton)).click();
            log.info("Mute tapped again — local audio track re-enabled");
            return true;
        } catch (Exception e) {
            log.warn("Mute toggle failed: {}", e.getMessage());
            return false;
        }
    }

    // ── TS-004-06: Video toggle ───────────────────────────────────────────────

    @Step("TS-004-06: Tap video button to disable outgoing video, then tap again to re-enable")
    public boolean tapVideoToggle() {
        try {
            WebDriverWait wait = new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(10));
            wait.until(ExpectedConditions.elementToBeClickable(videoToggleButton)).click();
            log.info("Video tapped — outgoing video track disabled");
            try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
            wait.until(ExpectedConditions.elementToBeClickable(videoToggleButton)).click();
            log.info("Video tapped again — outgoing video track re-enabled");
            return true;
        } catch (Exception e) {
            log.warn("Video toggle failed: {}", e.getMessage());
            return false;
        }
    }

    // ── TS-004-07: Camera toggle ──────────────────────────────────────────────

    @Step("TS-004-07: Tap camera button to disable local video, then tap again to re-enable")
    public boolean tapCameraToggle() {
        try {
            WebDriverWait wait = new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(10));
            wait.until(ExpectedConditions.elementToBeClickable(cameraButton)).click();
            log.info("Camera tapped — local video track disabled");
            try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
            wait.until(ExpectedConditions.elementToBeClickable(cameraButton)).click();
            log.info("Camera tapped again — local video track re-enabled");
            return true;
        } catch (Exception e) {
            log.warn("Camera toggle failed: {}", e.getMessage());
            return false;
        }
    }

    // ── TS-004-07: Swap video views ───────────────────────────────────────────

    @Step("TS-004-07: Tap local video preview to swap video view layout")
    public boolean tapLocalPreviewToSwapViews() {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(10))
                    .until(ExpectedConditions.elementToBeClickable(localVideoView))
                    .click();
            log.info("Local preview tapped — video views swapped");
            return true;
        } catch (Exception e) {
            log.warn("Swap video views failed: {}", e.getMessage());
            return false;
        }
    }

    @Step("Verify both remote and local video views are present after swap")
    public boolean areBothVideoViewsPresent() {
        try {
            boolean remote = DriverManager.getDriver().findElement(remoteVideoView).isDisplayed();
            boolean local  = DriverManager.getDriver().findElement(localVideoView).isDisplayed();
            log.info("Remote video visible: {} — Local video visible: {}", remote, local);
            return remote && local;
        } catch (Exception e) {
            log.warn("One or both video views not found: {}", e.getMessage());
            return false;
        }
    }

    // ── TS-004-08: Speaker toggle ─────────────────────────────────────────────

    @Step("TS-004-08: Tap speaker button to change AudioManager routing, then tap again to restore")
    public boolean tapSpeakerToggle() {
        try {
            WebDriverWait wait = new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(10));
            wait.until(ExpectedConditions.elementToBeClickable(speakerButton)).click();
            log.info("Speaker tapped — AudioManager routing changed");
            try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
            wait.until(ExpectedConditions.elementToBeClickable(speakerButton)).click();
            log.info("Speaker tapped again — AudioManager routing restored");
            return true;
        } catch (Exception e) {
            log.warn("Speaker toggle failed: {}", e.getMessage());
            return false;
        }
    }

    // ── Shared helper ─────────────────────────────────────────────────────────

    @Step("Verify active call screen is still displayed (call not dropped)")
    public boolean isCallStillActive() {
        try {
            return DriverManager.getDriver().findElement(fullCallLayout).isDisplayed();
        } catch (Exception e) {
            log.warn("Call layout no longer visible: {}", e.getMessage());
            return false;
        }
    }

    // ── TS-004-11 / TS-004-12: Slide-to-open gesture ─────────────────────────

    @Step("Check if Slide-to-open element is visible on active call screen")
    public boolean isSlideToOpenVisible() {
        try {
            return DriverManager.getDriver().findElement(slideToOpenLayout).isDisplayed();
        } catch (Exception e) {
            log.warn("Slide-to-open layout not found: {}", e.getMessage());
            return false;
        }
    }

    @Step("Perform slide gesture at {percentage}% of total distance (0.0–1.0)")
    public boolean performSlideGesture(double percentage) {
        try {
            WebElement lockIcon = DriverManager.getDriver().findElement(slideLockIcon);
            WebElement grayLock = DriverManager.getDriver().findElement(slideGrayLock);

            int startX = lockIcon.getLocation().getX() + lockIcon.getSize().getWidth() / 2;
            int startY = lockIcon.getLocation().getY() + lockIcon.getSize().getHeight() / 2;
            int targetX = grayLock.getLocation().getX() + grayLock.getSize().getWidth() / 2;
            int endX = startX + (int) ((targetX - startX) * percentage);

            PointerInput finger = new PointerInput(PointerInput.Kind.TOUCH, "finger");
            Sequence swipe = new Sequence(finger, 1);
            swipe.addAction(finger.createPointerMove(Duration.ZERO, PointerInput.Origin.viewport(), startX, startY));
            swipe.addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()));
            // Slow movement (~800 ms) to simulate a deliberate human gesture
            swipe.addAction(finger.createPointerMove(Duration.ofMillis(800), PointerInput.Origin.viewport(), endX, startY));
            swipe.addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()));
            ((AndroidDriver) DriverManager.getDriver()).perform(List.of(swipe));

            log.info("Slide gesture performed at {}% — start x={} end x={}", (int) (percentage * 100), startX, endX);
            return true;
        } catch (Exception e) {
            log.warn("Slide gesture failed: {}", e.getMessage());
            return false;
        }
    }

    @Step("Wait up to 5 s for Slide-to-open to be dismissed (action triggered by full slide)")
    public boolean isSlideActionTriggered() {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(5))
                    .until(ExpectedConditions.invisibilityOfElementLocated(slideToOpenLayout));
            log.info("Slide-to-open dismissed — door unlock action triggered");
            return true;
        } catch (Exception e) {
            log.warn("Slide-to-open still visible after full slide — action may not have fired");
            return false;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────

    @Step("Tap hang-up button to end the active call")
    public void tapHangUp() {
        log.info("Tapping hang-up button to end call");
        DriverManager.drainLogcat();
        new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(HANGUP_TIMEOUT_SEC))
                .until(ExpectedConditions.elementToBeClickable(hangUpButton))
                .click();
        log.info("Hang-up tapped");
    }

    @Step("Wait up to 10 s for call screen to dismiss after hang-up")
    public boolean isCallScreenDismissed() {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(HANGUP_TIMEOUT_SEC))
                    .until(ExpectedConditions.invisibilityOfElementLocated(remoteVideoView));
            log.info("Call screen dismissed — remote video no longer visible");
            return true;
        } catch (Exception e) {
            log.warn("Call screen still visible after hang-up");
            return false;
        }
    }

    // ── TS-004-13: Permission failure toast ───────────────────────────────────

    private static final String CALL_FAILED_TOAST_TEXT =
            "Call failed: Record audio permissions are required to create an audio track.";

    private final By callFailedToast = By.xpath(
            "//android.widget.Toast[@text='" + CALL_FAILED_TOAST_TEXT + "']");

    @Step("Wait up to 10 s for 'Call failed: Record audio permissions' toast to appear")
    public boolean isCallFailedToastDisplayed() {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(10))
                    .until(ExpectedConditions.presenceOfElementLocated(callFailedToast));
            log.info("Call failed toast detected: '{}'", CALL_FAILED_TOAST_TEXT);
            return true;
        } catch (Exception e) {
            log.warn("Call failed toast not detected within 10 s");
            return false;
        }
    }

    // ── Logcat verifications ─────────────────────────────────────────────────

    @Step("Verify answerEvent API was called — check logcat for 'answerEvent'")
    public boolean isAnswerEventApiCalled() {
        return DriverManager.checkLogcat("answerEvent", "'answerEvent' API call");
    }

    @Step("Verify Twilio video room was joined — check logcat for 'Connected to Room'")
    public boolean isTwilioRoomJoined() {
        return DriverManager.checkLogcat("Connected to Room", "Twilio room join");
    }

    @Step("Verify completeEvent API was called after hang-up — check logcat for 'completeEvent'")
    public boolean isCompleteEventApiCalled() {
        return DriverManager.checkLogcat("completeEvent", "'completeEvent' API call");
    }
}
