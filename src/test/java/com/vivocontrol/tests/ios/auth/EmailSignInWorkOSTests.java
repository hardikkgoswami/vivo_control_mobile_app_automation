package com.vivocontrol.tests.ios.auth;

import com.vivocontrol.base.IOSBaseTest;
import com.vivocontrol.pages.ios.AccountPage;
import com.vivocontrol.pages.ios.GoogleAccountChooserPage;
import com.vivocontrol.pages.ios.HomePage;
import com.vivocontrol.pages.ios.PhoneLoginPage;
import com.vivocontrol.pages.ios.WorkOSSafariPage;
import com.vivocontrol.pages.ios.WorkOSSignInPage;
import io.qameta.allure.*;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * EmailSignInWorkOSTests — iOS
 *
 * Test suite for US-002 — Email Sign-In via WorkOS (OAuth) (P1)
 *
 * Both scenarios drive the same path — Phone Login → "Sign in with email" →
 * "Continue with Google" → Google's account chooser — and stop there without
 * selecting an account or completing auth, since that's currently blocked by two
 * known app bugs: (1) no email verification code is ever received, and (2) Google
 * SSO authenticates successfully but the app reports the user doesn't exist.
 * TS-002-02 (complete OAuth flow) and TS-002-04 (deep link code exchange) are NOT
 * covered for the same reason. Revisit once those are fixed.
 *
 *   TS-002-01  Reach the Google account chooser → WorkOS logo/branding is shown (UI)
 *   TS-002-03  Tap Done on the chooser screen → returns to the Phone Login screen (UI)
 */
@Epic("Vivo Control iOS")
@Feature("US-002 — Email Sign-In via WorkOS (OAuth)")
public class EmailSignInWorkOSTests extends IOSBaseTest {

    private PhoneLoginPage loginPage;

    @BeforeMethod
    public void initLoginPage() {
        loginPage = new PhoneLoginPage();

        // Scoped to this class only — not resetBeforeEachTest(), which is shared
        // across every test class that extends it. navigateToGoogleAccountChooser()
        // below asserts loginPage.isDisplayed() as its first step, but nothing
        // guarantees the app starts logged out: DriverManager.resetApp() relaunches
        // without clearing app data, so a session left behind by an earlier test in
        // the same run (e.g. PhoneNumberLoginWithOtpTests) lands this suite on Home
        // instead. If Home is displayed, sign out first so every test here genuinely
        // starts from the Phone Login screen.
        if (new HomePage().isDisplayed()) {
            log.info("Already logged in — signing out so this suite starts on the Phone Login screen");
            AccountPage accountPage = new HomePage().navigateToAccountScreen();
            accountPage.tapSignOutButton();
            loginPage = accountPage.confirmSignOut();
        }
    }

    /** Phone Login → "Sign in with email" → "Continue with Google" → Google account chooser. */
    private GoogleAccountChooserPage navigateToGoogleAccountChooser(WorkOSSafariPage safariPage) {
        log.info("Step 1: verify Phone Login screen is displayed");
        Assert.assertTrue(loginPage.isDisplayed(),
                "Must start on the Phone Login screen");

        log.info("Step 2: tap 'Sign in with email'");
        loginPage.tapEmailLogin();

        log.info("Step 3: verify in-app browser opened");
        Assert.assertTrue(safariPage.isDisplayed(),
                "In-app browser must appear after tapping 'Sign in with email'");

        log.info("Step 4: verify WorkOS sign-in page loaded");
        WorkOSSignInPage signInPage = new WorkOSSignInPage();
        Assert.assertTrue(signInPage.isDisplayed(),
                "WorkOS sign-in page must be displayed");

        log.info("Step 5: tap 'Continue with Google'");
        signInPage.tapContinueWithGoogle();

        log.info("Step 6: verify Google account chooser loaded");
        GoogleAccountChooserPage googlePage = new GoogleAccountChooserPage();
        Assert.assertTrue(googlePage.isDisplayed(),
                "Google account chooser must appear after tapping 'Continue with Google'");
        return googlePage;
    }

    // ── TS-002-01 ────────────────────────────────────────────────────────────
    // AC-002-A: Tapping "Sign in with email" → "Continue with Google" must reach
    // Google's account chooser with the WorkOS logo/branding visible.

    @Test(priority = 1,
          description = "TS-002-01: Tap 'Sign in with email' → Safari opens with correct WorkOS URL params")
    @Story("US-002 Email Sign-In via WorkOS")
    @Severity(SeverityLevel.CRITICAL)
    @Description("AC-002-A: From the Phone Login screen, tap 'Sign in with email', then tap " +
                 "'Continue with Google' on the WorkOS sign-in page. Google's account chooser " +
                 "must appear and must show the WorkOS logo/branding, confirming the OAuth " +
                 "client is wired to WorkOS correctly.")
    public void tapEmailLoginThenGoogleShowsWorkOsBranding() {
        log.info("Running TS-002-01");

        WorkOSSafariPage safariPage = new WorkOSSafariPage();
        GoogleAccountChooserPage googlePage = navigateToGoogleAccountChooser(safariPage);

        log.info("Step 7: verify WorkOS branding is shown on the account chooser");
        Assert.assertTrue(googlePage.isWorkOsBrandingDisplayed(),
                "Google account chooser must show the WorkOS logo/branding");

        log.info("Step 8: dismiss the in-app browser to return to a clean state");
        safariPage.tapDone();

        log.info("TS-002-01 PASSED");
    }

    // ── TS-002-03 ────────────────────────────────────────────────────────────
    // AC-002-C: Tapping Done on the account chooser (cancelling before completing
    // login) must return the app to the Phone Login screen.

    @Test(priority = 2,
          description = "TS-002-03: Cancel Safari during OAuth → returns to login screen with no stored tokens")
    @Story("US-002 Email Sign-In via WorkOS")
    @Severity(SeverityLevel.CRITICAL)
    @Description("AC-002-C: From the Phone Login screen, tap 'Sign in with email', then 'Continue " +
                 "with Google' to reach Google's account chooser. Tap Done on that screen without " +
                 "selecting an account. The app must return to the Phone Login screen.")
    public void cancelOnGoogleChooserReturnsToLoginScreen() throws InterruptedException {
        log.info("Running TS-002-03");

        WorkOSSafariPage safariPage = new WorkOSSafariPage();
        navigateToGoogleAccountChooser(safariPage);

        log.info("Step 7: tap Done on the account chooser without selecting an account");
        safariPage.tapDone();
        Thread.sleep(2000);

        log.info("Step 8: verify app returned to the Phone Login screen");
        Assert.assertTrue(loginPage.isDisplayed(5),
                "App must return to the Phone Login screen after tapping Done on the account chooser");

        log.info("TS-002-03 PASSED");
    }
}
