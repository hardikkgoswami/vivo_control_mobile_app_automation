package com.vivocontrol.pages.android;

import com.vivocontrol.utils.WaitUtil;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * HomePage — Android
 *
 * Page Object for the main Home screen (Hotwire/WebView-based).
 * Navigation bar tabs are native elements accessible without context switching.
 */
public class HomePage {

    private static final Logger log = LoggerFactory.getLogger(HomePage.class);

    // ── Locators ─────────────────────────────────────────────────────────────
    private final By homeNavigatorHost = By.id("com.vivotenant:id/home_navigator_host");
    private final By accountTab        = By.xpath("//android.view.View[@content-desc='account']");
    private final By homeTab           = By.xpath("//android.view.View[@content-desc='home']");
    private final By welcomeText       = By.xpath("//android.widget.TextView[contains(@text,'Welcome')]");

    // ── Actions ──────────────────────────────────────────────────────────────

    @Step("Tap Account tab")
    public AccountPage tapAccountTab() {
        log.info("Tapping Account tab");
        WaitUtil.waitForClickable(accountTab).click();
        return new AccountPage();
    }

    @Step("Tap Home tab")
    public HomePage tapHomeTab() {
        log.info("Tapping Home tab");
        WaitUtil.waitForClickable(homeTab).click();
        return this;
    }

    // ── Assertions / Getters ─────────────────────────────────────────────────

    @Step("Check if Home screen is displayed")
    public boolean isDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(homeNavigatorHost);
        log.info("Home screen displayed: {}", displayed);
        return displayed;
    }

    @Step("Wait up to {timeoutSec} s for Home screen to appear")
    public boolean isDisplayed(int timeoutSec) {
        try {
            WaitUtil.waitForVisible(homeNavigatorHost, timeoutSec);
            log.info("Home screen appeared within {} s", timeoutSec);
            return true;
        } catch (Exception e) {
            log.warn("Home screen not visible within {} s", timeoutSec);
            return false;
        }
    }

    @Step("Get welcome text")
    public String getWelcomeText() {
        return WaitUtil.waitForVisible(welcomeText).getText();
    }
}
