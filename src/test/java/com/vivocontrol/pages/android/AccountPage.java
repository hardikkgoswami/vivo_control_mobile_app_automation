package com.vivocontrol.pages.android;

import com.vivocontrol.utils.WaitUtil;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * AccountPage — Android
 *
 * Page Object for the Account screen (accessible via bottom nav → account tab).
 * Also handles the native Sign Out confirmation dialog that appears after
 * tapping the Sign Out button.
 *
 * Locators verified from Appium Inspector XML (account screen + sign out dialog).
 */
public class AccountPage {

    private static final Logger log = LoggerFactory.getLogger(AccountPage.class);

    // ── Account screen locators ───────────────────────────────────────────────
    private final By signOutButton = By.xpath("//android.widget.Button[@text='Sign Out']");
    private final By dndToggle     = By.id("dndToggle");

    // ── Sign Out confirmation dialog locators ─────────────────────────────────
    private final By dialogTitle      = By.id("com.vivotenant:id/tv_dialog_title");
    private final By dialogMessage    = By.id("com.vivotenant:id/tv_dialog_message");
    private final By confirmSignOutBtn = By.xpath(
            "//android.widget.LinearLayout[@resource-id='com.vivotenant:id/actions_container']" +
            "//android.widget.TextView[@text='Sign Out']");
    private final By cancelBtn        = By.xpath("//android.widget.TextView[@text='Cancel']");

    // ── Actions ──────────────────────────────────────────────────────────────

    @Step("Tap Sign Out button on Account screen")
    public AccountPage tapSignOutButton() {
        log.info("Tapping Sign Out button — confirmation dialog should appear");
        WaitUtil.waitForClickable(signOutButton).click();
        return this;
    }

    @Step("Confirm Sign Out in dialog")
    public PhoneLoginPage confirmSignOut() {
        log.info("Confirming Sign Out in dialog");
        WaitUtil.waitForClickable(confirmSignOutBtn).click();
        return new PhoneLoginPage();
    }

    @Step("Cancel Sign Out in dialog")
    public AccountPage cancelSignOut() {
        log.info("Cancelling Sign Out in dialog");
        WaitUtil.waitForClickable(cancelBtn).click();
        return this;
    }

    // ── Assertions / Getters ─────────────────────────────────────────────────

    @Step("Check if Account screen is displayed")
    public boolean isDisplayed() {
        return WaitUtil.isElementPresent(signOutButton);
    }

    @Step("Check if Sign Out confirmation dialog is displayed")
    public boolean isSignOutDialogDisplayed() {
        return WaitUtil.isElementPresent(dialogTitle);
    }

    @Step("Get Sign Out dialog title text")
    public String getDialogTitle() {
        return WaitUtil.waitForVisible(dialogTitle).getText();
    }

    @Step("Get Sign Out dialog message text")
    public String getDialogMessage() {
        return WaitUtil.waitForVisible(dialogMessage).getText();
    }

    @Step("Check if DND toggle is checked")
    public boolean isDndToggleChecked() {
        return "true".equals(
                WaitUtil.waitForVisible(dndToggle).getAttribute("checked"));
    }
}
