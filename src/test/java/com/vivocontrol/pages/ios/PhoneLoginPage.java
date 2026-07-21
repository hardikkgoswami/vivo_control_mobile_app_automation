package com.vivocontrol.pages.ios;

import com.vivocontrol.base.DriverManager;
import com.vivocontrol.utils.WaitUtil;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.ios.IOSDriver;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;

/**
 * PhoneLoginPage — iOS
 *
 * Page object for the Phone Number Login screen.
 * All accessibility IDs are placeholders — verify each one in Appium Inspector
 * against the live iOS app before running tests.
 */
public class PhoneLoginPage {

    private static final Logger log = LoggerFactory.getLogger(PhoneLoginPage.class);
    private final IOSDriver driver;

    // Locators verified against live iOS XML source (Appium Inspector)
    private final By phoneInputField    = By.xpath("//XCUIElementTypeTextField");
    private final By sendCodeButton     = AppiumBy.accessibilityId("Send Code");
    private final By countryCodePicker  = By.xpath("//XCUIElementTypeButton[contains(@name, '+')]");
    private final By countryCodePrefix  = By.xpath("//XCUIElementTypeButton[contains(@name, '+')]");
    private final By countrySearchField = By.xpath("//XCUIElementTypeSearchField");
    private final By validationError    = By.xpath(
            "//XCUIElementTypeStaticText[@name='Please enter your phone number.']");
    private final By emailLoginButton   = AppiumBy.accessibilityId("Sign in with email");

    public PhoneLoginPage() {
        this.driver = (IOSDriver) DriverManager.getDriver();
    }

    // ── Actions ──────────────────────────────────────────────────────────────

    @Step("Enter phone number: {phoneNumber}")
    public void enterPhoneNumber(String phoneNumber) {
        log.info("Entering phone number: {}", phoneNumber);
        WebElement field = WaitUtil.waitForVisible(phoneInputField);
        field.clear();
        field.sendKeys(phoneNumber);
    }

    @Step("Tap Send Code button")
    public void tapSendCode() {
        log.info("Tapping Send Code button");
        WaitUtil.waitForClickable(sendCodeButton).click();
    }

    @Step("Tap Sign in with email button")
    public void tapEmailLogin() {
        log.info("Tapping Sign in with email button");
        WaitUtil.waitForClickable(emailLoginButton).click();
    }

    @Step("Tap country code picker")
    public void tapCountryCodePicker() {
        log.info("Tapping country code picker");
        WaitUtil.waitForClickable(countryCodePicker).click();
    }

    @Step("Search and select country: {countryName}")
    public void selectCountry(String countryName) {
        log.info("Searching for country: {}", countryName);
        WaitUtil.waitForVisible(countrySearchField).sendKeys(countryName);
        driver.findElement(By.xpath(
                "//XCUIElementTypeStaticText[contains(@name, '" + countryName + "')]")).click();
    }

    // ── Assertions / State ───────────────────────────────────────────────────

    @Step("Check if Phone Login screen is displayed")
    public boolean isDisplayed() {
        try {
            WaitUtil.waitForVisible(phoneInputField);
            return true;
        } catch (Exception e) {
            log.warn("Phone Login screen not visible: {}", e.getMessage());
            return false;
        }
    }

    public boolean isDisplayed(int timeoutSeconds) {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(timeoutSeconds))
                    .until(ExpectedConditions.visibilityOfElementLocated(phoneInputField));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Step("Check if Send Code button is enabled")
    public boolean isSendCodeButtonEnabled() {
        return WaitUtil.waitForVisible(sendCodeButton).isEnabled();
    }

    @Step("Get current country code prefix text")
    public String getCountryCodePrefix() {
        return WaitUtil.waitForVisible(countryCodePrefix).getText().trim();
    }

    @Step("Get phone number field value")
    public String getPhoneNumberText() {
        WebElement field = WaitUtil.waitForVisible(phoneInputField);
        String val = field.getAttribute("value");
        return val != null ? val : "";
    }

    @Step("Check if keyboard is visible")
    public boolean isKeyboardShown() {
        return driver.isKeyboardShown();
    }

    @Step("Get validation error message text")
    public String getValidationErrorText() {
        return WaitUtil.waitForVisible(validationError).getText();
    }
}
