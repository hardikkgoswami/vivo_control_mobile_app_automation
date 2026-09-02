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
 *
 * editProfileLink/userInfoHeaderText/signOutButtonLocalized/updateToastCloseButton —
 * added for US-014 (In-App Language Switching), from live page source the user
 * captured on-device 2026-08-12: the Account screen before switching (English), the
 * same screen after Edit Basic Information's Save navigates back to it in Spanish,
 * and the Sign Out confirmation alert triggered from the Spanish screen. userInfo
 * HeaderText/signOutButtonLocalized match EITHER language's string on purpose — the
 * whole point of TS-014-01/03/04 is asserting which one is actually showing via
 * getText(), not locating a single hardcoded string. That third capture also
 * confirmed the native Sign Out alert itself does NOT localize — it stays English
 * even when triggered from the Spanish Account screen — so the original English-only
 * dialogAlert/confirmSignOutBtn/cancelBtn below are correct for TS-014-05 too, no
 * Spanish variant needed. editProfileLink/userInfoHeaderText/signOutButtonLocalized/
 * updateToastCloseButton CONFIRMED via a passing live run of TS-014-01 (2026-08-12).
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

    // US-014 — first direct-child Link under the content wrapper; same structural
    // pattern WebContentPage.backLink already uses on the Digital Passes screen, here
    // resolving (on the Account screen) to the unnamed link that opens Edit Basic
    // Information — confirmed via live page source, user capture 2026-08-12.
    private final By editProfileLink = By.xpath("//XCUIElementTypeOther[@name=\"Vivo Control\"]/XCUIElementTypeLink[1]");

    // US-014 — language-agnostic on purpose: matches whichever language is active so
    // getText() can report which one that is.
    private final By userInfoHeaderText = By.xpath(
            "//XCUIElementTypeStaticText[@name='USER INFORMATION' or @name='INFORMACIÓN DE USUARIO']");
    private final By signOutButtonLocalized = By.xpath(
            "//XCUIElementTypeButton[@name='Sign Out' or @name='Cerrar sesión']");

    // US-014 — "Information updated successfully" toast shown after Save on Edit
    // Basic Information. Its Close (X) button keeps the literal name "Close" even
    // when the rest of the screen is Spanish-rendered — confirmed in the live capture.
    private final By updateToastCloseButton =
            By.xpath("//XCUIElementTypeOther[@name='alert']//XCUIElementTypeButton[@name='Close']");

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

    @Step("Tap profile link to open Edit Basic Information screen")
    public InAppLanguageSwitchingPage navigateToEditProfile() {
        log.info("Tapping profile link to open Edit Basic Information screen");
        WaitUtil.waitForClickable(editProfileLink).click();
        return new InAppLanguageSwitchingPage();
    }

    @Step("Dismiss the 'updated successfully' toast if present")
    public void dismissUpdateToastIfPresent() {
        if (WaitUtil.isElementPresent(updateToastCloseButton)) {
            log.info("Dismissing 'updated successfully' toast");
            WaitUtil.waitForClickable(updateToastCloseButton).click();
        }
    }

    // US-014 (TS-014-05) — the Account screen's own Sign Out button is localized
    // ("Cerrar sesión" in Spanish), but the native confirmation alert it triggers is
    // NOT — confirmed via live capture 2026-08-12: the alert stays
    // XCUIElementTypeAlert[@name='Sign Out'] with English "Cancel"/"Sign Out" buttons
    // even with the screen behind it in Spanish. So tapSignOutButtonLocalized() below
    // pairs with the existing English-only confirmSignOut(), not a Spanish variant —
    // there isn't one.
    @Step("Tap localized Sign Out button on Account screen")
    public void tapSignOutButtonLocalized() {
        log.info("Tapping localized Sign Out button — English confirmation dialog will appear");
        WaitUtil.waitForClickable(signOutButtonLocalized).click();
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

    @Step("Get localized USER INFORMATION header text")
    public String getUserInfoHeaderText() {
        return WaitUtil.waitForVisible(userInfoHeaderText).getText();
    }

    @Step("Get localized Sign Out button text")
    public String getSignOutButtonLocalizedText() {
        return WaitUtil.waitForVisible(signOutButtonLocalized).getText();
    }
}
