package com.vivocontrol.pages.ios;

import com.vivocontrol.base.DriverManager;
import com.vivocontrol.utils.WaitUtil;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.ios.IOSDriver;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PhoneLoginOtpPage {

    private static final Logger log = LoggerFactory.getLogger(PhoneLoginOtpPage.class);
    private final IOSDriver driver;

    // Locators verified against live iOS XML source
    private final By titleLabel     = AppiumBy.accessibilityId("Verify Code");
    private final By phoneLabel     = By.xpath("//XCUIElementTypeStaticText[contains(@name, 'Enter the code sent')]");
    private final By otpFirstField  = By.xpath("(//XCUIElementTypeTextField)[1]");
    private final By otpAllFields   = By.xpath("//XCUIElementTypeTextField");
    private final By resendButton   = By.xpath("//XCUIElementTypeButton[contains(@name, 'Resend')]");
    private final By verifyButton   = AppiumBy.accessibilityId("Verify");
    private final By backButton     = By.xpath("//XCUIElementTypeNavigationBar//XCUIElementTypeButton[@name='Left']");
    private final By errorLabel     = By.xpath("//XCUIElementTypeStaticText[contains(@name,'No active verification') or contains(@name,'Invalid phone number or code')]");
    private final By stagingOtpAlert = By.xpath("//XCUIElementTypeAlert");
    private final By stagingOtpText  = By.xpath("//XCUIElementTypeAlert//XCUIElementTypeStaticText[1]");
    private final By stagingOtpOkBtn = By.xpath("//XCUIElementTypeAlert//XCUIElementTypeButton[@name='Okay']");

    public PhoneLoginOtpPage() {
        this.driver = (IOSDriver) DriverManager.getDriver();
    }

    // Actions

    @Step("Enter OTP: {otp}")
    public void enterOtp(String otp) {
        log.info("Entering OTP digits into 6-field input");
        List<WebElement> fields = driver.findElements(otpAllFields);
        if (fields.size() >= 6) {
            for (int i = 0; i < otp.length() && i < fields.size(); i++) {
                fields.get(i).click();
                fields.get(i).sendKeys(String.valueOf(otp.charAt(i)));
            }
        } else {
            WaitUtil.waitForVisible(otpFirstField).sendKeys(otp);
        }
    }

    @Step("Enter single digit: {digit}")
    public void enterSingleDigit(String digit) {
        WaitUtil.waitForVisible(otpFirstField).sendKeys(digit);
    }

    @Step("Enter partial OTP with {digits} digits")
    public void enterPartialOtp(int digits) {
        WaitUtil.waitForVisible(otpFirstField).sendKeys("1".repeat(digits));
    }

    @Step("Tap Verify button")
    public void tapVerify() {
        log.info("Tapping Verify button");
        WaitUtil.waitForVisible(verifyButton).click();
    }

    @Step("Tap Resend button")
    public void tapResend() {
        log.info("Tapping Resend button");
        WaitUtil.waitForClickable(resendButton).click();
    }

    @Step("Tap back button")
    public void tapBack() {
        WaitUtil.waitForClickable(backButton).click();
    }

    @Step("Read OTP from staging alert and dismiss")
    public String readAndDismissStagingOtp() {
        String alertText = WaitUtil.waitForVisible(stagingOtpText).getText();
        String otp = alertText.replaceAll("[^0-9]", "");
        log.info("Staging OTP from alert: {}", otp);
        WaitUtil.waitForClickable(stagingOtpOkBtn).click();
        return otp;
    }

    @Step("Dismiss staging OTP alert")
    public void dismissStagingOtpAlert() {
        WaitUtil.waitForClickable(stagingOtpOkBtn).click();
    }

    // State / Assertions

    @Step("Check if OTP screen is displayed")
    public boolean isDisplayed() {
        return WaitUtil.isElementPresent(titleLabel);
    }

    // US-014 (TS-014-05) — language-agnostic: the 6-field OTP input exists regardless
    // of which language the screen renders in, unlike isDisplayed() above (which
    // matches the literal English "Verify Code" accessibility id). Used to confirm
    // the OTP screen was actually reached at all, independent of the English-vs-
    // Spanish check TS-014-05 performs separately via isDisplayed().
    @Step("Check if OTP input fields are present (language-agnostic)")
    public boolean isOtpInputPresent() {
        boolean present = !driver.findElements(otpAllFields).isEmpty();
        log.info("OTP input fields present: {}", present);
        return present;
    }

    @Step("Get screen title text")
    public String getTitleText() {
        return WaitUtil.waitForVisible(titleLabel).getText();
    }

    @Step("Get phone label text")
    public String getPhoneLabelText() {
        return WaitUtil.waitForVisible(phoneLabel).getText();
    }

    @Step("Check if staging OTP alert is displayed")
    public boolean isStagingOtpAlertDisplayed() {
        return WaitUtil.isElementPresent(stagingOtpAlert);
    }

    @Step("Get staging OTP text from alert")
    public String getStagingOtpAlertText() {
        return WaitUtil.waitForVisible(stagingOtpText).getText();
    }

    @Step("Get current OTP field value")
    public String getOtpInputText() {
        List<WebElement> fields = driver.findElements(otpAllFields);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.size(); i++) {
            String val = fields.get(i).getAttribute("value");
            if (val != null) {
                sb.append(val);
            }
        }
        return sb.toString();
    }

    @Step("Check if OTP input is empty")
    public boolean isOtpInputEmpty() {
        return getOtpInputText().isEmpty();
    }

    @Step("Check if Verify button is enabled")
    public boolean isVerifyButtonEnabled() {
        return WaitUtil.waitForVisible(verifyButton).isEnabled();
    }

    @Step("Check if Resend button is enabled")
    public boolean isResendButtonEnabled() {
        return WaitUtil.waitForVisible(resendButton).isEnabled();
    }

    @Step("Get Resend button text")
    public String getResendButtonText() {
        return WaitUtil.waitForVisible(resendButton).getText();
    }

    @Step("Check if error label is displayed")
    public boolean isErrorLabelDisplayed() {
        return WaitUtil.isElementPresent(errorLabel);
    }

    @Step("Get error label text")
    public String getErrorLabelText() {
        return WaitUtil.waitForVisible(errorLabel).getText();
    }

    @Step("Check if OTP input field is focused")
    public boolean isOtpInputFocused() {
        return "true".equals(WaitUtil.waitForVisible(otpFirstField).getAttribute("focused"));
    }

    @Step("Check if keyboard is visible")
    public boolean isKeyboardShown() {
        return driver.isKeyboardShown();
    }
}
