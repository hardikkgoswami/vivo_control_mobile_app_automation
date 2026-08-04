package com.vivocontrol.pages.web;

import com.vivocontrol.base.ChromeDriverManager;
import com.vivocontrol.config.ConfigReader;
import io.qameta.allure.Step;
import org.aeonbits.owner.ConfigFactory;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;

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

    private static final String PANEL_URL = ConfigFactory.create(ConfigReader.class).panelUrl();

    // ── Locators ─────────────────────────────────────────────────────────────
    // Strategy: find the ancestor container that holds "Hardik Goswami" or "Unit 1",
    // then find the first clickable button inside it.
    // Adjust the ancestor step count [1] or class filter if your HTML differs.
    private final By residentContainer = By.xpath(
        "//*[contains(text(),'Hardik Goswami') or contains(text(),'Unit 100')]"
    );

    private final By unit100CallButton = By.xpath("//span[text()='Hardik Goswami']//ancestor::*[@class='dir-unit-card']//button[@class='dir-call-btn']");

    // Cancel button shown on the door panel after a call is initiated
    private final By cancelCallButton = By.xpath("//button[contains(normalize-space(), 'Cancel')]");

    // "End Call" button shown on the door panel during an active call (class: call-hangup-btn)
    private final By endCallButton = By.cssSelector("button.call-hangup-btn");

    // "Access Granted!" overlay — shown after resident completes the Slide-to-open gesture
    private final By accessGrantedHeading = By.cssSelector("h2.vap-title");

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

        JavascriptExecutor js = (JavascriptExecutor) driver;

        for (int i = 0; i < 10; i++) {
            List<WebElement> buttons = driver.findElements(unit100CallButton);

            if (!buttons.isEmpty()) {
                js.executeScript("arguments[0].scrollIntoView({block:'center'});", buttons.get(0));
                js.executeScript("arguments[0].click();", buttons.get(0));
                log.info("Clicked Call button");
                return;
            }

            js.executeScript("window.scrollBy(0, 300)");
        }

        throw new NoSuchElementException("Call button not found");
    }

    @Step("Click Cancel button on door panel to send cancel_call / hangup FCM to device")
    public void clickCancelButton() {
        log.info("Waiting for Cancel button on door panel");
        wait.until(ExpectedConditions.elementToBeClickable(cancelCallButton)).click();
        log.info("Cancel button clicked — server will send cancel_call / hangup FCM to device");
    }

    @Step("Click End Call button on door panel to hang up the active call")
    public void clickEndCallButton() {
        log.info("Waiting for End Call button on door panel");
        wait.until(ExpectedConditions.elementToBeClickable(endCallButton)).click();
        log.info("End Call button clicked");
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

    @Step("Wait up to 10 s for 'Access Granted!' overlay to appear and verify heading text")
    public boolean isAccessGrantedDisplayed() {
        try {
            WebElement heading = new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(ExpectedConditions.visibilityOfElementLocated(accessGrantedHeading));
            String text = heading.getText();
            log.info("Access Granted overlay heading text: '{}'", text);
            return "Access Granted!".equals(text);
        } catch (Exception e) {
            log.warn("'Access Granted!' overlay not visible within 10 s");
            return false;
        }
    }

    @Step("Wait up to 15 s for panel call screen to close after hang-up (End Call button disappears)")
    public boolean isCallEndedOnPanel() {
        try {
            wait.until(ExpectedConditions.invisibilityOfElementLocated(endCallButton));
            log.info("Panel call screen closed — End Call button no longer visible");
            return true;
        } catch (Exception e) {
            log.warn("Panel call screen still showing End Call button after hang-up");
            return false;
        }
    }

    // Non-waiting presence check — unlike isRingingClearedOnPanel() (which waits for the
    // Cancel button to disappear), this is a one-shot check for cleanup code that needs to
    // know whether there's actually a ringing call to cancel before calling
    // clickCancelButton(), which otherwise burns its full wait timeout when there's
    // nothing to click (e.g. a call that already ended normally).
    @Step("Check whether the panel is currently showing the ringing/Cancel state (no wait)")
    public boolean isCallRinging() {
        boolean ringing = !driver.findElements(cancelCallButton).isEmpty();
        log.info("Door panel ringing state (Cancel button present): {}", ringing);
        return ringing;
    }

    /**
     * Proxy signal for TS-009-03 (decline on the phone). Confirmed via a live run
     * (2026-07-23): the panel shows "Calling..." + a Cancel button while ringing; there
     * is no explicit "Missed"/"Declined" text anywhere in the page source after a
     * decline — instead the Cancel button disappears and the panel reverts to its idle
     * Call-button state. This can't confirm the specific POST /events/{id}/miss request
     * fired, but it does confirm the panel's ringing state cleared in response to the
     * decline reaching the server.
     */
    @Step("Wait up to 15 s for the panel's ringing/Cancel state to clear after the call is declined")
    public boolean isRingingClearedOnPanel() {
        try {
            wait.until(ExpectedConditions.invisibilityOfElementLocated(cancelCallButton));
            log.info("Panel ringing state cleared — Cancel button no longer visible");
            return true;
        } catch (Exception e) {
            log.warn("Panel still showing Cancel button after decline");
            return false;
        }
    }
}
