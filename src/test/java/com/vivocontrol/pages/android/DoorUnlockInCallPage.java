package com.vivocontrol.pages.android;

import com.vivocontrol.base.DriverManager;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;

/**
 * DoorUnlockInCallPage — Android
 *
 * Covers the verification side of the in-call door unlock feature (US-006).
 * The actual unlock gesture (slide-to-open) is performed via
 * IncomingVideoCallPage.performSlideGesture() — that implementation is reused
 * here rather than duplicated.
 *
 * This page provides:
 *   - Logcat check: triggerZone API was called after the slide
 *   - UI checks: success indicator and error message visibility
 *
 * IMPORTANT — success/error locators must be confirmed via Appium Inspector
 * on a live call once the feature is deployed to the test build.
 */
public class DoorUnlockInCallPage {

    private static final Logger log = LoggerFactory.getLogger(DoorUnlockInCallPage.class);

    private static final int DEFAULT_TIMEOUT_SEC = 10;

    // ── Success indicator — shown after triggerZone returns 2xx ─────────────
    // Could be a Toast, a dedicated TextView, or a brief overlay — confirm via
    // Appium Inspector after a successful slide unlock on a live call
    private final By successIndicator = By.xpath(
        "//android.widget.TextView[contains(@text,'Unlocked') " +
        "or contains(@text,'Access Granted') or contains(@text,'Success')]"
    );

    // ── Error message — shown when triggerZone returns an error ──────────────
    // Confirm the exact text and resource-id via Appium Inspector
    private final By errorMessage = By.xpath(
        "//android.widget.TextView[contains(@text,'failed') " +
        "or contains(@text,'error') or contains(@text,'Error')]"
    );

    // ── Assertions ───────────────────────────────────────────────────────────

    @Step("Wait up to 10 s for success indicator to appear after door unlock slide")
    public boolean isSuccessIndicatorDisplayed() {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(DEFAULT_TIMEOUT_SEC))
                    .until(ExpectedConditions.visibilityOfElementLocated(successIndicator));
            log.info("Success indicator visible after unlock slide");
            return true;
        } catch (Exception e) {
            log.warn("Success indicator not visible within {} s — confirm element text/resource-id " +
                     "via Appium Inspector on a live successful unlock", DEFAULT_TIMEOUT_SEC);
            return false;
        }
    }

    @Step("Wait up to 10 s for error message to appear after API failure")
    public boolean isErrorMessageDisplayed() {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(DEFAULT_TIMEOUT_SEC))
                    .until(ExpectedConditions.visibilityOfElementLocated(errorMessage));
            log.info("Error message visible after failed unlock");
            return true;
        } catch (Exception e) {
            log.warn("Error message not visible within {} s — confirm element text/resource-id " +
                     "via Appium Inspector with a failing API response", DEFAULT_TIMEOUT_SEC);
            return false;
        }
    }

    // ── Logcat verification ──────────────────────────────────────────────────

    @Step("Verify triggerZone API was called — check logcat for 'triggerZone'")
    public boolean isTriggerZoneApiCalled() {
        return DriverManager.checkLogcat("triggerZone", "'triggerZone' API call");
    }

    /**
     * Dumps all logcat entries that contain zone/unlock/API-related keywords.
     * Call this after a successful slide unlock to discover the exact log token
     * the app emits — use that token to improve isTriggerZoneApiCalled() later.
     */
    @Step("Dump zone/unlock-related logcat entries to identify the correct API log token")
    public void dumpZoneRelatedLogcatEntries() {
        try {
            log.info("=== Zone/unlock logcat entries (use these to find the correct API token) ===");
            DriverManager.getDriver()
                    .manage().logs().get("logcat").getAll()
                    .stream()
                    .filter(e -> {
                        String m = e.getMessage().toLowerCase();
                        return m.contains("zone") || m.contains("unlock") || m.contains("trigger")
                                || m.contains("vivotenant") || m.contains("okhttp")
                                || m.contains("/api/") || m.contains("http");
                    })
                    .forEach(e -> log.info("  {}", e.getMessage()));
            log.info("=== End zone/unlock logcat entries ===");
        } catch (Exception e) {
            log.warn("Could not read logcat for dump: {}", e.getMessage());
        }
    }
}
