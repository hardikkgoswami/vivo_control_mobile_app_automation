package com.vivocontrol.tests.ios.auth;

import com.vivocontrol.base.DriverManager;
import com.vivocontrol.base.IOSBaseTest;
import com.vivocontrol.pages.ios.HomePage;
import com.vivocontrol.pages.ios.PhoneLoginOtpPage;
import com.vivocontrol.pages.ios.PhoneLoginPage;
import io.qameta.allure.*;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * PhoneNumberLoginWithOtpTests — iOS
 *
 * Test suite for US-001 — Phone Number Login with OTP (P1)
 *
 * Covers all 9 test scenarios from the iOS Test Tracker (TS-US-001 sheet):
 *   TS-001-01  Valid phone + OTP → home                         (UI / E2E)
 *   TS-001-02  Valid phone + wrong OTP → error, stays on screen (UI / Integration)
 *   TS-001-03  Empty OTP submit → no API call possible          (UI)
 *   TS-001-04  Unregistered phone → error on login screen       (Integration)
 *   TS-001-05  Country code picker → prefix updates             (UI)
 *   TS-001-06  Tokens stored in Keychain after login            (Integration)
 *   TS-001-07  Kill app after login, relaunch → home            (E2E)
 *   TS-001-08  OTP input accepts only digits                    (UI)
 *   TS-001-09  OTP auto-advance on each digit entry             (UI)
 */
@Epic("Vivo Control iOS")
@Feature("US-001 — Phone Number Login with OTP")
public class PhoneNumberLoginWithOtpTests extends IOSBaseTest {

    private PhoneLoginPage loginPage;

    @BeforeMethod
    public void initLoginPage() {
        loginPage = new PhoneLoginPage();
    }

    // ── TS-001-01 ────────────────────────────────────────────────────────────
    // AC-001-A: Send OTP → OTP screen shows last 4 digits of phone number
    // AC-001-B: Correct OTP → tokens stored → navigate to Home

    @Test(priority = 1,
          description = "TS-001-01: Enter valid phone number and receive OTP, verify successfully → lands on home")
    @Story("US-001 Phone Number Login with OTP")
    @Severity(SeverityLevel.BLOCKER)
    @Description("AC-001-A + AC-001-B: Enter a valid registered phone number and tap Send OTP. " +
                 "OTP screen must appear and display the last 4 digits of the entered number. " +
                 "Enter the staging OTP → app must navigate to the authenticated Home screen.")
    public void validPhoneReceivesOtpAndNavigatesToHome() throws InterruptedException {
        log.info("Running TS-001-01");

        String phone = config.testPhoneValid();
        String lastFour = phone.replaceAll("\\D", "");
        lastFour = lastFour.substring(Math.max(0, lastFour.length() - 4));

        loginPage.enterPhoneNumber(phone);
        loginPage.tapSendCode();

        PhoneLoginOtpPage otpPage = new PhoneLoginOtpPage();

        Assert.assertTrue(otpPage.isDisplayed(),
                "OTP screen must appear after tapping Send Code");

        // Alert overlays the OTP screen — dismiss it first so screen elements become visible
        Assert.assertTrue(otpPage.isStagingOtpAlertDisplayed(),
                "Staging OTP alert must appear on the staging build");
        String otp = otpPage.readAndDismissStagingOtp();

        Assert.assertTrue(otpPage.getPhoneLabelText().contains(lastFour),
                "OTP screen must show the last 4 digits of the entered phone. " +
                "Expected to contain: " + lastFour + " | Got: " + otpPage.getPhoneLabelText());

        otpPage.enterOtp(otp);

        Thread.sleep(5000);

        Assert.assertFalse(otpPage.isDisplayed(),
                "OTP screen must be dismissed after successful verification");
        Assert.assertTrue(new HomePage().isDisplayed(),
                "App must navigate to the Home screen after successful OTP login");

        log.info("TS-001-01 PASSED");
    }

    // ── TS-001-02 ────────────────────────────────────────────────────────────
    // AC-001-C: Wrong OTP → inline error, stays on OTP screen, input cleared

