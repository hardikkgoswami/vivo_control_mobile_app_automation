package com.vivocontrol.pages.ios;

import com.vivocontrol.base.DriverManager;
import com.vivocontrol.utils.WaitUtil;
import io.appium.java_client.AppiumBy;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * GoogleAccountChooserPage — iOS
 *
 * Page object for Google's native sign-in screen (accounts.google.com), reached by
 * tapping "Continue with Google" on the WorkOS sign-in page. Which variant of that
 * screen appears depends on whether a Google account is already signed in on the
 * device: signed-in shows "Choose an account" with an account list; signed-out shows
 * a "Sign in" / "Email or phone" text field instead. Both variants render "to continue
 * to WorkOS" — Google's own confirmation that the OAuth client_id resolved to the
 * correct relying party — so isDisplayed()/isWorkOsBrandingDisplayed() treat either
 * variant as valid without needing to select an account, enter an email, or complete
 * auth, which matters because completing auth currently trips a separate "user
 * doesn't exist" bug. We deliberately stop before account selection / email entry.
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
    private final By emailOrPhoneField   = AppiumBy.accessibilityId("Email or phone");
    private final By workOsBrandingText  = By.xpath(
            "//XCUIElementTypeButton[@name='WorkOS']");

    @Step("Check if Google sign-in screen (account chooser or email entry) is displayed")
    public boolean isDisplayed() {
        boolean displayed;
        try {
            DriverManager.getWait().until(ExpectedConditions.or(
                    ExpectedConditions.visibilityOfElementLocated(chooseAccountHeader),
                    ExpectedConditions.visibilityOfElementLocated(emailOrPhoneField)));
            displayed = true;
        } catch (Exception e) {
            log.debug("Google sign-in screen not displayed within wait", e);
            displayed = false;
        }
        log.info("Google sign-in screen displayed: {}", displayed);
        return displayed;
    }

    @Step("Check if the account chooser identifies WorkOS as the relying party")
    public boolean isWorkOsBrandingDisplayed() {
        boolean displayed;
        try {
            WaitUtil.waitForVisible(workOsBrandingText);
            displayed = true;
        } catch (Exception e) {
            log.debug("WorkOS branding not displayed within wait", e);
            displayed = false;
        }
        log.info("WorkOS branding displayed on account chooser: {}", displayed);
        return displayed;
    }
}
