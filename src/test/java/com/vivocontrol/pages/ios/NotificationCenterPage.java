package com.vivocontrol.pages.ios;

import com.vivocontrol.base.DriverManager;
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
 * NotificationCenterPage — iOS
 *
 * Drives the stock iOS Notification Center overlay (swipe down from the top of the
 * screen) to check for missed-call / push notifications — US-011.
 *
 * NEW capability for this suite as of 2026-08-03 — no prior class in this project
 * inspects Notification Center or performs a Springboard-level swipe gesture. The
 * vertical swipe coordinates and the notification-cell locator below are ESTIMATES,
 * NOT YET VERIFIED live — modeled the same way IncomingCallPage's original banner-tap
 * coordinates started as an estimate before being confirmed on a real run.
 *
 * Swipe coordinates: x is derived at call time from the driver's actual window width
 * (horizontalCenter(), 2026-08-11 — was previously a hardcoded 207, the horizontal
 * center of one specific iPhone XR's 414pt-wide screen; deriving it survives a device
 * swap instead of silently opening Control Center on a wider screen), from y=10 (just
 * below the status bar) down to y=500. Swiping from top-left/top-center opens
 * Notification Center; swiping from the top-right corner opens Control Center instead
 * — an easy mix-up to recalibrate for if this doesn't land correctly on a real run.
 */
public class NotificationCenterPage {

    private static final Logger log = LoggerFactory.getLogger(NotificationCenterPage.class);

    private static final int SWIPE_START_Y = 10;
    private static final int SWIPE_OPEN_END_Y  = 500;
    private static final int SWIPE_CLOSE_END_Y = 850;

    // Notification cells surface the app's display name — matches "Vivo Control",
    // confirmed elsewhere as this app's XCUITest-visible name (see
    // ActiveVideoCallPage's XCUIElementTypeApplication[@name='Vivo Control'] locator).
    private final By vivoControlNotificationCell = By.xpath(
            "//XCUIElementTypeCell[contains(@name,'Vivo Control') or .//*[contains(@name,'Vivo Control')]]");

    @Step("Swipe down from the top of the screen to open Notification Center")
    public void open() {
        int swipeX = horizontalCenter();
        log.info("Swiping down from top of screen ({}, {}) -> ({}, {}) to open Notification Center",
                swipeX, SWIPE_START_Y, swipeX, SWIPE_OPEN_END_Y);
        swipe(swipeX, SWIPE_START_Y, SWIPE_OPEN_END_Y);
    }

    @Step("Swipe up to dismiss Notification Center")
    public void close() {
        int swipeX = horizontalCenter();
        log.info("Swiping up ({}, {}) -> ({}, {}) to dismiss Notification Center",
                swipeX, SWIPE_OPEN_END_Y, swipeX, SWIPE_CLOSE_END_Y);
        swipe(swipeX, SWIPE_OPEN_END_Y, SWIPE_CLOSE_END_Y);
    }

    // Derived from the driver's actual window width rather than hardcoded, so this
    // survives a device swap instead of silently opening Control Center on a wider
    // screen (2026-08-11 review).
    private int horizontalCenter() {
        return ((IOSDriver) DriverManager.getDriver()).manage().window().getSize().getWidth() / 2;
    }

    @Step("Check whether a Vivo Control notification is present in Notification Center")
    public boolean isVivoControlNotificationDisplayed() {
        IOSDriver driver = (IOSDriver) DriverManager.getDriver();
        boolean present = !driver.findElements(vivoControlNotificationCell).isEmpty();
        log.info("Vivo Control notification present in Notification Center: {}", present);
        return present;
    }

    private void swipe(int x, int startY, int endY) {
        IOSDriver driver = (IOSDriver) DriverManager.getDriver();
        PointerInput finger = new PointerInput(PointerInput.Kind.TOUCH, "finger");
        Sequence swipe = new Sequence(finger, 1);
        swipe.addAction(finger.createPointerMove(Duration.ZERO, PointerInput.Origin.viewport(), x, startY));
        swipe.addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()));
        swipe.addAction(finger.createPointerMove(Duration.ofMillis(400), PointerInput.Origin.viewport(), x, endY));
        swipe.addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()));
        driver.perform(List.of(swipe));
    }
}