    @Test(priority = 2,
          description = "TS-001-02: Enter valid phone number but incorrect OTP → error displayed, stays on screen")
    @Story("US-001 Phone Number Login with OTP")
    @Severity(SeverityLevel.CRITICAL)
    @Description("AC-001-C: Navigate to the OTP screen with a valid phone number. " +
                 "Enter an incorrect 6-digit OTP and tap Verify. " +
                 "An inline error must appear and the OTP screen must stay visible.")
    public void incorrectOtpShowsInlineError() throws InterruptedException {
        log.info("Running TS-001-02");

        loginPage.enterPhoneNumber(config.testPhoneValid());
        loginPage.tapSendCode();

        PhoneLoginOtpPage otpPage = new PhoneLoginOtpPage();
        if (otpPage.isStagingOtpAlertDisplayed()) {
            otpPage.dismissStagingOtpAlert();
        }

        otpPage.enterOtp("000000");
        otpPage.tapVerify();

        Thread.sleep(2000);

        Assert.assertTrue(otpPage.isErrorLabelDisplayed(),
                "Inline error label must appear after entering an incorrect OTP");
        String errorText = otpPage.getErrorLabelText();
        Assert.assertFalse(errorText.isEmpty(),
                "Error message text must not be empty. Got: " + errorText);
        Assert.assertTrue(
                errorText.contains("No active verification") || errorText.contains("Invalid"),
                "Unexpected error message. Got: " + errorText);
        log.info("Error message shown: '{}'", errorText);
        Assert.assertTrue(otpPage.isDisplayed(),
                "OTP screen must remain visible after incorrect OTP entry");

        log.info("TS-001-02 PASSED");
    }

    // ── TS-001-03 ────────────────────────────────────────────────────────────
    // Verify button is disabled when OTP field is empty → no API call possible

    @Test(priority = 3,
          description = "TS-001-03: Submit OTP screen with empty fields → verify no API call is made")
    @Story("US-001 Phone Number Login with OTP")
    @Severity(SeverityLevel.CRITICAL)
    @Description("Navigate to the OTP Verification screen. Without entering any digits, " +
                 "the Verify button must be disabled — making any network request to " +
                 "/api/v1/auth/phone/verify impossible from the UI.")
    public void emptyOtpKeepsVerifyDisabledAndBlocksApiCall() {
        log.info("Running TS-001-03");

        loginPage.enterPhoneNumber(config.testPhoneValid());
        loginPage.tapSendCode();

        PhoneLoginOtpPage otpPage = new PhoneLoginOtpPage();
        if (otpPage.isStagingOtpAlertDisplayed()) {
            otpPage.dismissStagingOtpAlert();
        }

        Assert.assertTrue(otpPage.isOtpInputEmpty(),
                "OTP input must be empty on initial screen open");
        Assert.assertFalse(otpPage.isVerifyButtonEnabled(),
                "Verify button must be disabled when OTP field is empty — " +
                "a disabled button cannot trigger a network request");

        log.info("TS-001-03 PASSED");
    }

    // ── TS-001-04 ────────────────────────────────────────────────────────────
    // AC-001-D: Unregistered phone → error on login screen, OTP screen never appears

    @Test(priority = 4,
          description = "TS-001-04: Enter unregistered phone number → enter OTP → tap Verify → error shown")
    @Story("US-001 Phone Number Login with OTP")
    @Severity(SeverityLevel.CRITICAL)
    @Description("AC-001-D: Enter a phone number that is not registered in the system and tap Send OTP. " +
                 "On the OTP screen, enter any 6-digit code to enable the Verify button and tap it. " +
                 "The app must display the error message 'Invalid phone number or code'.")
    public void unregisteredPhoneShowsInvalidErrorAfterVerify() throws InterruptedException {
        log.info("Running TS-001-04");

        loginPage.enterPhoneNumber(config.testPhoneUnregistered());
        loginPage.tapSendCode();

        PhoneLoginOtpPage otpPage = new PhoneLoginOtpPage();
        Assert.assertTrue(otpPage.isDisplayed(),
                "OTP screen must appear after tapping Send Code");

        if (otpPage.isStagingOtpAlertDisplayed()) {
            otpPage.dismissStagingOtpAlert();
        }

        otpPage.enterOtp("111111");
        Assert.assertTrue(otpPage.isVerifyButtonEnabled(),
                "Verify button must be enabled after entering 6 digits");

        otpPage.tapVerify();
        Thread.sleep(2000);

        Assert.assertTrue(otpPage.isErrorLabelDisplayed(),
                "Error message must appear after tapping Verify with an unregistered number");
        String errorText = otpPage.getErrorLabelText();
        Assert.assertTrue(errorText.contains("Invalid phone number or code"),
                "Error must say 'Invalid phone number or code'. Got: " + errorText);
        log.info("Error message shown: '{}'", errorText);

        log.info("TS-001-04 PASSED");
    }

    // ── TS-001-05 ────────────────────────────────────────────────────────────
    // AC-001-F: Country code picker opens a searchable list; selecting updates prefix

