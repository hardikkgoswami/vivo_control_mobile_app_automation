package com.vivocontrol.tests.android.signout;

import com.vivocontrol.base.BaseTest;
import com.vivocontrol.base.ChromeDriverManager;
import com.vivocontrol.base.DriverManager;
import com.vivocontrol.pages.android.AccountPage;
import com.vivocontrol.pages.android.HomePage;
import com.vivocontrol.pages.android.PhoneLoginPage;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.nativekey.AndroidKey;
import io.appium.java_client.android.nativekey.KeyEvent;
import io.qameta.allure.*;

import org.testng.Assert;
import org.testng.ITestResult;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;


/**
 * SignOutTests — Android
 *
 * Tests for US-009 — Sign Out.
 *
 * Every test is independent. @BeforeMethod checks login state on each run —
 * if the app is on the login screen it logs in first, then navigates to the
 * Account screen. Tests can run individually or as a suite in any order.
 *
 * Covers:
 *   TS-009-01 — Sign out dialog content verified + login screen appears after confirm
 *   TS-009-02 — Tokens cleared — app relaunch lands on login (not home)
 *   TS-009-03 — Back stack cleared — back nav stays on login screen
 *   TS-009-05 — Offline sign out still navigates to login screen
 *
 * Out of scope for UI automation:
 *   TS-009-04 — unregisterDevice API call cannot be intercepted via Appium/UiAutomator2;
 *               verify at the backend/API level (FCM token deregistration).
 *   TS-009-06 — WebView cookie store cannot be read via Appium on a real device;
 *               verify with an instrumented test (Espresso + CookieManager).
 */
@Epic("Vivo Control Android")
@Feature("US-009 — Sign Out")
public class SignOutTests extends BaseTest {

    private HomePage    homePage;
    private AccountPage accountPage;

    // ── Setup / Teardown ─────────────────────────────────────────────────────

    @BeforeClass(alwaysRun = true)
    @Override
    public void setUp() {
        super.setUp();
        homePage    = new HomePage();
        accountPage = new AccountPage();
    }

    @BeforeMethod(alwaysRun = true)
    @Override
    public void resetBeforeEachTest() {
        DriverManager.activateApp();
        if (new PhoneLoginPage().isDisplayed(5)) {
            log.info("Login screen detected — logging in");
            loginToApp();
        }
        log.info("Navigating to Account screen");
        homePage.tapAccountTab();
    }

    @AfterMethod(alwaysRun = true)
    @Override
    public void captureOnFailure(ITestResult result) {
        super.captureOnFailure(result);
        DriverManager.terminateApp();
    }

    @AfterClass(alwaysRun = true)
    @Override
    public void tearDown() {
        ((AndroidDriver) DriverManager.getDriver()).pressKey(new KeyEvent(AndroidKey.HOME));
        ChromeDriverManager.quitChromeDriver();
        super.tearDown();
    }

    // ── Tests ────────────────────────────────────────────────────────────────

