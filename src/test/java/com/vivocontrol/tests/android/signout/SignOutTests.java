package com.vivocontrol.tests.android.signout;

import com.vivocontrol.base.BaseTest;
import com.vivocontrol.base.DriverManager;
import com.vivocontrol.config.ConfigReader;
import com.vivocontrol.pages.android.AccountPage;
import com.vivocontrol.pages.android.HomePage;
import com.vivocontrol.pages.android.OtpVerificationPage;
import com.vivocontrol.pages.android.PhoneLoginPage;
import io.appium.java_client.android.AndroidDriver;
import io.qameta.allure.*;
import org.aeonbits.owner.ConfigFactory;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.Arrays;
import java.util.Map;

/**
 * SignOutTests — Android
 *
 * Tests for US-009 — Sign Out.
 *
 * Login happens ONCE in @BeforeClass. Between tests the app is NOT reset —
 * @BeforeMethod only navigates back to the Account screen, re-logging in if a
 * previous sign-out test left us on the login screen.
 *
 * Covers:
 *   TS-009-01 — Sign out dialog content verified + login screen appears
 *   TS-009-02 — Tokens cleared — app relaunch lands on login (not home)
 *   TS-009-03 — Back stack cleared — back nav stays on login screen
 *   TS-009-05 — Offline sign out still navigates to login screen
 */
@Epic("Vivo Control Android")
@Feature("US-009 — Sign Out")
public class SignOutTests extends BaseTest {

    private static final ConfigReader config = ConfigFactory.create(ConfigReader.class);

    private HomePage    homePage;
    private AccountPage accountPage;

    // ── Setup ────────────────────────────────────────────────────────────────

    @BeforeClass(alwaysRun = true)
    @Override
    public void setUp() {
        super.setUp();
        homePage    = new HomePage();
        accountPage = new AccountPage();
        loginToApp();
    }

    /**
     * Override BaseTest's @BeforeMethod — do NOT reset app data.
     * Just ensure we are on the Account screen before each test,
     * re-logging in only if a sign-out test left us on the login screen.
     */
    @BeforeMethod(alwaysRun = true)
    @Override
    public void resetBeforeEachTest() {
        log.info("Ensuring app is on Account screen before test");
        if (!homePage.isDisplayed()) {
            log.info("Not on home — re-logging in after previous sign-out");
            loginToApp();
        }
        homePage.tapAccountTab();
    }

    // ── Tests ────────────────────────────────────────────────────────────────

