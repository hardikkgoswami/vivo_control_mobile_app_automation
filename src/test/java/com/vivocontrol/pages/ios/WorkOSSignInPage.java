package com.vivocontrol.pages.ios;

import com.vivocontrol.utils.WaitUtil;
import io.appium.java_client.AppiumBy;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WorkOSSignInPage — iOS
 *
 * Page object for the WorkOS AuthKit sign-in page content itself (the DOM rendered
 * inside the in-app browser's WebView — see WorkOSSafariPage for the browser chrome
 * around it). Confirmed via live Appium Inspector XML: the WebView's DOM is exposed
 * as native XCUIElement nodes (Email field, links, etc.) directly — no webview/
 * chromedriver context switch is needed to interact with it.
 */
public class WorkOSSignInPage {

    private static final Logger log = LoggerFactory.getLogger(WorkOSSignInPage.class);

    private final By emailField              = AppiumBy.accessibilityId("Email");
    private final By continueWithEmailButton = AppiumBy.accessibilityId("Continue with email");
    private final By continueWithGoogleLink  = AppiumBy.accessibilityId("Continue with Google");
    private final By continueWithMicrosoftLink = AppiumBy.accessibilityId("Continue with Microsoft");

    @Step("Check if WorkOS sign-in page is displayed")
    public boolean isDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(continueWithGoogleLink) || WaitUtil.isElementPresent(emailField);
        log.info("WorkOS sign-in page displayed: {}", displayed);
        return displayed;
    }

    @Step("Tap 'Continue with Google'")
    public void tapContinueWithGoogle() {
        log.info("Tapping 'Continue with Google'");
        WaitUtil.waitForClickable(continueWithGoogleLink).click();
    }

    @Step("Tap 'Continue with Microsoft'")
    public void tapContinueWithMicrosoft() {
        log.info("Tapping 'Continue with Microsoft'");
        WaitUtil.waitForClickable(continueWithMicrosoftLink).click();
    }

    @Step("Enter email: {email}")
    public void enterEmail(String email) {
        log.info("Entering email: {}", email);
        WaitUtil.waitForVisible(emailField).sendKeys(email);
    }

    @Step("Tap 'Continue with email'")
    public void tapContinueWithEmail() {
        log.info("Tapping 'Continue with email'");
        WaitUtil.waitForClickable(continueWithEmailButton).click();
    }
}