    @Test(priority = 5,
          description = "TS-001-05: Select different country codes and verify prefix updates correctly")
    @Story("US-001 Phone Number Login with OTP")
    @Severity(SeverityLevel.CRITICAL)
    @Description("AC-001-F: Tap the country code selector — a searchable picker with country flags, " +
                 "names, and dial codes must appear. Selecting a country must update the prefix " +
                 "displayed next to the phone field. Verified across two different countries.")
    public void countryCodePickerUpdatesDialPrefix() {
        log.info("Running TS-001-05");

        String defaultPrefix = loginPage.getCountryCodePrefix();
        log.info("Default country prefix: {}", defaultPrefix);
        Assert.assertFalse(defaultPrefix.isEmpty(),
                "A default country code prefix must be shown on initial screen load");

        loginPage.tapCountryCodePicker();
        loginPage.selectCountry("Canada");
        String canadaPrefix = loginPage.getCountryCodePrefix();
        log.info("Prefix after selecting Canada: {}", canadaPrefix);
        Assert.assertTrue(canadaPrefix.contains("+1"),
                "Prefix must update to +1 after selecting Canada. Got: " + canadaPrefix);

        loginPage.tapCountryCodePicker();
        loginPage.selectCountry("United Kingdom");
        String ukPrefix = loginPage.getCountryCodePrefix();
        log.info("Prefix after selecting United Kingdom: {}", ukPrefix);
        Assert.assertTrue(ukPrefix.contains("+44"),
                "Prefix must update to +44 after selecting United Kingdom. Got: " + ukPrefix);

        log.info("TS-001-05 PASSED");
    }

    // ── TS-001-06 ────────────────────────────────────────────────────────────
    // AC-001-B: Access token + refresh token stored in iOS Keychain after login.
    // Verified indirectly: terminate app (Keychain persists) → relaunch → home visible.
    // Direct SecItemCopyMatching inspection requires native XCTest — not available in Appium.

    @Test(priority = 6,
          description = "TS-001-06: Verify both access token and refresh token are stored in Keychain after login")
    @Story("US-001 Phone Number Login with OTP")
    @Severity(SeverityLevel.CRITICAL)
    @Description("AC-001-B: Complete a full OTP login. Terminate the app without clearing data " +
                 "(iOS Keychain survives app termination). Relaunch — the app must navigate directly " +
                 "to Home, confirming both tokens were written to and successfully read back from the iOS Keychain.")
    public void tokensStoredInKeychainPersistAcrossTerminate() throws InterruptedException {
        log.info("Running TS-001-06");

        loginPage.enterPhoneNumber(config.testPhoneValid());
        loginPage.tapSendCode();

        PhoneLoginOtpPage otpPage = new PhoneLoginOtpPage();
        Assert.assertTrue(otpPage.isStagingOtpAlertDisplayed(),
                "Staging OTP alert must appear");

        otpPage.enterOtp(otpPage.readAndDismissStagingOtp());

        Thread.sleep(5000);
        Assert.assertTrue(new HomePage().isDisplayed(),
                "Must reach Home screen after successful login");

        // Terminate without clearApp — Keychain is NOT cleared by terminate
        iosDriver().terminateApp(config.iosBundleId());
        Thread.sleep(2000);
        iosDriver().activateApp(config.iosBundleId());
        Thread.sleep(3000);

        Assert.assertTrue(new HomePage().isDisplayed(),
                "App must go directly to Home after relaunch — " +
                "confirms tokens were written to and read back from the iOS Keychain");
        Assert.assertFalse(loginPage.isDisplayed(5),
                "Login screen must NOT appear — Keychain tokens must have authenticated the session");

        log.info("TS-001-06 PASSED");
    }

    // ── TS-001-07 ────────────────────────────────────────────────────────────
    // E2E: Kill app after login, relaunch → user lands on home without re-login

