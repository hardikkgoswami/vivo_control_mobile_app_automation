package com.vivocontrol.tests.ios.inapplanguageswitching;

import com.vivocontrol.base.DriverManager;
import com.vivocontrol.base.IOSBaseTest;
import com.vivocontrol.pages.ios.AccountPage;
import com.vivocontrol.pages.ios.HomePage;
import com.vivocontrol.pages.ios.InAppLanguageSwitchingPage;
import com.vivocontrol.pages.ios.PhoneLoginOtpPage;
import com.vivocontrol.pages.ios.PhoneLoginPage;
import io.qameta.allure.*;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * InAppLanguageSwitchingTests — iOS
 *
 * Test suite for US-014 — In-App Language Switching (P6).
 *
 * Covers:
 *   TS-014-01 — Switch to Spanish → native UI strings update to Spanish
 *   TS-014-03 — Switch to Spanish, restart app → Spanish UI shown on launch
 *   TS-014-04 — Switch to English → UI reverts
 *   TS-014-05 — OTP screen must localize to Spanish along with the rest of the app
 *
 * TS-014-02 (Accept-Language: es header on API requests) is explicitly OUT of scope
 * per the user — no proxy/network-capture tooling exists in this suite to observe
 * the app's own outgoing requests (same documented gap as TS-011-01/TS-008-05/
 * TS-012-03/TS-015-02's own scope note).
 *
 * TS-014-05 is re-scoped from its literal tracker wording ("All OTP screen strings
 * present in both languages") since there's no bilingual OTP screen to compare
 * strings against — but per the user (2026-08-12), the reason there's nothing to
 * compare is itself the bug: after signing out of a Spanish-set account, the
 * phone-login and OTP screens keep rendering in English rather than Spanish, and
 * that's not acceptable product behavior, not a testing gap to route around. So this
 * test asserts the OTP screen must NOT render in English
 * (PhoneLoginOtpPage.isDisplayed(), i.e. accessibilityId("Verify Code") must NOT
 * resolve) while the account is set to Spanish — it is EXPECTED TO FAIL until the
 * app actually localizes that screen.
 *
 * TS-014-05 runs LAST (priority 3) rather than between TS-014-03 and TS-014-04 as in
 * an earlier draft, and does NOT complete the OTP login afterward — it deliberately
 * leaves the app signed out on the OTP screen once its assertion runs. An earlier
 * draft completed the login flow (dismiss staging alert, enter OTP, verify Home)
 * purely as cleanup so TS-014-04 wouldn't be left without a session; the user found
 * that confusing ("why are you entering OTP again, we just need to check the
 * screen"), and pointed out — correctly — that it looked like a redundant second
 * language check when it was actually just unrelated state cleanup. Moving TS-014-05
 * to run last removes the need for that cleanup entirely: nothing else in this class
 * runs afterward, so there's nothing left to protect. (Two other cleanup options were
 * considered and rejected: PhoneLoginOtpPage.tapBack(), unused/unproven anywhere in
 * this suite and reliant on an XCUIElementTypeNavigationBar locator shape that
 * already failed twice before on this app's WebView screens — see
 * WebContentPage.java's TS-012-02 history; and DriverManager.terminateApp()/
 * activateApp(), proven in TS-014-03 but unconfirmed for "signed out, mid-OTP-entry"
 * specifically.)
 *
 * All four tests here derived from live Appium page source the user captured
 * on-device 2026-08-12 — including, for TS-014-05, the Sign Out confirmation alert
 * triggered from the Spanish Account screen, which confirmed that native alert does
 * NOT localize (stays English "Cancel"/"Sign Out" regardless), so TS-014-05 reuses
 * AccountPage's original English-only confirmSignOut() after tapping the localized
 * ("Cerrar sesión") Sign Out button. TS-014-01 and TS-014-03 CONFIRMED via passing
 * live runs (2026-08-12), though that TS-014-03 run only exercised its "already
 * Spanish, skip the switch" branch (app was left Spanish by the prior TS-014-01 run)
 * — the "start from English, switch first" branch is unproven. (A "not logged in,
 * log in first" check was briefly added to TS-014-03 directly, then removed — it was
 * dead code: resetBeforeEachTest()'s @BeforeMethod already guarantees a logged-in
 * Home screen before any test method body runs.) TS-014-04/05 not yet run since the
 * priority reorder / TS-014-05 simplification.
 *
 * All four tests are self-contained the same way: each checks the Account screen's
 * current language FIRST and, if it isn't already in the state the test needs to
 * start from, switches it there before running its actual steps. This isn't just
 * about running standalone — without it, a test can trivially "pass" without proving
 * anything: e.g. TS-014-04 selecting English and asserting English strings tells you
 * nothing if the account was already English going in (re-saving a no-op change).
 * TS-014-01 requires starting from English (resets to English first if the account
 * is already Spanish) before switching to Spanish; TS-014-04 requires starting from
 * Spanish (switches to Spanish first if not) before switching to English; TS-014-03
 * and TS-014-05 both require Spanish as their starting point too. None of the four
 * strictly depend on a particular run order because of this, though running in
 * priority order (01, 03, 04, 05) skips the redundant setup step each time. This
 * class's resetBeforeEachTest() override (mirroring NetworkErrorHandlingTests) does
 * NOT call DriverManager.resetApp() between methods, only activateApp() + a login
 * check, so whatever language state a test leaves behind persists into the next one
 * — the same way TS-015-03/04's connectivity state does.
 */
@Epic("Vivo Control iOS")
@Feature("US-014 — In-App Language Switching")
public class InAppLanguageSwitchingTests extends IOSBaseTest {

    private static final String USER_INFO_HEADER_EN = "USER INFORMATION";
    private static final String USER_INFO_HEADER_ES = "INFORMACIÓN DE USUARIO";
    private static final String SIGN_OUT_EN = "Sign Out";
    private static final String SIGN_OUT_ES = "Cerrar sesión";

    private HomePage homePage;

    @BeforeClass(alwaysRun = true)
    @Override
    public void setUp() {
        super.setUp();
        homePage = new HomePage();
        if (new PhoneLoginPage().isDisplayed(5)) {
            loginToApp();
        }
    }

    @BeforeMethod(alwaysRun = true)
    @Override
    public void resetBeforeEachTest() {
        log.info("Step 1 — launching app");
        DriverManager.activateApp();
        if (!homePage.isDisplayed()) {
            log.info("Step 2 — login screen detected, logging in");
            loginToApp();
        } else {
            log.info("Step 2 — already logged in, skipping login");
        }
    }

    // ── TS-014-01 ────────────────────────────────────────────────────────────

    @Test(priority = 0,
          description = "TS-014-01: switching to Spanish updates native UI strings to Spanish")
    @Story("US-014 — In-App Language Switching")
    @Severity(SeverityLevel.NORMAL)
    @Description("Precondition: if the account is currently Spanish (e.g. leftover state from a " +
                 "prior run), switches it to English first, so the actual test genuinely proves a " +
                 "switch happened rather than re-saving a language that was already active. Then " +
                 "navigates Home -> Account -> Edit Basic Information, selects Spanish, taps Save, " +
                 "and confirms the Account screen it returns to renders its USER INFORMATION header " +
                 "and Sign Out button in Spanish (INFORMACIÓN DE USUARIO / Cerrar sesión).")
    public void switchToSpanishUpdatesNativeUiStrings() {
        log.info("Running TS-014-01 — switch to Spanish updates native UI strings");

        Assert.assertTrue(homePage.isDisplayed(),
                "TS-014-01 precondition failed: Home screen not visible — app must be logged in");

        AccountPage accountPage = homePage.navigateToAccountScreen();
        if (USER_INFO_HEADER_ES.equals(accountPage.getUserInfoHeaderText())) {
            log.info("TS-014-01 — account currently Spanish, switching to English first so the " +
                    "actual test below proves a genuine switch");
            InAppLanguageSwitchingPage resetPage = accountPage.navigateToEditProfile();
            resetPage.selectEnglish();
            accountPage = resetPage.tapSave();
            accountPage.dismissUpdateToastIfPresent();
            Assert.assertEquals(accountPage.getUserInfoHeaderText(), USER_INFO_HEADER_EN,
                    "TS-014-01 precondition failed: could not reset account language to English");
        } else {
            log.info("TS-014-01 — account already in English, no reset needed");
        }

        InAppLanguageSwitchingPage languagePage = accountPage.navigateToEditProfile();
        Assert.assertTrue(languagePage.isDisplayed(),
                "TS-014-01: Edit Basic Information screen did not open");

        log.info("TS-014-01 — selecting Spanish and saving");
        languagePage.selectSpanish();
        accountPage = languagePage.tapSave();
        accountPage.dismissUpdateToastIfPresent();

        String headerText = accountPage.getUserInfoHeaderText();
        String signOutText = accountPage.getSignOutButtonLocalizedText();
        log.info("TS-014-01 — after switch: header='{}', signOutButton='{}'", headerText, signOutText);

        Assert.assertEquals(headerText, USER_INFO_HEADER_ES,
                "TS-014-01: USER INFORMATION header did not switch to Spanish");
        Assert.assertEquals(signOutText, SIGN_OUT_ES,
                "TS-014-01: Sign Out button did not switch to Spanish");

        log.info("TS-014-01 PASSED — native UI strings updated to Spanish");
    }

    // ── TS-014-03 ────────────────────────────────────────────────────────────

    @Test(priority = 1,
          description = "TS-014-03: Spanish selection persists across an app restart")
    @Story("US-014 — In-App Language Switching")
    @Severity(SeverityLevel.NORMAL)
    @Description("Self-contained: if the account isn't already set to Spanish (e.g. running this " +
                 "test alone rather than after TS-014-01), switches it first. Then terminates and " +
                 "reactivates the app, and confirms the Account screen still renders in Spanish on " +
                 "this fresh launch.")
    public void switchToSpanishPersistsAcrossRestart() {
        log.info("Running TS-014-03 — Spanish selection persists across app restart");

        Assert.assertTrue(homePage.isDisplayed(),
                "TS-014-03 precondition failed: Home screen not visible — app must be logged in");

        AccountPage accountPage = homePage.navigateToAccountScreen();
        if (!USER_INFO_HEADER_ES.equals(accountPage.getUserInfoHeaderText())) {
            log.info("TS-014-03 — account not currently in Spanish, switching first");
            InAppLanguageSwitchingPage languagePage = accountPage.navigateToEditProfile();
            Assert.assertTrue(languagePage.isDisplayed(),
                    "TS-014-03 precondition failed: Edit Basic Information screen did not open");
            languagePage.selectSpanish();
            accountPage = languagePage.tapSave();
            accountPage.dismissUpdateToastIfPresent();
            Assert.assertEquals(accountPage.getUserInfoHeaderText(), USER_INFO_HEADER_ES,
                    "TS-014-03 precondition failed: could not switch account language to Spanish");
        } else {
            log.info("TS-014-03 — account already in Spanish, skipping the switch step");
        }

        log.info("TS-014-03 — terminating and reactivating the app");
        DriverManager.terminateApp();
        DriverManager.activateApp();

        Assert.assertTrue(homePage.isDisplayed(),
                "TS-014-03: Home screen not visible after restart");

        accountPage = homePage.navigateToAccountScreen();
        String headerText = accountPage.getUserInfoHeaderText();
        log.info("TS-014-03 — header after restart: '{}'", headerText);

        Assert.assertEquals(headerText, USER_INFO_HEADER_ES,
                "TS-014-03: Spanish UI did not persist across app restart");

        log.info("TS-014-03 PASSED — Spanish UI shown on launch after restart");
    }

    // ── TS-014-04 ────────────────────────────────────────────────────────────

    @Test(priority = 2,
          description = "TS-014-04: switching back to English reverts native UI strings")
    @Story("US-014 — In-App Language Switching")
    @Severity(SeverityLevel.NORMAL)
    @Description("Precondition: if the account isn't currently Spanish (e.g. leftover state from a " +
                 "prior run), switches it to Spanish first, so the actual test genuinely proves a " +
                 "revert happened rather than re-saving a language that was already active. Then " +
                 "opens Edit Basic Information, selects English, taps Save, and confirms the Account " +
                 "screen reverts to English strings.")
    public void switchToEnglishRevertsUiStrings() {
        log.info("Running TS-014-04 — switch to English reverts native UI strings");

        Assert.assertTrue(homePage.isDisplayed(),
                "TS-014-04 precondition failed: Home screen not visible — app must be logged in");

        AccountPage accountPage = homePage.navigateToAccountScreen();
        if (!USER_INFO_HEADER_ES.equals(accountPage.getUserInfoHeaderText())) {
            log.info("TS-014-04 — account not currently Spanish, switching to Spanish first so the " +
                    "actual test below proves a genuine revert");
            InAppLanguageSwitchingPage setupPage = accountPage.navigateToEditProfile();
            setupPage.selectSpanish();
            accountPage = setupPage.tapSave();
            accountPage.dismissUpdateToastIfPresent();
            Assert.assertEquals(accountPage.getUserInfoHeaderText(), USER_INFO_HEADER_ES,
                    "TS-014-04 precondition failed: could not set account language to Spanish");
        } else {
            log.info("TS-014-04 — account already Spanish, no setup needed");
        }

        InAppLanguageSwitchingPage languagePage = accountPage.navigateToEditProfile();
        Assert.assertTrue(languagePage.isDisplayed(),
                "TS-014-04: Edit Basic Information screen did not open");

        log.info("TS-014-04 — selecting English and saving");
        languagePage.selectEnglish();
        accountPage = languagePage.tapSave();
        accountPage.dismissUpdateToastIfPresent();

        String headerText = accountPage.getUserInfoHeaderText();
        String signOutText = accountPage.getSignOutButtonLocalizedText();
        log.info("TS-014-04 — after revert: header='{}', signOutButton='{}'", headerText, signOutText);

        Assert.assertEquals(headerText, USER_INFO_HEADER_EN,
                "TS-014-04: USER INFORMATION header did not revert to English");
        Assert.assertEquals(signOutText, SIGN_OUT_EN,
                "TS-014-04: Sign Out button did not revert to English");

        log.info("TS-014-04 PASSED — native UI strings reverted to English");
    }

    // ── TS-014-05 ────────────────────────────────────────────────────────────

    // groups={"known-bug"} — this test documents an unfixed product bug and is
    // EXPECTED TO FAIL (see @Description below), so it's excluded from the default
    // iOS suite run (see the <groups><run><exclude .../></run></groups> block in
    // testng-ios.xml) to keep `mvn test -Dplatform=ios` green. Run it deliberately
    // with `mvn test -Dplatform=ios -Dgroups=known-bug` once the underlying bug is
    // fixed, or to re-confirm it's still broken; remove the groups attribute (and the
    // suite-level exclude) once the product bug is fixed and this is expected to pass.
    @Test(priority = 3, groups = {"known-bug"},
          description = "TS-014-05: OTP screen must not render in English when the account is set to Spanish")
    @Story("US-014 — In-App Language Switching")
    @Severity(SeverityLevel.NORMAL)
    @Description("Self-contained: if the account isn't already set to Spanish, switches it first. " +
                 "Then taps the localized ('Cerrar sesión') Sign Out button, confirms in the native " +
                 "alert (English, unaffected by the app's language setting), re-enters the phone " +
                 "number, reaches the OTP screen, and asserts it must NOT have rendered in English " +
                 "(PhoneLoginOtpPage.isDisplayed(), i.e. accessibilityId(\"Verify Code\")) — per the " +
                 "user, an OTP screen that stays English while the rest of the app is Spanish is a " +
                 "product bug, not acceptable behavior, so this test is EXPECTED TO FAIL until that's " +
                 "fixed. EXCLUDED from the default iOS suite run via the 'known-bug' group (see " +
                 "testng-ios.xml) so mvn test -Dplatform=ios stays green — run it explicitly with " +
                 "-Dgroups=known-bug. Runs LAST in this class (priority 3) precisely so it can leave " +
                 "the app signed out on the OTP screen without needing to log back in — nothing else " +
                 "in this class runs after it.")
    public void otpScreenStaysEnglishRegardlessOfLanguagePreference() {
        log.info("Running TS-014-05 — OTP screen must not render in English when account is Spanish");

        Assert.assertTrue(homePage.isDisplayed(),
                "TS-014-05 precondition failed: Home screen not visible — app must be logged in");

        AccountPage accountPage = homePage.navigateToAccountScreen();
        if (!USER_INFO_HEADER_ES.equals(accountPage.getUserInfoHeaderText())) {
            log.info("TS-014-05 — account not currently in Spanish, switching first");
            InAppLanguageSwitchingPage languagePage = accountPage.navigateToEditProfile();
            Assert.assertTrue(languagePage.isDisplayed(),
                    "TS-014-05 precondition failed: Edit Basic Information screen did not open");
            languagePage.selectSpanish();
            accountPage = languagePage.tapSave();
            accountPage.dismissUpdateToastIfPresent();
            Assert.assertEquals(accountPage.getUserInfoHeaderText(), USER_INFO_HEADER_ES,
                    "TS-014-05 precondition failed: could not switch account language to Spanish");
        } else {
            log.info("TS-014-05 — account already in Spanish, skipping the switch step");
        }

        log.info("TS-014-05 — signing out via localized Sign Out button");
        accountPage.tapSignOutButtonLocalized();
        PhoneLoginPage loginPage = accountPage.confirmSignOut();

        log.info("TS-014-05 — re-entering phone number to reach the OTP screen");
        loginPage.enterPhoneNumber(config.testPhoneValid());
        loginPage.tapSendCode();

        PhoneLoginOtpPage otpPage = new PhoneLoginOtpPage();
        Assert.assertTrue(otpPage.isOtpInputPresent(),
                "TS-014-05 precondition failed: OTP screen was not reached at all (its input fields " +
                "aren't present) — can't evaluate which language it rendered in");

        boolean otpScreenInEnglish = otpPage.isDisplayed();
        log.info("TS-014-05 — OTP screen rendered in English (accessibilityId(\"Verify Code\") matched): {}",
                otpScreenInEnglish);

        // No login-completion cleanup here on purpose: this test runs LAST in the class
        // (priority 3), so it's free to leave the app signed out on the OTP screen —
        // nothing downstream in this class needs a logged-in state afterward.
        Assert.assertFalse(otpScreenInEnglish,
                "TS-014-05 BUG: the OTP screen rendered in English (\"Verify Code\") even though the " +
                "account's language is set to Spanish. Every other screen in this app (Account, Edit " +
                "Basic Information) localizes correctly — the OTP screen should too. This is a real " +
                "product bug, not a test/locator problem; this assertion is expected to fail until " +
                "it's fixed.");

        log.info("TS-014-05 PASSED — OTP screen correctly rendered in Spanish, not English");
    }
}
