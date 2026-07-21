package com.vivocontrol.pages.ios;

import com.vivocontrol.utils.WaitUtil;
import io.appium.java_client.AppiumBy;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * AccountPage — iOS
 *
 * Page object for the Account screen (reached via HomePage.navigateToAccountScreen())
 * and the native Sign Out confirmation alert (US-004).
 *
 * All locators verified against live Appium Inspector XML. Mirrors the Android
 * equivalent (pages/android/AccountPage.java, US-009 Sign Out) since this is the
 * same feature.
 */
public class AccountPage {

    private static final Logger log = LoggerFactory.getLogger(AccountPage.class);

    private final By signOutButton = AppiumBy.accessibilityId("Sign Out");

    // Native confirmation alert (UIAlertController) — confirmed via Appium Inspector
    private final By dialogAlert       = By.xpath("//XCUIElementTypeAlert[@name='Sign Out']");
    private final By dialogTitle       = By.xpath("//XCUIElementTypeAlert//XCUIElementTypeStaticText[1]");
    private final By dialogMessage     = By.xpath("//XCUIElementTypeAlert//XCUIElementTypeStaticText[2]");
    private final By confirmSignOutBtn = By.xpath("//XCUIElementTypeAlert[@name='Sign Out']//XCUIElementTypeButton[@name='Sign Out']");
    private final By cancelBtn         = By.xpath("//XCUIElementTypeAlert[@name='Sign Out']//XCUIElementTypeButton[@name='Cancel']");

    // ── Actions ──────────────────────────────────────────────────────────────

    @Step("Tap Sign Out button on Account screen")
    public void tapSignOutButton() {
        log.info("Tapping Sign Out button — confirmation dialog may appear");
        WaitUtil.waitForClickable(signOutButton).click();
    }

    @Step("Confirm Sign Out in dialog")
    public PhoneLoginPage confirmSignOut() {
        log.info("Confirming Sign Out in dialog");
        WaitUtil.waitForClickable(confirmSignOutBtn).click();
        return new PhoneLoginPage();
    }

    @Step("Cancel Sign Out in dialog")
    public void cancelSignOut() {
        log.info("Cancelling Sign Out in dialog");
        WaitUtil.waitForClickable(cancelBtn).click();
    }

    // ── Assertions / Getters ─────────────────────────────────────────────────

    @Step("Check if Account screen is displayed")
    public boolean isDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(signOutButton);
        log.info("Account screen displayed: {}", displayed);
        return displayed;
    }

    @Step("Check if Sign Out confirmation dialog is displayed")
    public boolean isSignOutDialogDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(dialogAlert);
        log.info("Sign Out confirmation dialog displayed: {}", displayed);
        return displayed;
    }

    @Step("Get Sign Out dialog title text")
    public String getDialogTitle() {
        return WaitUtil.waitForVisible(dialogTitle).getText();
    }

    @Step("Get Sign Out dialog message text")
    public String getDialogMessage() {
        return WaitUtil.waitForVisible(dialogMessage).getText();
    }
}
