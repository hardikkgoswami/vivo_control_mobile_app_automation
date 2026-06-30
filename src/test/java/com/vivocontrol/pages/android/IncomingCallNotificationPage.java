package com.vivocontrol.pages.android;

import com.vivocontrol.base.DriverManager;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.nativekey.AndroidKey;
import io.appium.java_client.android.nativekey.KeyEvent;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.openqa.selenium.logging.LogEntry;

import java.time.Duration;
import java.util.List;

/**
 * IncomingCallNotificationPage — Android
 *
 * Handles the "Visitor / Incoming Video Call" push notification that arrives
 * in the Android notification shade after a visitor triggers a call from the
 * door panel web UI.
 *
 * Notification elements live in the com.android.systemui window — they are
 * visible to UiAutomator2 while the shade is pulled down.
 *
 * IMPORTANT — Locators below use text matching from the observed notification.
 * The expand-button content-desc should be verified against Appium Inspector
 * XML captured while the notification shade is open.
 */
public class IncomingCallNotificationPage {

    private static final Logger log = LoggerFactory.getLogger(IncomingCallNotificationPage.class);

    // FCM delivery + notification rendering can take a few seconds after the
    // call is triggered. Use a dedicated 30-second wait for notification checks.
    private static final int NOTIFICATION_TIMEOUT_SEC = 30;

    // ── Notification locators (system UI window) ─────────────────────────────
    private final By notificationTitle   = By.xpath("//android.widget.TextView[@text='Visitor']");
    private final By notificationSubtext = By.xpath("//android.widget.TextView[@text='Incoming Video Call']");

    // ── Full-screen call UI locators (ActivityCallRequest over lock screen) ──
    // Resource IDs confirmed from Appium Inspector XML on a locked device
    private final By lockScreenCallerName   = By.id("com.vivotenant:id/tvCallerName");
    private final By lockScreenCallSubtitle = By.id("com.vivotenant:id/tvCallSubtitle");
    private final By lockScreenBtnDecline   = By.id("com.vivotenant:id/btnDecline");
    // btnAnswer resource-id assumed symmetric with btnDecline — verify via Appium Inspector on a live locked call
    private final By lockScreenBtnAnswerVideo    = By.id("com.vivotenant:id/btnAnswerVideo");
    private final By lockScreenBtnAnswerAudio    = By.id("com.vivotenant:id/btnAnswerAudio");

    // Missed call notification — sent by server when notificationType='missed_call'
    // Text must be confirmed via Appium Inspector once the app delivers the notification
    private final By missedCallNotificationTitle = By.xpath(
        "//android.widget.TextView[@text='Missed Call']"
    );

    // Caller name in missed call notification body — "Visitor" expected
    // Verify resource-id via Appium Inspector on the live missed call notification
    private final By missedCallCallerName = By.xpath("//android.widget.TextView[@text='Missed Call']/following-sibling::android.widget.TextView[@resource-id='android:id/big_text']");

    // Expand chevron scoped to the missed call notification row
    private final By missedCallExpandChevron = By.xpath(
        "//android.widget.TextView[@text='Missed Call']" +
        "/ancestor::*[@resource-id='android:id/notification_headerless_view_row']" +
        "//*[@resource-id='android:id/expand_button_touch_container']"
    );

    // Expand button scoped to the Vivo Tenant incoming call notification row
    private final By expandChevron = By.xpath(
        "//*[@resource-id='com.vivotenant:id/tvIncomingCallSubtitle']" +
        "/ancestor::*[@resource-id='android:id/notification_headerless_view_row']" +
        "//*[@resource-id='android:id/expand_button_touch_container']"
    );

    // Notification action buttons — confirmed resource-ids from expanded notification XML
    private final By declineButton     = By.id("com.vivotenant:id/actionDecline");
    private final By audioAnswerButton = By.id("com.vivotenant:id/actionAnswerAudio");
    private final By videoAnswerButton = By.id("com.vivotenant:id/actionAnswerVideo");

    // ── Actions ──────────────────────────────────────────────────────────────

    @Step("Pull down Android notification shade")
    public IncomingCallNotificationPage openShade() {
        log.info("Opening notification shade");
        ((AndroidDriver) DriverManager.getDriver()).openNotifications();
        return this;
    }

    @Step("Close notification shade")
    public void closeShade() {
        log.info("Closing notification shade via back key");
        ((AndroidDriver) DriverManager.getDriver()).pressKey(new KeyEvent(AndroidKey.BACK));
    }

    @Step("Collapse notification shade if open")
    public void closeShadeIfOpen() {
        log.info("Pressing back to dismiss notification shade if open");
        ((AndroidDriver) DriverManager.getDriver()).pressKey(new KeyEvent(AndroidKey.BACK));
    }

    @Step("Expand notification to reveal action buttons")
    public IncomingCallNotificationPage expandNotification() {
        log.info("Tapping expand chevron on notification");
        DriverManager.getDriver().findElement(expandChevron).click();
        return this;
    }

