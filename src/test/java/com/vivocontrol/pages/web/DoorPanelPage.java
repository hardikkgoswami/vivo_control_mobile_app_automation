package com.vivocontrol.pages.web;

import com.vivocontrol.base.ChromeDriverManager;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;

/**
 * DoorPanelPage — Web (Selenium)
 *
 * Represents the staging door panel UI that simulates a visitor pressing
 * the call button for a specific unit. Opening this URL and clicking Call
 * triggers an FCM push notification on the resident's mobile device.
 *
 * IMPORTANT — Locators below are based on visible text and will work for
 * most HTML structures. If the page re-renders or uses shadow DOM, inspect
 * the page source (F12) and adjust the XPaths accordingly.
 */
public class DoorPanelPage {

    private static final Logger log = LoggerFactory.getLogger(DoorPanelPage.class);

    private final WebDriver     driver;
    private final WebDriverWait wait;

    private static final String PANEL_URL = "https://staging.vivocontrol.com/q/d/BPZNLiAPg6jxtHSttBfGXhDu";

    // ── Locators ─────────────────────────────────────────────────────────────
    // Strategy: find the ancestor container that holds "Hardik Goswami" or "Unit 1",
    // then find the first clickable button inside it.
    // Adjust the ancestor step count [1] or class filter if your HTML differs.
    private final By residentContainer = By.xpath(
        "//*[contains(text(),'Hardik Goswami') or contains(text(),'Unit 1')]"
    );

    private final By unit1CallButton = By.xpath(
        "//*[contains(text(),'Hardik Goswami')]"
        + "/ancestor::*[self::div or self::li or self::section or self::article][1]"
        + "//button"
    );

    // Fallback — any button on the page with 'Call' text (use if above fails)
    private final By anyCallButton = By.xpath(
        "//span[@class='dir-tenant-name' and text()='Hardik Goswami']//ancestor::div[@class='dir-unit-card']//div[@data-controller='call-button']"
    );

    // Cancel button shown on the door panel after a call is initiated
    private final By cancelCallButton = By.xpath("//button[contains(normalize-space(), 'Cancel')]");

    public DoorPanelPage() {
        this.driver = ChromeDriverManager.getChromeDriver();
        this.wait   = new WebDriverWait(driver, Duration.ofSeconds(15));
    }

    // ── Actions ──────────────────────────────────────────────────────────────

    @Step("Open staging door panel URL")
    public DoorPanelPage open() {
        log.info("Navigating to door panel: {}", PANEL_URL);
        driver.get(PANEL_URL);
        return this;
    }

    @Step("Click Call button for Unit 1 — Hardik Goswami")
    public void clickCallButton() {
        log.info("Waiting for Unit 1 / Hardik Goswami section to load");
        wait.until(ExpectedConditions.visibilityOfElementLocated(residentContainer));

        log.info("Clicking Call button");
        try {
            wait.until(ExpectedConditions.elementToBeClickable(unit1CallButton)).click();
            log.info("Clicked Call button via resident container scope");
        } catch (Exception e) {
            log.warn("Scoped locator failed — falling back to any 'Call' button: {}", e.getMessage());
            wait.until(ExpectedConditions.elementToBeClickable(anyCallButton)).click();
            log.info("Clicked Call button via fallback locator");
        }
    }

    @Step("Click Cancel button on door panel to send cancel_call / hangup FCM to device")
    public void clickCancelButton() {
        log.info("Waiting for Cancel button on door panel");
        wait.until(ExpectedConditions.elementToBeClickable(cancelCallButton)).click();
        log.info("Cancel button clicked — server will send cancel_call / hangup FCM to device");
    }

    // ── Assertions / Getters ─────────────────────────────────────────────────

    @Step("Check if door panel page is loaded (resident section visible)")
    public boolean isLoaded() {
        try {
            wait.until(ExpectedConditions.visibilityOfElementLocated(residentContainer));
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