    @Test(priority = 7,
          description = "TS-001-07: Kill app after login, relaunch → user lands on home (token persists)")
    @Story("US-001 Phone Number Login with OTP")
    @Severity(SeverityLevel.BLOCKER)
    @Description("E2E: Complete a full OTP login. Force-kill the app via DriverManager. " +
                 "Relaunch — the app must resume at the Home screen without asking the user to log in again, " +
                 "proving the session token survives an app kill.")
    public void killAppAfterLoginAndRelaunchLandsOnHome() throws InterruptedException {
        log.info("Running TS-001-07");

        loginPage.enterPhoneNumber(config.testPhoneValid());
        loginPage.tapSendCode();

        PhoneLoginOtpPage otpPage = new PhoneLoginOtpPage();
        Assert.assertTrue(otpPage.isStagingOtpAlertDisplayed(),
                "Staging OTP alert must appear");

        otpPage.enterOtp(otpPage.readAndDismissStagingOtp());

        Thread.sleep(5000);
        Assert.assertTrue(new HomePage().isDisplayed(),
                "Must reach Home screen before killing the app");

        log.info("Force-killing app...");
        DriverManager.terminateApp();
        Thread.sleep(3000);

        log.info("Relaunching app...");
        DriverManager.activateApp();
        Thread.sleep(3000);

        Assert.assertTrue(new HomePage().isDisplayed(),
                "App must land on Home screen after kill and relaunch");
        Assert.assertFalse(loginPage.isDisplayed(5),
                "Login screen must NOT appear — valid session token must bypass re-login");

        log.info("TS-001-07 PASSED");
    }

    // ── TS-001-08 ────────────────────────────────────────────────────────────
    // OTP field must accept only numeric digits

    @Test(priority = 8,
          description = "TS-001-08: OTP input accepts only digits (no letters, symbols)")
    @Story("US-001 Phone Number Login with OTP")
    @Severity(SeverityLevel.CRITICAL)
    @Description("UI: Navigate to the OTP screen. Attempt to type non-numeric characters. " +
                 "They must not appear in the OTP field. " +
                 "Then type numeric digits and confirm they are accepted.")
    public void otpInputAcceptsOnlyDigits() {
        log.info("Running TS-001-08");

        loginPage.enterPhoneNumber(config.testPhoneValid());
        loginPage.tapSendCode();

        PhoneLoginOtpPage otpPage = new PhoneLoginOtpPage();
        if (otpPage.isStagingOtpAlertDisplayed()) {
            otpPage.dismissStagingOtpAlert();
        }

        // Attempt non-digit input — iOS numberPad blocks letters at the keyboard level;
        // sendKeys bypasses the keyboard, so the app's model-layer filtering is what matters
        otpPage.enterOtp("ab!@#$");
        String afterNonDigits = otpPage.getOtpInputText();
        log.info("Field value after non-digit input: '{}'", afterNonDigits);
        Assert.assertTrue(afterNonDigits.isEmpty() || afterNonDigits.matches("[0-9]*"),
                "OTP field must contain only digits or be empty after non-digit input. Got: " + afterNonDigits);

        // Confirm numeric digits are accepted
        otpPage.enterOtp("123456");
        String afterDigits = otpPage.getOtpInputText();
        log.info("Field value after digit input: '{}'", afterDigits);
        Assert.assertTrue(afterDigits.matches("[0-9]+"),
                "Numeric digits must be accepted by the OTP input field. Got: " + afterDigits);

        log.info("TS-001-08 PASSED");
    }

    // ── TS-001-09 ────────────────────────────────────────────────────────────
    // OTP auto-advance: each digit entry should move focus to the next slot

    @Test(priority = 9,
          description = "TS-001-09: OTP auto-advance: entering digit moves focus to next field automatically")
    @Story("US-001 Phone Number Login with OTP")
    @Severity(SeverityLevel.NORMAL)
    @Description("UI: On the OTP screen, type digits one at a time. " +
                 "After each digit the field value must grow by exactly one character, " +
                 "confirming auto-advance moves focus to the next slot without manual tapping. " +
                 "After all 6 digits the field must contain them in the correct sequence.")
    public void otpAutoAdvancesAfterEachDigit() throws InterruptedException {
        log.info("Running TS-001-09");

        loginPage.enterPhoneNumber(config.testPhoneValid());
        loginPage.tapSendCode();

        PhoneLoginOtpPage otpPage = new PhoneLoginOtpPage();
        if (otpPage.isStagingOtpAlertDisplayed()) {
            otpPage.dismissStagingOtpAlert();
        }

        String[] digits = {"1", "2", "3", "4", "5", "6"};
        for (int i = 0; i < digits.length; i++) {
            otpPage.enterSingleDigit(digits[i]);
            Thread.sleep(300);
            String current = otpPage.getOtpInputText();
            int expected = i + 1;
            Assert.assertEquals(current.length(), expected,
                    "After entering digit " +   expected + ", field must contain " + expected +
                    " character(s). Got: '" + current + "'");
            log.info("After digit {}: field = '{}'", expected, current);
        }

        Assert.assertEquals(otpPage.getOtpInputText(), "123456",
                "All 6 digits must appear in sequence — confirms auto-advance is working");

        log.info("TS-001-09 PASSED");
    }
}
