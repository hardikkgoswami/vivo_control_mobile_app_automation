package com.vivocontrol.utils;

import com.vivocontrol.base.DriverManager;
import io.appium.java_client.ios.IOSDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.Map;

/**
 * WaitUtil
 *
 * Centralised wait helpers. Always use these instead of Thread.sleep().
 * All waits use the configured explicit.wait timeout from config.properties.
 */
public class WaitUtil {

    private WaitUtil() {}

    public static WebElement waitForVisible(By locator) {
        return DriverManager.getWait()
                .until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    public static WebElement waitForClickable(By locator) {
        return DriverManager.getWait()
                .until(ExpectedConditions.elementToBeClickable(locator));
    }

    public static boolean waitForInvisible(By locator) {
        return DriverManager.getWait()
                .until(ExpectedConditions.invisibilityOfElementLocated(locator));
    }

    public static WebElement waitForVisible(By locator, int timeoutSeconds) {
        return new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(timeoutSeconds))
                .until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    public static boolean isElementPresent(By locator) {
        try {
            DriverManager.getDriver().findElement(locator);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // Unlike isElementPresent(), this fails a present-but-invisible element (e.g. a
    // screen's elements still in the tree with visible=false behind an alert overlay)
    // rather than reporting it as displayed — use this wherever "is this screen actually
    // showing" needs to be falsifiable, not just "does this locator resolve to something".
    public static boolean isElementVisible(By locator) {
        try {
            return DriverManager.getWait()
                    .until(ExpectedConditions.visibilityOfElementLocated(locator)) != null;
        } catch (Exception e) {
            return false;
        }
    }

    // Was duplicated identically in CreatePassPage and SettingsPage — moved here as the
    // single shared implementation. iOS-ONLY, unlike the rest of this platform-neutral
    // class — "mobile: scroll" is an XCUITest command; an Android caller would need
    // "mobile: scrollGesture" instead. The guard below turns a would-be
    // ClassCastException at the DriverManager.getDriver() cast into a message that
    // names the actual constraint, so an Android caller finds out why at the call site
    // rather than off a bare cast failure.
    public static void scrollDown(int times) {
        if (!(DriverManager.getDriver() instanceof IOSDriver)) {
            throw new IllegalStateException(
                    "WaitUtil.scrollDown() is iOS-only (uses the XCUITest 'mobile: scroll' command) — " +
                    "not usable with the current driver");
        }
        IOSDriver driver = (IOSDriver) DriverManager.getDriver();
        for (int i = 0; i < times; i++) {
            driver.executeScript("mobile: scroll", Map.of("direction", "down"));
        }
    }
}
