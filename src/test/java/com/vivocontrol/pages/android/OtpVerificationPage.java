package com.vivocontrol.pages.android;

import com.vivocontrol.base.DriverManager;
import com.vivocontrol.utils.WaitUtil;
import io.appium.java_client.android.AndroidDriver;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * OtpVerificationPage — Android
 *
 * Page Object for the OTP Verification screen.
 * Locators verified against live app XML from Appium Inspector.
 */
public class OtpVerificationPage {

    private static final Logger log = LoggerFactory.getLogger(OtpVerificationPage.class);
    private final AndroidDriver driver;

    // ── Locators — verified from Appium Inspector ────────────────────────────
    private final By titleLabel            = By.id("com.vivotenant:id/titleLabel");
    private final By phoneLabel            = By.id("com.vivotenant:id/phoneLabel");
    private final By otpInputField         = By.id("com.vivotenant:id/otpView");
    private final By resendButton          = By.id("com.vivotenant:id/resendButton");
    private final By verifyButton          = By.id("com.vivotenant:id/verifyButton");
    private final By backButton            = By.id("com.vivotenant:id/backButton");
    private final By errorLabel            = By.id("com.vivotenant:id/errorLabel");
    private final By stagingOtpDialogTitle = By.id("com.vivotenant:id/alertTitle");
    private final By stagingOtpDialogOkBtn = By.id("android:id/button1");

    public OtpVerificationPage() {
        this.driver = (AndroidDriver) DriverManager.getDriver();
    }

    // ── Actions ──────────────────────────────────────────────────────────────

    @Step("Enter OTP: {otp}")
    public OtpVerificationPage enterOtp(String otp) {
        log.info("Entering OTP");
        WaitUtil.waitForVisible(otpInputField).clear();
        WaitUtil.waitForVisible(otpInputField).sendKeys(otp);
        return this;
    }

    @Step("Enter partial OTP with {digits} digits")
    public OtpVerificationPage enterPartialOtp(int digits) {
        String partialOtp = "1".repeat(digits);
        log.info("Entering partial OTP of {} digits", digits);
        WaitUtil.waitForVisible(otpInputField).sendKeys(partialOtp);
        return this;
    }

    @Step("Tap Verify button")
    public OtpVerificationPage tapVerify() {
        log.info("Tapping Verify button");
        WaitUtil.waitForVisible(verifyButton).click();
        return this;
    }

    @Step("Tap Resend button")
    public OtpVerificationPage tapResend() {
        log.info("Tapping Resend button");
        WaitUtil.waitForClickable(resendButton).click();
        return this;
    }

    @Step("Tap back button")
    public void tapBack() {
        WaitUtil.waitForClickable(backButton).click();
    }

    @Step("Tap outside OTP input to dismiss keyboard")
    public OtpVerificationPage tapOutsideInput() {
        driver.findElement(By.id("com.vivotenant:id/main")).click();
        return this;
    }

    // ── Assertions / Getters ─────────────────────────────────────────────────

    @Step("Check if OTP screen is displayed")
    public boolean isDisplayed() {
        return WaitUtil.isElementPresent(titleLabel);
    }

    @Step("Get screen title text")
    public String getTitleText() {
        return WaitUtil.waitForVisible(titleLabel).getText();
    }

    @Step("Get phone label text")
    public String getPhoneLabelText() {
        return WaitUtil.waitForVisible(phoneLabel).getText();
    }

    @Step("Check if staging OTP dialog is displayed")
    public boolean isStagingOtpDialogDisplayed() {
        return WaitUtil.isElementPresent(stagingOtpDialogTitle);
    }

    @Step("Get staging OTP from dialog title")
    public String getStagingOtpDialogText() {
        return WaitUtil.waitForVisible(stagingOtpDialogTitle).getText();
    }

    @Step("Dismiss staging OTP dialog")
    public void dismissStagingOtpDialog() {
        WaitUtil.waitForClickable(stagingOtpDialogOkBtn).click();
    }

    @Step("Check if error label is displayed")
    public boolean isErrorLabelDisplayed() {
        return WaitUtil.isElementPresent(errorLabel);
    }

    @Step("Get error label text")
    public String getErrorLabelText() {
        return WaitUtil.waitForVisible(errorLabel).getText();
    }

    @Step("Check if Resend button is enabled")
    public boolean isResendButtonEnabled() {
        return WaitUtil.waitForVisible(resendButton).isEnabled();
    }

    @Step("Get Resend button text")
    public String getResendButtonText() {
        return WaitUtil.waitForVisible(resendButton).getText();
    }

    @Step("Check if Verify button is enabled")
    public boolean isVerifyButtonEnabled() {
        return WaitUtil.waitForVisible(verifyButton).isEnabled();
    }

    @Step("Check if OTP input is empty")
    public boolean isOtpInputEmpty() {
        return WaitUtil.waitForVisible(otpInputField).getText().isEmpty();
    }

    @Step("Check if keyboard is visible")
    public boolean isKeyboardShown() {
        return driver.isKeyboardShown();
    }

    @Step("Check if OTP input field is focused")
    public boolean isOtpInputFocused() {
        return "true".equals(
                WaitUtil.waitForVisible(otpInputField).getAttribute("focused")
        );
    }
}
