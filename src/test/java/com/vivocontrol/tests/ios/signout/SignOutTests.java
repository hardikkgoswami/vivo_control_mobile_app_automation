package com.vivocontrol.tests.ios.signout;

import com.vivocontrol.base.DriverManager;
import com.vivocontrol.base.IOSBaseTest;
import com.vivocontrol.pages.ios.AccountPage;
import com.vivocontrol.pages.ios.HomePage;
import com.vivocontrol.pages.ios.PhoneLoginPage;
import com.vivocontrol.tests.api.SignOutApiTests;
import io.qameta.allure.*;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * SignOutTests — iOS
 *
 * Test suite for US-004 — Logout (P1). Mirrors the Android precedent
 * (tests/android/signout/SignOutTests.java, US-009) — same feature, same approach.
 *
 * Covers:
 *   TS-004-01 — Trigger logout → navigates to Phone Login screen (E2E)
 *   TS-004-02 — After logout, relaunch app → login screen shown, not home (E2E)
 *   TS-004-03 — Old access token rejected (401) after sign-out — server-side check,
 *               delegates to tests/api/SignOutApiTests.java so it runs (and reports)
 *               with this suite instead of only existing as a cross-reference comment.
 *
 * NOTE: "Keychain cleared" / "WebView cookies cleared" (AC-004-A) are not directly
 * observable via Appium. TS-004-01 proves the UI-level navigation outcome; TS-004-02
 * is the indirect proof of token clearing (relaunch does NOT bypass login). TS-004-03
 * is the genuine server-side proof that the old token is actually rejected.
 *
 * NOT automated:
 *   TS-004-04 — device unregistered from backend on logout. Same gap as Android's
 *   TS-009-04: no known endpoint exists to verify device-registry state from the
 *   client, so there's nothing to assert against. Revisit if such an endpoint surfaces.
 *
 * AccountPage/HomePage.navigateToAccountScreen() locators are verified against live
 * Appium Inspector XML.
 */
@Epic("Vivo Control iOS")
@Feature("US-004 — Logout")
public class SignOutTests extends IOSBaseTest {

    private HomePage homePage;
    private AccountPage accountPage;

    @BeforeMethod(alwaysRun = true)
    @Override
    public void resetBeforeEachTest() {
        DriverManager.activateApp();
        homePage = new HomePage();
        if (new PhoneLoginPage().isDisplayed(5)) {
            log.info("Login screen detected — logging in before test");
            loginToApp();
        }
        log.info("Navigating to Account screen");
        accountPage = homePage.navigateToAccountScreen();
    }

    // ── TS-004-01 ────────────────────────────────────────────────────────────
    // AC-004-A: Triggering logout must navigate to the Phone Login screen.

    @Test(priority = 1,
          description = "TS-004-01: Trigger logout → Keychain cleared, WebView cookies cleared, navigates to login")
    @Story("US-004 Logout")
    @Severity(SeverityLevel.BLOCKER)
    @Description("AC-004-A: From the Account screen, tap Sign Out. If a confirmation dialog " +
                 "appears, confirm it. The app must navigate to the Phone Login screen — the " +
                 "observable proof that the sign-out call completed and local session state was cleared.")
    public void signOutNavigatesToLoginScreen() {
        log.info("Running TS-004-01");

        accountPage.tapSignOutButton();

        PhoneLoginPage loginPage;
        if (accountPage.isSignOutDialogDisplayed()) {
            log.info("Sign Out confirmation dialog appeared — title: '{}', message: '{}'",
                    accountPage.getDialogTitle(), accountPage.getDialogMessage());
            loginPage = accountPage.confirmSignOut();
        } else {
            log.info("No confirmation dialog appeared — sign out is immediate");
            loginPage = new PhoneLoginPage();
        }

        Assert.assertTrue(loginPage.isDisplayed(),
                "Phone Login screen must appear after signing out");

        log.info("TS-004-01 PASSED");
    }

    // ── TS-004-02 ────────────────────────────────────────────────────────────
    // AC-004-B: After logout, relaunching the app must show the Phone Login screen.

    @Test(priority = 2,
          description = "TS-004-02: After logout, relaunch app → login screen shown")
    @Story("US-004 Logout")
    @Severity(SeverityLevel.BLOCKER)
    @Description("AC-004-B: Sign out, then terminate and relaunch the app. The app must open " +
                 "directly to the Phone Login screen, not Home — indirect proof that tokens were " +
                 "cleared from Keychain during sign out, since a valid session would bypass login.")
    public void loginScreenShownAfterRelaunchFollowingSignOut() throws InterruptedException {
        log.info("Running TS-004-02");

        accountPage.tapSignOutButton();
        PhoneLoginPage loginPage = accountPage.isSignOutDialogDisplayed()
                ? accountPage.confirmSignOut()
                : new PhoneLoginPage();

        Assert.assertTrue(loginPage.isDisplayed(),
                "Phone Login screen must appear immediately after signing out");

        Thread.sleep(2000);
        DriverManager.terminateApp();
        Thread.sleep(2000);
        DriverManager.activateApp();
        Thread.sleep(3000);

        Assert.assertTrue(new PhoneLoginPage().isDisplayed(5),
                "Phone Login screen must appear after relaunch — session must not persist post-logout");
        Assert.assertFalse(homePage.isDisplayed(),
                "Home screen must NOT appear after relaunch — signed-out session should not bypass login");

        log.info("TS-004-02 PASSED");
    }

    // ── TS-004-03 ────────────────────────────────────────────────────────────
    // AC-004-A: The server must actually invalidate the access token on sign-out.

    @Test(priority = 3,
          description = "TS-004-03: After logout, attempt API call with old token → 401 response")
    @Story("US-004 Logout")
    @Severity(SeverityLevel.BLOCKER)
    @Description(
        "Server-side proof that sign-out actually invalidates the access token — pure REST " +
        "check independent of the device/driver. Delegates to " +
        "SignOutApiTests.oldTokenRejectedAfterSignOut() so it executes and reports alongside " +
        "this suite rather than being missed as skipped."
    )
    public void oldTokenRejectedAfterSignOut() {
        log.info("Running TS-004-03 — delegating to SignOutApiTests");

        SignOutApiTests apiTest = new SignOutApiTests();
        apiTest.setUp();
        apiTest.oldTokenRejectedAfterSignOut();

        log.info("TS-004-03 PASSED");
    }
}
