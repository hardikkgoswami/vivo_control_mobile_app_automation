package com.vivocontrol.pages.android;

import com.vivocontrol.base.DriverManager;
import com.vivocontrol.utils.WaitUtil;
import io.appium.java_client.android.AndroidDriver;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;

/**
 * PhoneLoginPage — Android
 *
 * Page Object for the Phone Number Login screen.
 * Locators verified against live app XML from Appium Inspector.
 */
public class PhoneLoginPage {

    private static final Logger log = LoggerFactory.getLogger(PhoneLoginPage.class);
    private final AndroidDriver driver;

    // ── Locators — verified from Appium Inspector ────────────────────────────
    private final By phoneInputField      = By.id("com.vivotenant:id/phoneTextField");
    private final By sendCodeButton       = By.id("com.vivotenant:id/sendCodeButton");
    private final By countryCodePicker    = By.id("com.vivotenant:id/rlClickConsumer");
    private final By countryCodePrefix    = By.id("com.vivotenant:id/textView_selectedCountry");
    private final By emailLoginButton     = By.id("com.vivotenant:id/emailLoginButton");
    private final By validationError      = By.xpath("//android.widget.TextView[@text='Please enter your phone number.']");
    private final By countrySearchField   = By.id("com.vivotenant:id/editText_search");

    public PhoneLoginPage() {
        this.driver = (AndroidDriver) DriverManager.getDriver();
    }

    // ── Actions ──────────────────────────────────────────────────────────────

    @Step("Enter phone number: {phoneNumber}")
    public PhoneLoginPage enterPhoneNumber(String phoneNumber) {
        log.info("Entering phone number: {}", phoneNumber);
        WebElement field = WaitUtil.waitForVisible(phoneInputField);
        field.clear();
        field.sendKeys(phoneNumber);
        return this;
    }

    @Step("Tap Send Code button")
    public OtpVerificationPage tapSendCode() {
        log.info("Tapping Send Code button");
        WaitUtil.waitForClickable(sendCodeButton).click();
        return new OtpVerificationPage();
    }

    @Step("Tap country code picker")
    public PhoneLoginPage tapCountryCodePicker() {
        log.info("Tapping country code picker");
        WaitUtil.waitForClickable(countryCodePicker).click();
        return this;
    }

    @Step("Search and select country: {countryName}")
    public PhoneLoginPage selectCountry(String countryName) {
        log.info("Searching for country: {}", countryName);
        WaitUtil.waitForVisible(countrySearchField).sendKeys(countryName);
        driver.findElement(By.xpath(
                "//android.widget.TextView[contains(@text, '" + countryName + "')]")).click();
        return this;
    }

    @Step("Clear phone number field")
    public PhoneLoginPage clearPhoneNumber() {
        WaitUtil.waitForVisible(phoneInputField).clear();
        return this;
    }

    @Step("Tap Sign in with email button")
    public PhoneLoginPage tapEmailLogin() {
        log.info("Tapping Sign in with email button");
        WaitUtil.waitForClickable(emailLoginButton).click();
        return this;
    }

    // ── Assertions / Getters ─────────────────────────────────────────────────

    @Step("Check if Send Code button is enabled")
    public boolean isSendCodeButtonEnabled() {
        return WaitUtil.waitForVisible(sendCodeButton).isEnabled();
    }

    @Step("Get current country code prefix text")
    public String getCountryCodePrefix() {
        return WaitUtil.waitForVisible(countryCodePrefix).getText().trim();
    }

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

    @Step("Get phone number field text")
    public String getPhoneNumberText() {
        return WaitUtil.waitForVisible(phoneInputField).getText();
    }

    @Step("Check if keyboard is visible")
    public boolean isKeyboardShown() {
        return driver.isKeyboardShown();
    }

    @Step("Tap outside the phone input to dismiss keyboard")
    public PhoneLoginPage tapOutsideInput() {
        driver.findElement(By.id("com.vivotenant:id/logoImageView")).click();
        return this;
    }

    @Step("Get validation error message text")
    public String getValidationErrorText() {
        return WaitUtil.waitForVisible(validationError).getText();
    }
}
