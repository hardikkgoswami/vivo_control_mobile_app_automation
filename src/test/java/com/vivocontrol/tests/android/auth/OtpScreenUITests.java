package com.vivocontrol.tests.android.auth;

import com.vivocontrol.base.BaseTest;
import com.vivocontrol.base.DriverManager;
import com.vivocontrol.pages.android.HomePage;
import com.vivocontrol.pages.android.OtpVerificationPage;
import com.vivocontrol.pages.android.PhoneLoginPage;
import io.appium.java_client.android.AndroidDriver;
import io.qameta.allure.*;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

@Epic("Vivo Control Android")
@Feature("US-002 — OTP Verification")
public class OtpScreenUITests extends BaseTest {

    private OtpVerificationPage otpPage;
    private PhoneLoginPage loginPage;
    private HomePage homePage;

    private String capturedOtp = null;

    @BeforeMethod
    public void navigateToOtpScreen() {
        loginPage = new PhoneLoginPage();
        loginPage.enterPhoneNumber("9016813752");
        loginPage.tapSendCode();

        otpPage = new OtpVerificationPage();
        homePage = new HomePage();

        if (otpPage.isStagingOtpDialogDisplayed()) {
            String dialogText = otpPage.getStagingOtpDialogText();
            capturedOtp = dialogText.split(": ")[1].trim();
            log.info("Captured OTP from staging dialog: {}", capturedOtp);
            otpPage.dismissStagingOtpDialog();
        }
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 1,
          description = "TS-002-01: Correct OTP authenticates user and navigates to MainActivity")
    @Story("US-002 OTP Verification")
    @Severity(SeverityLevel.BLOCKER)
    @Description("Use OTP captured from staging dialog, enter it, tap Verify. App must navigate to home screen.")
    public void correctOtpNavigatesToHome() throws InterruptedException {
        log.info("Running TS-002-01");

        Assert.assertNotNull(capturedOtp,
                "OTP should have been captured from staging dialog in @BeforeMethod");

        log.info("Using captured OTP: {}", capturedOtp);

        otpPage.enterOtp(capturedOtp);

        Thread.sleep(5000);

        Assert.assertFalse(
                otpPage.isDisplayed(),
                "OTP screen should be dismissed after successful verification"
        );

        Assert.assertTrue(
                homePage.isDisplayed(),
                "App should navigate to Home screen (MainActivity) after successful OTP verification"
        );

        log.info("TS-002-01 passed — correct OTP accepted and navigated to home.");
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 2,
          description = "TS-002-02: Incorrect OTP shows error label and screen remains visible")
    @Story("US-002 OTP Verification")
    @Severity(SeverityLevel.CRITICAL)
    @Description("Enter an incorrect 6-digit OTP and tap Verify. Error label must appear.")
    public void incorrectOtpShowsErrorLabel() {
        log.info("Running TS-002-02");

        otpPage.enterOtp("000000");
        otpPage.tapVerify();

        Assert.assertTrue(
                otpPage.isErrorLabelDisplayed(),
                "Error label should be displayed after entering incorrect OTP"
        );

        String errorText = otpPage.getErrorLabelText();
        log.info("Error label text: {}", errorText);

        Assert.assertTrue(
                errorText.contains("Invalid code"),
                "Error label should contain 'Invalid code'. Got: " + errorText
        );

        Assert.assertTrue(
                otpPage.isDisplayed(),
                "OTP screen should remain visible after incorrect OTP entry"
        );
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 3,
          description = "TS-002-03: Resend button is disabled during the 60-second cooldown period")
    @Story("US-002 OTP Verification")
    @Severity(SeverityLevel.CRITICAL)
    @Description("Immediately after landing on OTP screen, the Resend button must be disabled.")
    public void resendButtonDisabledDuringCooldown() {
        log.info("Running TS-002-03");

        Assert.assertFalse(
                otpPage.isResendButtonEnabled(),
                "Resend button should be disabled immediately after OTP is sent"
        );

        log.info("Resend button text: {}", otpPage.getResendButtonText());
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 4,
          description = "TS-002-04: Resend button becomes enabled after 60-second cooldown")
    @Story("US-002 OTP Verification")
    @Severity(SeverityLevel.NORMAL)
    @Description("Wait 60 seconds after arriving on OTP screen. Resend button must become enabled and calling it sends a new OTP.")
    public void resendButtonEnabledAfter60Seconds() throws InterruptedException {
        log.info("Running TS-002-04");

        Assert.assertFalse(
                otpPage.isResendButtonEnabled(),
                "Resend button should be disabled initially"
        );

        log.info("Waiting 65 seconds for resend cooldown to expire...");
        Thread.sleep(65000);

        Assert.assertTrue(
                otpPage.isResendButtonEnabled(),
                "Resend button should be enabled after 60-second cooldown"
        );

        Assert.assertEquals(
                otpPage.getResendButtonText(),
                "Resend code",
                "Resend button text should change to 'Resend code' after cooldown"
        );

        log.info("Resend button text: {}", otpPage.getResendButtonText());

        otpPage.tapResend();

        Assert.assertTrue(
                otpPage.isStagingOtpDialogDisplayed(),
                "New staging OTP dialog should appear after tapping Resend"
        );

        String newDialogText = otpPage.getStagingOtpDialogText();
        log.info("New OTP dialog after resend: {}", newDialogText);

        Assert.assertTrue(
                newDialogText.startsWith("Staging OTP:"),
                "New OTP should be sent after tapping Resend. Got: " + newDialogText
        );

        otpPage.dismissStagingOtpDialog();

        log.info("TS-002-04 passed — resend button enabled after cooldown and new OTP sent.");
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 5,
          description = "TS-002-07: OTP input field auto-focuses on screen open")
    @Story("US-002 OTP Verification")
    @Severity(SeverityLevel.NORMAL)
    @Description("When the OTP screen opens, the OTP input field should receive focus automatically.")
    public void otpFieldAutoFocusesOnOpen() throws InterruptedException {
        log.info("Running TS-002-07");

        Thread.sleep(3000);

        Assert.assertTrue(
                otpPage.isOtpInputFocused(),
                "OTP input field should be focused when OTP screen opens"
        );
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 6,
          description = "TS-002-08: Tapping outside OTP input dismisses focus")
    @Story("US-002 OTP Verification")
    @Severity(SeverityLevel.MINOR)
    @Description("Tap the OTP input to confirm focus, then tap outside. Field should lose focus.")
    public void tapOutsideDismissesKeyboard() throws InterruptedException {
        log.info("Running TS-002-08");

        Assert.assertTrue(
                otpPage.isOtpInputFocused(),
                "OTP field should be focused initially"
        );

        otpPage.tapOutsideInput();
        Thread.sleep(3000);

        Assert.assertFalse(
                otpPage.isOtpInputFocused(),
                "OTP field should lose focus after tapping outside"
        );
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 7,
          description = "TS-002-09: Verify button remains disabled for OTP shorter than 6 digits")
    @Story("US-002 OTP Verification")
    @Severity(SeverityLevel.CRITICAL)
    @Description("Enter fewer than 6 digits. Verify button should remain disabled.")
    public void verifyButtonDisabledForPartialOtp() {
        log.info("Running TS-002-09");

        otpPage.enterPartialOtp(3);

        Assert.assertFalse(
                otpPage.isVerifyButtonEnabled(),
                "Verify button should remain disabled when fewer than 6 digits are entered"
        );
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 8,
          description = "TS-002-06: Network error is shown when device is offline during OTP verification")
    @Story("US-002 OTP Verification")
    @Severity(SeverityLevel.CRITICAL)
    @Description("Cut network via airplane mode, enter OTP and tap Verify. Error label must appear and OTP screen must remain visible.")
    public void networkErrorShownOnOtpVerification() throws InterruptedException {
        log.info("Running TS-002-06");

        AndroidDriver androidDriver = (AndroidDriver) DriverManager.getDriver();

        try {
            androidDriver.executeScript("mobile: shell", Map.of(
                    "command", "cmd",
                    "args", List.of("connectivity", "airplane-mode", "enable")
            ));
            log.info("Airplane mode enabled");

            Thread.sleep(2000);

            otpPage.enterOtp("123456");
            otpPage.tapVerify();

            Assert.assertTrue(
                    otpPage.isErrorLabelDisplayed(),
                    "Error label should be shown when network is unavailable"
            );

            String errorText = otpPage.getErrorLabelText();
            log.info("Network error label text: {}", errorText);

            Assert.assertTrue(
                    otpPage.isDisplayed(),
                    "OTP screen should remain visible after network error"
            );

            log.info("TS-002-06 passed — network error shown and OTP screen remains visible.");
        } finally {
            androidDriver.executeScript("mobile: shell", Map.of(
                    "command", "cmd",
                    "args", List.of("connectivity", "airplane-mode", "disable")
            ));
            log.info("Airplane mode disabled");
        }
    }
}