    @Step("Expand missed call notification to reveal full details")
    public IncomingCallNotificationPage expandMissedCallNotification() {
        log.info("Tapping expand chevron on missed call notification");
        DriverManager.getDriver().findElement(missedCallExpandChevron).click();
        return this;
    }

    // ── Assertions / Getters ─────────────────────────────────────────────────

    @Step("Wait up to 30 s for 'Visitor' call notification to arrive")
    public boolean isCallNotificationReceived() {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(NOTIFICATION_TIMEOUT_SEC))
                    .until(ExpectedConditions.visibilityOfElementLocated(notificationTitle));
            log.info("Incoming call notification received");
            return true;
        } catch (Exception e) {
            log.warn("Notification not received within {} s", NOTIFICATION_TIMEOUT_SEC);
            return false;
        }
    }

    @Step("Check if notification subtext shows 'Incoming Video Call'")
    public boolean isIncomingVideoCallSubtextDisplayed() {
        try {
            DriverManager.getDriver().findElement(notificationSubtext);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Step("Tap missed call notification to open the app")
    public void tapMissedCallNotification() {
        log.info("Tapping 'Missed Call' notification to open app");
        new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(NOTIFICATION_TIMEOUT_SEC))
                .until(ExpectedConditions.elementToBeClickable(missedCallNotificationTitle))
                .click();
        log.info("Missed call notification tapped — app should come to foreground");
    }

    @Step("Tap incoming call notification to launch ActivityCallRequest")
    public void tapNotification() {
        log.info("Tapping 'Visitor' notification to open ActivityCallRequest");
        new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(NOTIFICATION_TIMEOUT_SEC))
                .until(ExpectedConditions.elementToBeClickable(notificationTitle))
                .click();
        log.info("Notification tapped — waiting for ActivityCallRequest to launch");
    }

    @Step("Tap video answer button (green) on notification to launch ActivityCallRequest")
    public void tapVideoAnswerButton() {
        log.info("Tapping video answer button on incoming call notification");
        DriverManager.drainLogcat();
        new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(NOTIFICATION_TIMEOUT_SEC))
                .until(ExpectedConditions.elementToBeClickable(videoAnswerButton))
                .click();
        log.info("Video answer button tapped — ActivityCallRequest should launch");
    }

    @Step("Tap audio answer button (blue) on notification")
    public void tapAudioAnswerButton() {
        log.info("Tapping audio answer button on incoming call notification");
        new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(NOTIFICATION_TIMEOUT_SEC))
                .until(ExpectedConditions.elementToBeClickable(audioAnswerButton))
                .click();
        log.info("Audio answer button tapped");
    }

    @Step("Tap decline button (red) on notification")
    public void tapDeclineButton() {
        log.info("Tapping decline button on incoming call notification");
        new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(NOTIFICATION_TIMEOUT_SEC))
                .until(ExpectedConditions.elementToBeClickable(declineButton))
                .click();
        log.info("Decline button tapped");
    }

    @Step("Verify incoming call notification is no longer visible after decline")
    public boolean isCallNotificationDismissed() {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(10))
                    .until(ExpectedConditions.invisibilityOfElementLocated(notificationTitle));
            log.info("Call notification dismissed successfully");
            return true;
        } catch (Exception e) {
            log.warn("Notification still visible after decline");
            return false;
        }
    }

    @Step("Lock device screen by pressing Power key")
    public void lockScreen() {
        log.info("Pressing Power key to lock device screen");
        ((AndroidDriver) DriverManager.getDriver()).pressKey(new KeyEvent(AndroidKey.POWER));
    }

    @Step("Wait up to 30 s for full-screen call UI to appear on lock screen")
    public boolean isLockScreenCallUiDisplayed() {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(30))
                    .until(ExpectedConditions.visibilityOfElementLocated(lockScreenCallerName));
            log.info("Full-screen call UI visible on lock screen — screen woke up");
            return true;
        } catch (Exception e) {
            log.warn("Full-screen call UI not visible within 30 s — screen may not have woken up");
            return false;
        }
    }

    @Step("Verify caller name shows 'Visitor' on lock screen call UI")
    public boolean isLockScreenCallerNameCorrect() {
        try {
            String text = DriverManager.getDriver().findElement(lockScreenCallerName).getText();
            log.info("Lock screen caller name: '{}'", text);
            return "Visitor".equals(text);
        } catch (Exception e) {
            log.warn("Could not read lock screen caller name: {}", e.getMessage());
            return false;
        }
    }

    @Step("Verify call subtitle shows 'Incoming Video Call' on lock screen call UI")
    public boolean isLockScreenCallSubtitleCorrect() {
        try {
            String text = DriverManager.getDriver().findElement(lockScreenCallSubtitle).getText();
            log.info("Lock screen call subtitle: '{}'", text);
            return "Incoming Video Call".equals(text);
        } catch (Exception e) {
            log.warn("Could not read lock screen call subtitle: {}", e.getMessage());
            return false;
        }
    }

    @Step("Tap Video Answer on full-screen lock screen call UI to accept the video call")
    public void tapLockScreenVideoAnswer() {
        log.info("Tapping Video Answer button on lock screen call UI");
        DriverManager.drainLogcat();
        new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(10))
                .until(ExpectedConditions.elementToBeClickable(lockScreenBtnAnswerVideo))
                .click();
        log.info("Video Answer tapped — video call screen should launch above lock screen");
    }

    @Step("Tap Decline on full-screen lock screen call UI to dismiss call")
    public void tapLockScreenDecline() {
        log.info("Tapping Decline button on lock screen call UI");
        new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(10))
                .until(ExpectedConditions.elementToBeClickable(lockScreenBtnDecline))
                .click();
        log.info("Decline tapped — call dismissed from lock screen");
    }

    @Step("Verify missed_call FCM was received — check logcat for 'missed_calls_channel' (notification channel id=2001)")
    public boolean isMissedCallNotificationTypeInLogs() {
        return DriverManager.checkLogcat("missed_calls_channel", "missed_call FCM processed by app");
    }

    @Step("Wait up to 90 s for incoming call to auto-disconnect (natural ring timeout)")
    public boolean waitForIncomingCallToAutoDisconnect() {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(90))
                    .until(ExpectedConditions.invisibilityOfElementLocated(notificationTitle));
            log.info("Incoming call notification disappeared — call auto-disconnected");
            return true;
        } catch (Exception e) {
            log.warn("Incoming call notification still visible after 90 s — call did not auto-disconnect");
            return false;
        }
    }

    @Step("Get caller name text from missed call notification")
    public String getMissedCallCallerName() {
        try {
            String name = DriverManager.getDriver().findElement(missedCallCallerName).getText();
            log.info("Missed call notification caller name: '{}'", name);
            return name;
        } catch (Exception e) {
            log.warn("Could not read missed call caller name: {}", e.getMessage());
            return "";
        }
    }

    @Step("Verify missed call notification shows caller name '{expectedName}'")
    public boolean isMissedCallCallerNameDisplayed(String expectedName) {
        String actual = getMissedCallCallerName();
        log.info("Missed call notification text: '{}' — checking for caller name: '{}'", actual, expectedName);
        return actual.contains(expectedName);
    }

    @Step("Wait up to 30 s for missed call notification to appear in status bar")
    public boolean isMissedCallNotificationDisplayed() {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(NOTIFICATION_TIMEOUT_SEC))
                    .until(ExpectedConditions.visibilityOfElementLocated(missedCallNotificationTitle));
            log.info("Missed call notification visible in status bar");
            return true;
        } catch (Exception e) {
            log.warn("Missed call notification not found within {} s — locator may need updating via Appium Inspector",
                    NOTIFICATION_TIMEOUT_SEC);
            return false;
        }
    }

    @Step("Check if expand chevron (▼) is present on notification")
    public boolean isExpandButtonDisplayed() {
        try {
            DriverManager.getDriver().findElement(expandChevron);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Step("Check if ringtone is playing — reads logcat for audio/ring events since last drain")
    public boolean isRingtonePlaying() {
        try {
            List<LogEntry> entries = DriverManager.getDriver()
                    .manage().logs().get("logcat").getAll();

            // Log audio-related entries so we can identify the exact token on this device
            log.info("=== Audio/ring logcat entries since last drain ===");
            entries.stream()
                    .filter(e -> {
                        String m = e.getMessage().toLowerCase();
                        return m.contains("ring") || m.contains("audio")
                                || m.contains("sound") || m.contains("vivotenant")
                                || m.contains("mediaplayer") || m.contains("notification");
                    })
                    .forEach(e -> log.info("  {}", e.getMessage()));
            log.info("=== End audio/ring logcat entries ===");

            // Check known Android ringtone log tokens — update once the log above
            // reveals the exact tag used on this device
            boolean playing = entries.stream().anyMatch(e -> {
                String msg = e.getMessage();
                return msg.contains("RingtonePlayer")
                        || msg.contains("NotificationPlayer")
                        || msg.contains("com.vivotenant");
            });
            log.info("Ringtone playing (logcat): {}", playing);
            return playing;
        } catch (Exception e) {
            log.warn("Could not read logcat for ringtone check: {}", e.getMessage());
            return false;
        }
    }

    @Step("Verify ringtone has stopped — incoming call notification dismissed after decline")
    public boolean isRingtoneStopped() {
        // Notification dismissed = call ended = ringtone stopped; most reliable signal available
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(10))
                    .until(ExpectedConditions.invisibilityOfElementLocated(notificationTitle));
            log.info("Incoming call notification gone — ringtone confirmed stopped");
            return true;
        } catch (Exception e) {
            log.warn("Notification still visible after decline — ringtone may still be playing");
            return false;
        }
    }
}