    @Test(priority = 0, groups = "signout",
          description = "TS-009-01: Sign out dialog content verified and login screen appears after confirming")
    @Story("US-009 Sign Out")
    @Severity(SeverityLevel.BLOCKER)
    @Description("Tap Sign Out, verify confirmation dialog title and message, confirm sign out, assert login screen appears.")
    public void signOutNavigatesToLoginScreen() {
        log.info("Running TS-009-01");

        accountPage.tapSignOutButton();

        Assert.assertTrue(
                accountPage.isSignOutDialogDisplayed(),
                "Sign Out confirmation dialog should appear after tapping Sign Out"
        );
        Assert.assertEquals(
                accountPage.getDialogTitle(),
                "Sign Out",
                "Dialog title should be 'Sign Out'"
        );
        Assert.assertEquals(
                accountPage.getDialogMessage(),
                "Are you sure you want to sign out?",
                "Dialog message should ask for confirmation"
        );

        PhoneLoginPage loginPage = accountPage.confirmSignOut();

        Assert.assertTrue(
                loginPage.isDisplayed(),
                "Phone Login screen should be displayed after confirming sign out"
        );
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 1, groups = "signout",
          description = "TS-009-02: App relaunched after sign out lands on login screen, not home")
    @Story("US-009 Sign Out")
    @Severity(SeverityLevel.BLOCKER)
    @Description("After sign out, terminate and relaunch the app without clearing data. " +
                 "App must open to the login screen — proving tokens were cleared on sign out.")
    public void tokensAreClearedAfterSignOut() {
        log.info("Running TS-009-02");

        accountPage.tapSignOutButton();
        accountPage.confirmSignOut();

        AndroidDriver android = (AndroidDriver) DriverManager.getDriver();
        android.terminateApp(config.appPackage());
        android.activateApp(config.appPackage());

        PhoneLoginPage loginPage = new PhoneLoginPage();

        Assert.assertTrue(
                loginPage.isDisplayed(),
                "App should open to login screen after relaunch — tokens must be cleared"
        );
        Assert.assertFalse(
                homePage.isDisplayed(),
                "Home screen must NOT appear after relaunch — session should be gone"
        );
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 2, groups = "signout",
          description = "TS-009-03: Back navigation after sign out stays on login screen")
    @Story("US-009 Sign Out")
    @Severity(SeverityLevel.CRITICAL)
    @Description("After sign out, pressing Android back must not return to home. " +
                 "The back stack should have been cleared by the sign out flow.")
    public void backStackClearedAfterSignOut() {
        log.info("Running TS-009-03");

        accountPage.tapSignOutButton();
        PhoneLoginPage loginPage = accountPage.confirmSignOut();

        Assert.assertTrue(loginPage.isDisplayed(), "Should be on login screen after sign out");

        DriverManager.getDriver().navigate().back();

        Assert.assertTrue(
                loginPage.isDisplayed(),
                "Back navigation must keep user on login screen — back stack should be cleared"
        );
        Assert.assertFalse(
                homePage.isDisplayed(),
                "Home screen must not reappear after pressing back on login"
        );
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 3, groups = "signout",
          description = "TS-009-05: Sign out while offline still clears session and navigates to login")
    @Story("US-009 Sign Out")
    @Severity(SeverityLevel.CRITICAL)
    @Description("Disable Wi-Fi and mobile data, trigger sign out. " +
                 "Even without a network connection the app must clear local data and show the login screen.")
    public void offlineSignOutNavigatesToLogin() {
        log.info("Running TS-009-05");

        AndroidDriver android = (AndroidDriver) DriverManager.getDriver();

        log.info("Disabling network (wifi + data)");
        disableNetwork(android);

        try {
            accountPage.tapSignOutButton();

            Assert.assertTrue(
                    accountPage.isSignOutDialogDisplayed(),
                    "Sign Out dialog must appear even when offline"
            );

            PhoneLoginPage loginPage = accountPage.confirmSignOut();

            Assert.assertTrue(
                    loginPage.isDisplayed(),
                    "Login screen should appear after offline sign out — local data must be cleared"
            );
        } finally {
            log.info("Re-enabling network");
            enableNetwork(android);
        }
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    /**
     * Performs a full login using the staging OTP flow.
     * Called once in @BeforeClass and by @BeforeMethod when a test signs out.
     */
    private void loginToApp() {
        log.info("Performing login with phone: {}", config.testPhoneValid());

        PhoneLoginPage loginPage = new PhoneLoginPage();
        loginPage.enterPhoneNumber(config.testPhoneValid());
        loginPage.tapSendCode();

        OtpVerificationPage otpPage = new OtpVerificationPage();
        otpPage.isStagingOtpDialogDisplayed();

        String otpText = otpPage.getStagingOtpDialogText();
        String otp     = otpText.replace("Staging OTP: ", "").trim();
        log.info("Using staging OTP: {}", otp);

        otpPage.dismissStagingOtpDialog();
        otpPage.enterOtp(otp);

        Assert.assertTrue(homePage.isDisplayed(), "Home screen should appear after successful login");
        log.info("Login successful");
    }

    private void disableNetwork(AndroidDriver android) {
        android.executeScript("mobile:shell", Map.of(
                "command", "svc",
                "args", Arrays.asList("wifi", "disable")));
        android.executeScript("mobile:shell", Map.of(
                "command", "svc",
                "args", Arrays.asList("data", "disable")));
    }

    private void enableNetwork(AndroidDriver android) {
        android.executeScript("mobile:shell", Map.of(
                "command", "svc",
                "args", Arrays.asList("wifi", "enable")));
        android.executeScript("mobile:shell", Map.of(
                "command", "svc",
                "args", Arrays.asList("data", "enable")));
    }
}
