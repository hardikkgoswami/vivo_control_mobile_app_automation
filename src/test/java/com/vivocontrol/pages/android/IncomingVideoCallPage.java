package com.vivocontrol.pages.android;

import com.vivocontrol.base.DriverManager;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.logging.LogEntry;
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
    private static final int HANGUP_TIMEOUT_SEC        = 10;

    // ── Active call screen locators (confirmed from Appium Inspector) ────────
    private final By fullCallLayout  = By.id("com.vivotenant:id/layoutFullCall");
    private final By remoteVideoView = By.id("com.vivotenant:id/callerVideoView");
    private final By hangUpButton    = By.id("com.vivotenant:id/callEnd");
    private final By callerName      = By.id("com.vivotenant:id/tvCallerName");
    private final By callTimer       = By.id("com.vivotenant:id/tvCallerCallTime");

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

    @Step("Tap hang-up button to end the active call")
    public void tapHangUp() {
        log.info("Tapping hang-up button to end call");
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

    // ── Logcat verifications ─────────────────────────────────────────────────

    @Step("Verify answerEvent API was called — check logcat for 'answerEvent'")
    public boolean isAnswerEventApiCalled() {
        return checkLogcat("answerEvent", "'answerEvent' API call");
    }

    @Step("Verify Twilio video room was joined — check logcat for 'Connected to Room'")
    public boolean isTwilioRoomJoined() {
        return checkLogcat("Connected to Room", "Twilio room join");
    }

    // ── Private ──────────────────────────────────────────────────────────────

    private boolean checkLogcat(String token, String description) {
        try {
            List<LogEntry> logs = DriverManager.getDriver().manage().logs().get("logcat").getAll();
            boolean found = logs.stream().anyMatch(e -> e.getMessage().contains(token));
            if (found) {
                log.info("'{}' confirmed in logcat — {}", token, description);
            } else {
                log.warn("'{}' not found in logcat — {} may not have occurred yet", token, description);
            }
            return found;
        } catch (Exception e) {
            log.warn("Could not read logcat while checking '{}': {}", token, e.getMessage());
            return false;
        }
    }
}