    @Test(priority = 0, groups = "signout",
          description = "TS-009-01: Sign out dialog content verified and login screen appears after confirming")
    @Story("US-009 Sign Out")
    @Severity(SeverityLevel.BLOCKER)
    @Description(
        "Tap Sign Out on the Account screen. " +
        "Verify the confirmation dialog appears with the correct title ('Sign Out') and message. " +
        "Confirm sign out and assert the Phone Login screen appears. " +
        "NOTE: The signOut API call itself is not verifiable via Appium — " +
        "navigation to the login screen is the observable proof that sign-out completed."
    )
    public void signOutNavigatesToLoginScreen() {
        log.info("Running TS-009-01");

        accountPage.tapSignOutButton();

        Assert.assertTrue(
                accountPage.isSignOutDialogDisplayed(),
                "TS-009-01: Sign Out confirmation dialog should appear"
        );
        Assert.assertEquals(
                accountPage.getDialogTitle(),
                "Sign Out",
                "TS-009-01: dialog title should be 'Sign Out'"
        );
        Assert.assertEquals(
                accountPage.getDialogMessage(),
                "Are you sure you want to sign out?",
                "TS-009-01: dialog message should ask for confirmation"
        );

        PhoneLoginPage loginPage = accountPage.confirmSignOut();

        Assert.assertTrue(
                loginPage.isDisplayed(),
                "TS-009-01: Phone Login screen should appear after confirming sign out"
        );
        log.info("TS-009-01 PASSED");
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 1, groups = "signout",
          description = "TS-009-02: App relaunched after sign out lands on login screen, not home")
    @Story("US-009 Sign Out")
    @Severity(SeverityLevel.BLOCKER)
    @Description(
        "Sign out, then terminate and relaunch the app without clearing app data. " +
        "The app must open to the Phone Login screen, not the Home screen. " +
        "This is the UI-level proxy for SharedPreferences token clearing — " +
        "Appium cannot read SharedPreferences directly, but if the relaunch lands on the " +
        "login screen the auth tokens must have been removed during sign out."
    )
    public void tokensAreClearedAfterSignOut() throws InterruptedException {
        log.info("Running TS-009-02");

        accountPage.tapSignOutButton();
        accountPage.confirmSignOut();

        AndroidDriver android = (AndroidDriver) DriverManager.getDriver();
        Thread.sleep(5000);
        android.terminateApp(config.appPackage());
        Thread.sleep(5000);
        android.activateApp(config.appPackage());

        Assert.assertTrue(
                new PhoneLoginPage().isDisplayed(),
                "TS-009-02: app should open to login screen after relaunch — tokens must be cleared"
        );
        Assert.assertFalse(
                homePage.isDisplayed(),
                "TS-009-02: home screen must NOT appear — session should be gone"
        );
        log.info("TS-009-02 PASSED");
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 2, groups = "signout",
          description = "TS-009-03: Back navigation after sign out stays on login screen")
    @Story("US-009 Sign Out")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
        "Sign out, then press the Android back button on the login screen. " +
        "App must stay on login screen — back stack was cleared on sign out."
    )
    public void backStackClearedAfterSignOut() throws InterruptedException {
        log.info("Running TS-009-03");

        accountPage.tapSignOutButton();
        PhoneLoginPage loginPage = accountPage.confirmSignOut();

        Assert.assertTrue(loginPage.isDisplayed(),
                "TS-009-03: should be on login screen after sign out");

        DriverManager.getDriver().navigate().back();

        Assert.assertTrue(
                loginPage.isDisplayed(),
                "TS-009-03: back navigation must keep user on login screen — back stack should be cleared"
        );
        Assert.assertFalse(
                homePage.isDisplayed(),
                "TS-009-03: home screen must not reappear after pressing back on login"
        );
        log.info("TS-009-03 PASSED");
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 3, groups = "signout",
          description = "TS-009-05: Sign out while offline still clears session and navigates to login")
    @Story("US-009 Sign Out")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
        "Disable Wi-Fi and mobile data, then sign out. App must clear local data " +
        "and show the login screen even without a network connection."
    )
    public void offlineSignOutNavigatesToLogin() throws InterruptedException {
        log.info("Running TS-009-05");

        Thread.sleep(3000); 
        AndroidDriver android = (AndroidDriver) DriverManager.getDriver();
        Thread.sleep(5000); 
        enableAirPlaneMode(android);
        log.info("Network disabled");
        Thread.sleep(5000); 
        try {
            accountPage.tapSignOutButton();
            Thread.sleep(5000);
            Assert.assertTrue(
                    accountPage.isSignOutDialogDisplayed(),
                    "TS-009-05: Sign Out dialog must appear even when offline"
            );

            PhoneLoginPage loginPage = accountPage.confirmSignOut();

            Assert.assertTrue(
                    loginPage.isDisplayed(),
                    "TS-009-05: login screen should appear after offline sign out"
            );
            log.info("TS-009-05 PASSED");
        } finally {
            disableAirPlaneMode(android);        
            log.info("Network re-enabled");
        }
    }

}
