package com.vivocontrol.pages.ios;

import com.vivocontrol.utils.WaitUtil;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * GoogleAccountChooserPage — iOS
 *
 * Page object for Google's native "Choose an account" screen (accounts.google.com),
 * reached by tapping "Continue with Google" on the WorkOS sign-in page. This screen
 * renders "to continue to WorkOS" above the account list — Google's own confirmation
 * that the OAuth client_id resolved to the correct relying party. Checking for it here
 * proves the OAuth client is wired correctly end-to-end (through Google, not just in
 * the outgoing request URL) without needing to select an account or complete auth —
 * which matters because completing auth currently trips a separate "user doesn't
 * exist" bug. We deliberately stop before account selection.
 *
 * Locators verified against live iOS XML source (Appium Inspector). Note: the screen
 * also has a WorkOS logo (XCUIElementTypeImage, name="WorkOS") higher up, so
 * workOsBrandingText specifically targets the XCUIElementTypeButton inside the
 * "to continue to WorkOS" line (the two share the same accessibility name/label and
 * are otherwise indistinguishable except by element type).
 */
public class GoogleAccountChooserPage {

    private static final Logger log = LoggerFactory.getLogger(GoogleAccountChooserPage.class);

    private final By chooseAccountHeader = By.xpath(
            "//XCUIElementTypeStaticText[@name='Choose an account']");
    private final By workOsBrandingText  = By.xpath(
            "//XCUIElementTypeButton[@name='WorkOS']");

    @Step("Check if Google account chooser is displayed")
    public boolean isDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(chooseAccountHeader);
        log.info("Google account chooser displayed: {}", displayed);
        return displayed;
    }

    @Step("Check if the account chooser identifies WorkOS as the relying party")
    public boolean isWorkOsBrandingDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(workOsBrandingText);
        log.info("WorkOS branding displayed on account chooser: {}", displayed);
        return displayed;
    }
}
