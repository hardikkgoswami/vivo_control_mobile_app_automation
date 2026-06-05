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

import java.time.Duration;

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

    @Step("Check if expand chevron (▼) is present on notification")
    public boolean isExpandButtonDisplayed() {
        try {
            DriverManager.getDriver().findElement(expandChevron);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
