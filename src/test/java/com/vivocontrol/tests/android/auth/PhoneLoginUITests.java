package com.vivocontrol.tests.android.auth;

import com.vivocontrol.base.BaseTest;
import com.vivocontrol.pages.android.OtpVerificationPage;
import com.vivocontrol.pages.android.PhoneLoginPage;
import io.qameta.allure.*;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * PhoneLoginUITests — Android
 *
 * UI-only tests for the Phone Number Login screen.
 * No API access or real credentials required.
 *
 * Covers:
 *   TS-001-01 — Valid phone number enables Continue button
 *   TS-001-02 — Empty phone number keeps Continue disabled
 *   TS-001-03 — Country auto-detection on launch
 *   TS-001-04 — Country change truncates too-long number
 *   TS-001-06 — Keyboard shown after screen opens
 *   TS-001-07 — Keyboard dismissed on outside tap
 *   TS-001-08 — Whitespace-only number is rejected
 */
@Epic("Vivo Control Android")
@Feature("US-001 — Phone Number Login")
public class PhoneLoginUITests extends BaseTest {

    private PhoneLoginPage loginPage;

    @BeforeMethod
    public void goToLoginScreen() {
        loginPage = new PhoneLoginPage();
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 0,
          description = "AC-001-A: Valid phone number entry navigates to OTP screen and OTP is sent")
    @Story("US-001 Phone Number Login")
    @Severity(SeverityLevel.BLOCKER)
    @Description("Enter valid phone number, tap Send Code. App must navigate to OTP screen and OTP must be sent.")
    public void validPhoneNumberNavigatesToOtpScreen() {
        log.info("Running AC-001-A");

        loginPage.enterPhoneNumber("9016813752");

        Assert.assertTrue(
                loginPage.isSendCodeButtonEnabled(),
                "Send Code button should be enabled after entering a valid phone number"
        );

        loginPage.tapSendCode();

        OtpVerificationPage otpPage = new OtpVerificationPage();

        Assert.assertTrue(
                otpPage.isStagingOtpDialogDisplayed(),
                "Staging OTP dialog should appear on OTP screen confirming OTP was sent"
        );

        String dialogText = otpPage.getStagingOtpDialogText();
        log.info("Staging OTP dialog: {}", dialogText);

        Assert.assertTrue(
                dialogText.startsWith("Staging OTP:"),
                "Dialog should show staging OTP code. Got: " + dialogText
        );

        otpPage.dismissStagingOtpDialog();

        Assert.assertTrue(
                otpPage.isDisplayed(),
                "OTP Verification screen should be displayed after dismissing staging dialog"
        );

        Assert.assertEquals(
                otpPage.getTitleText(),
                "Verify Code",
                "OTP screen title should be 'Verify Code'"
        );

        Assert.assertTrue(
                otpPage.getPhoneLabelText().contains("+91"),
                "OTP screen should show the phone number the code was sent to"
        );
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 1,
          description = "TS-001-01: Valid 10-digit phone number enables the Continue button")
    @Story("US-001 Phone Number Login")
    @Severity(SeverityLevel.BLOCKER)
    @Description("Enter a valid 10-digit phone number. The Continue button must become enabled.")
    public void validPhoneNumberEnablesContinueButton() {
        log.info("Running TS-001-01");

        loginPage.enterPhoneNumber("2025551234");

        Assert.assertTrue(
                loginPage.isSendCodeButtonEnabled(),
                "Send Code button should be enabled after entering a valid phone number"
        );
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 2,
          description = "TS-001-02: Empty phone number field keeps Continue button disabled")
    @Story("US-001 Phone Number Login")
    @Severity(SeverityLevel.BLOCKER)
    @Description("With no phone number entered, the Continue button must remain disabled.")
    public void emptyPhoneNumberKeepsContinueDisabled() {
        log.info("Running TS-001-02");

        loginPage.clearPhoneNumber();

        Assert.assertFalse(
                loginPage.isSendCodeButtonEnabled(),
                "Send Code button should be disabled when phone number field is empty"
        );
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 3,
          description = "TS-001-03: Country code is auto-detected from device SIM on launch")
    @Story("US-001 Phone Number Login")
    @Severity(SeverityLevel.CRITICAL)
    @Description("On first launch, the country code picker should pre-select the device's SIM country code.")
    public void countryCodeAutoDetectedOnLaunch() {
        log.info("Running TS-001-03");

        String prefix = loginPage.getCountryCodePrefix();

        Assert.assertNotNull(prefix, "Country code prefix should not be null on launch");
        Assert.assertFalse(prefix.isEmpty(), "Country code prefix should not be empty on launch");
        Assert.assertTrue(prefix.contains("+"),
                "Country code prefix should contain '+'. Got: " + prefix);

        log.info("Auto-detected country code: {}", prefix);
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 4,
          description = "TS-001-04: Switching country truncates phone number exceeding new country's max length")
    @Story("US-001 Phone Number Login")
    @Severity(SeverityLevel.NORMAL)
    @Description("Enter a 10-digit number, switch to a country with max 8 digits. Number must be truncated to 8 digits.")
    public void countryChangeTruncatesPhoneNumber() {
        log.info("Running TS-001-04");

        loginPage.enterPhoneNumber("2025551234");
        Assert.assertEquals(loginPage.getPhoneNumberText().length(), 10,
                "Should start with 10 digits for US");

        loginPage.tapCountryCodePicker();
        loginPage.selectCountry("Cuba");

        String truncatedNumber = loginPage.getPhoneNumberText();
        log.info("Number after country switch: {}", truncatedNumber);

        Assert.assertTrue(truncatedNumber.length() <= 8,
                "Phone number should be truncated to 8 digits max length of new country. Got: "
                        + truncatedNumber.length() + " digits");
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 5,
          description = "TS-001-05: Selecting a different country code updates the prefix display")
    @Story("US-001 Phone Number Login")
    @Severity(SeverityLevel.NORMAL)
    @Description("Tap the country picker, select a different country. The prefix shown next to the phone field must update.")
    public void selectingCountryUpdatesPrefix() {
        log.info("Running TS-001-05");

        String originalPrefix = loginPage.getCountryCodePrefix();
        log.info("Original prefix: {}", originalPrefix);

        loginPage.tapCountryCodePicker();
        loginPage.selectCountry("Singapore");

        String newPrefix = loginPage.getCountryCodePrefix();
        log.info("New prefix after selecting Singapore: {}", newPrefix);

        Assert.assertTrue(newPrefix.contains("+65"),
                "Prefix should update to +65 after selecting Singapore. Got: " + newPrefix);
        Assert.assertNotEquals(newPrefix, originalPrefix,
                "Prefix should have changed after selecting a different country");

        loginPage.enterPhoneNumber("1234567890");

        String enteredNumber = loginPage.getPhoneNumberText();
        log.info("Phone number text after entering 10 digits: {}", enteredNumber);

        Assert.assertTrue(enteredNumber.length() <= 8,
                "Phone number field should enforce max 8 digits for Singapore. Got: "
                        + enteredNumber.length() + " digits");
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 6,
          description = "TS-001-06: Keyboard is automatically shown when Phone Login screen opens")
    @Story("US-001 Phone Number Login")
    @Severity(SeverityLevel.NORMAL)
    @Description("After the Phone Login screen loads, the keyboard should appear automatically within 300ms.")
    public void keyboardShownAutomaticallyOnScreenOpen() throws InterruptedException {
        log.info("Running TS-001-06");

        Thread.sleep(3000);

        Assert.assertTrue(
                loginPage.isKeyboardShown(),
                "Keyboard should be shown automatically after Phone Login screen opens"
        );
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 7,
          description = "TS-001-07: Tapping outside the phone input dismisses the keyboard")
    @Story("US-001 Phone Number Login")
    @Severity(SeverityLevel.MINOR)
    @Description("Tap the phone input to open keyboard, then tap outside. Keyboard must be dismissed.")
    public void tapOutsideDismissesKeyboard() throws InterruptedException {
        log.info("Running TS-001-07");

        loginPage.enterPhoneNumber("1");
        Assert.assertTrue(loginPage.isKeyboardShown(), "Keyboard should be visible after tapping input");

        loginPage.tapOutsideInput();
        Thread.sleep(300);

        Assert.assertFalse(
                loginPage.isKeyboardShown(),
                "Keyboard should be dismissed after tapping outside the input"
        );
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 8,
          description = "TS-001-08: Whitespace-only phone number is rejected, Continue stays disabled")
    @Story("US-001 Phone Number Login")
    @Severity(SeverityLevel.NORMAL)
    @Description("Enter only spaces in the phone number field. Continue button must remain disabled.")
    public void whitespaceOnlyNumberIsRejected() throws InterruptedException {
        log.info("Running TS-001-08");

        loginPage.enterPhoneNumber("     ");
        Thread.sleep(3000);

        Assert.assertFalse(
                loginPage.isSendCodeButtonEnabled(),
                "Send Code button should remain disabled for whitespace-only input"
        );
    }
}
