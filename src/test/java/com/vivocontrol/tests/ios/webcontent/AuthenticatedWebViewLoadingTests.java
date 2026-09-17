package com.vivocontrol.tests.ios.webcontent;

import com.vivocontrol.base.DriverManager;
import com.vivocontrol.base.IOSBaseTest;
import com.vivocontrol.pages.ios.AccountPage;
import com.vivocontrol.pages.ios.HomePage;
import com.vivocontrol.pages.ios.InAppLanguageSwitchingPage;
import com.vivocontrol.pages.ios.PhoneLoginPage;
import com.vivocontrol.pages.ios.SettingsPage;
import com.vivocontrol.pages.ios.WebContentPage;
import io.qameta.allure.*;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * AuthenticatedWebViewLoadingTests — iOS
 *
 * Test suite for US-012 — Authenticated WebView Loading (P5).
 *
 * Covers (of the tracker's 5 TS-012 scenarios, these 4 are feasible black-box — see
 * below for why the remaining 1 isn't):
 *   TS-012-01 — PARTIAL — WebView loads authenticated home content after login
 *   TS-012-02 — Navigate to Digital Passes → tap back → previous page shown
 *   TS-012-03 — PARTIAL (UI half only) — switching account language to Spanish
 *               changes the app's rendered language
 *   TS-012-05 — WebView loads without network → error shown, not a crash
 *
 * TS-012-03 CORRECTION (2026-08-12): the original 2026-08-05 verdict here — "app
 * doesn't localize, nothing to automate" — was wrong. It tested *device system-
 * language* switching, which really is a no-op for this app's rendering. What
 * actually works, discovered while building US-014 (In-App Language Switching), is
 * an **in-app** language toggle on the "Edit Basic Information" screen (Account →
 * unnamed top-right profile link → English/Spanish radio toggle → Save) — that DOES
 * change the app's rendered language, confirmed via multiple passing live runs in
 * InAppLanguageSwitchingTests.java. So the UI-observable half of TS-012-03 is
 * automatable after all, reusing AccountPage/InAppLanguageSwitchingPage exactly as
 * US-014 does. The Accept-Language HTTP header itself remains permanently
 * unobservable — no proxy/mitm/network-capture infra in this suite, same class of
 * gap as every API-level US-011 check — so this stays PARTIAL, same shape as
 * TS-012-01.
 *
 * NOT automated (feasibility analysis, 2026-08-05):
 *   TS-012-04 (auth cookie expired → app silently refreshes token and reinjects
 *   cookie) — can't force "expire but silently succeed" in a controlled way, and
 *   there's no way to distinguish a silent successful refresh from nothing happening
 *   at all. Android's closest analog (session-expiry test in their numbering) forces a
 *   full session clear, which produces the OPPOSITE observable outcome (redirect to
 *   native login) rather than staying authenticated — doesn't transfer to this
 *   scenario.
 *
 * TS-012-01 is PARTIAL: it proves authenticated web content renders (using the
 * dynamic, personalized welcome text as the primary signal — see WebContentPage's
 * class doc for why that's a stronger signal than the static logo
 * HomePage.isDisplayed() uses — plus, as of 2026-08-05, an explicit
 * XCUIElementTypeWebView presence check and the "Unit 1"/"Front Door" accessibility
 * ids confirmed via a live Appium page source capture), but not that the auth token
 * was specifically injected "as a cookie before load" — there's no UI signal that
 * distinguishes that from any other way the content could have ended up
 * authenticated. Android's WebContentPage documents the identical gap for their
 * analogous scenario: "no UI signal that distinguishes 'cookie set before first
 * request' from 'cookie set after' — both render identically once the page loads
 * successfully."
 *
 * TS-012-02's detail/back navigation flow went through several attempts before landing
 * on real locators: originally tapped "Front Door" as the detail-page trigger with two
 * guessed back-button locators (both failed live, 2026-08-06), then a third attempt
 * (an edge-swipe-from-left gesture sidestepping the need for a specific locator) was
 * written but never run. All superseded once the user captured the REAL page source of
 * the Digital Passes screen (reached via bottom nav tab 2 — HomePage.tapNavTab(2),
 * same unnamed-link-by-position pattern HomePage already documents for its nav links).
 * That capture shows a confirmed "Digital Passes" header and a real back-link element
 * (see WebContentPage's class doc for the exact derivation) — this test now uses those
 * directly instead of guessing. Confirmed via live run (2026-08-10).
 *
 * TS-012-05 reuses the exact SettingsPage Airplane-Mode + Wi-Fi-off pattern already
 * proven in DoorZoneUnlockTests' TS-005-06 (Settings-app UI toggle, not
 * `mobile: setConnectivity`, which fails on this real device without a
 * networkextension entitlement), and the exact same CONFIRMED "No Internet
 * Connection" native alert locator from ActiveVideoCallPage — reused here since it's
 * a generic XCUIElementTypeAlert match, not scoped to the video-call screen. Carries
 * the same WDA-tunnel requirement as TS-005-06: disabling Wi-Fi mid-test over a
 * Wi-Fi-based WDA connection would kill the Appium session itself before the finally
 * block can restore connectivity, so this test self-skips via SkipException unless
 * ios.wda.url points at a USB/iproxy tunnel (localhost/127.0.0.1). Confirmed via live
 * run (2026-08-10) over a USB/iproxy tunnel — this is the first time this pattern is
 * applied outside an active video call.
 */
@Epic("Vivo Control iOS")
@Feature("US-012 — Authenticated WebView Loading")
public class AuthenticatedWebViewLoadingTests extends IOSBaseTest {

    private static final String USER_INFO_HEADER_EN = "USER INFORMATION";
    private static final String USER_INFO_HEADER_ES = "INFORMACIÓN DE USUARIO";

    private HomePage       homePage;
    private WebContentPage webContentPage;
    private SettingsPage   settingsPage;

    @BeforeClass(alwaysRun = true)
    @Override
    public void setUp() {
        super.setUp();
        homePage       = new HomePage();
        webContentPage = new WebContentPage();
        settingsPage   = new SettingsPage();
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

    // ── TS-012-01 (PARTIAL) ──────────────────────────────────────────────────
    // AC-012-A: authenticated web content must load after sign-in. Cookie-injection
    // timing itself isn't verifiable — see class doc.

    @Test(priority = 0,
          description = "TS-012-01 (PARTIAL): WebView loads authenticated home content after login")
    @Story("US-012 Authenticated WebView Loading")
    @Severity(SeverityLevel.CRITICAL)
    @Description("PARTIAL — proves the Hotwire WKWebView is present, and authenticated content (welcome " +
                 "text, Unit 1, Front Door) renders inside it, not that the auth cookie was specifically " +
                 "injected before the WebView's first load — see class doc for why that half isn't " +
                 "client-observable.")
    public void webViewLoadsAuthenticatedContentAfterLogin() {
        log.info("Running TS-012-01 (PARTIAL)");

        Assert.assertTrue(homePage.isDisplayed(),
                "TS-012-01 precondition failed: Home screen not visible — app must be logged in");

        Assert.assertTrue(webContentPage.isWebViewPresent(),
                "TS-012-01: Hotwire XCUIElementTypeWebView must be present on the Home screen");

        Assert.assertTrue(webContentPage.isWebContentLoaded(),
                "TS-012-01: authenticated web content (dynamic welcome text) must render after login");

        Assert.assertTrue(webContentPage.isUnitDisplayed(),
                "TS-012-01: 'Unit 1' must be displayed as part of the authenticated home content");

        Assert.assertTrue(webContentPage.isFrontDoorDisplayed(),
                "TS-012-01: 'Front Door' must be displayed as part of the authenticated home content");

        log.info("TS-012-01 PASSED (partial — see class doc)");
    }

    // ── TS-012-02 ────────────────────────────────────────────────────────────
    // AC-012-B: navigating to a detail page and tapping back must return to the
    // previous page. Uses the Digital Passes screen (bottom nav tab 2) and its
    // CONFIRMED back-link locator, derived from the user's live page source capture —
    // see class doc and WebContentPage's class doc for the full derivation.

    @Test(priority = 1,
          description = "TS-012-02: Navigate to Digital Passes → tap back → previous page shown")
    @Story("US-012 Authenticated WebView Loading")
    @Severity(SeverityLevel.NORMAL)
    @Description("AC-012-B: From Home, tap bottom nav tab 2 and verify the Digital Passes screen opens. " +
                 "Tap the back link and verify Home's authenticated content (welcome text, Unit 1, Front " +
                 "Door) is displayed again. Locators confirmed via a live page source capture of the " +
                 "Digital Passes screen, and via a passing live run (2026-08-10).")
    public void navigateToDetailThenBackShowsPreviousPage() {
        log.info("Running TS-012-02");

        Assert.assertTrue(homePage.isDisplayed(),
                "TS-012-02 precondition failed: Home screen not visible — app must be logged in");

        log.info("Tapping bottom nav tab 2 to reach Digital Passes screen");
        homePage.tapNavTab(2);

        Assert.assertTrue(webContentPage.isDigitalPassesScreenDisplayed(),
                "TS-012-02: Digital Passes screen must be displayed after tapping nav tab 2");

        log.info("Tapping back link to return to Home");
        webContentPage.tapBackLink();

        Assert.assertTrue(webContentPage.isWebContentLoaded(),
                "TS-012-02: authenticated home content must render again after navigating back");
        Assert.assertTrue(webContentPage.isUnitDisplayed(),
                "TS-012-02: 'Unit 1' must be displayed again after navigating back");
        Assert.assertTrue(webContentPage.isFrontDoorDisplayed(),
                "TS-012-02: 'Front Door' must be displayed again after navigating back");

        log.info("TS-012-02 PASSED");
    }

    // ── TS-012-03 (PARTIAL — UI half only) ──────────────────────────────────
    // AC-012 (localization): switching the account's language to Spanish must
    // change the app's rendered language. The Accept-Language HTTP header itself is
    // NOT verifiable here — no proxy/mitm/network-capture infra in this suite, same
    // permanent gap as every API-level check elsewhere (US-011, TS-015-02/05). Reuses
    // AccountPage/InAppLanguageSwitchingPage exactly as US-014's
    // InAppLanguageSwitchingTests does — same in-app toggle, same locators, already
    // proven via multiple passing live runs there.
    //
    // Self-contained the same way TS-014-01/04 are: resets to English first if the
    // account is already Spanish, so switching to Spanish below is a genuine
    // transition, not a no-op re-save — without that check, this test could trivially
    // "pass" by re-saving a language that was already active, proving nothing. Always
    // ends back in English regardless of outcome, so the rest of this suite (which
    // locates elements by English text) isn't left in a Spanish state.

    @Test(priority = 2,
          description = "TS-012-03 (PARTIAL): switching account language to Spanish changes rendered UI language")
    @Story("US-012 Authenticated WebView Loading")
    @Severity(SeverityLevel.NORMAL)
    @Description("PARTIAL — proves only that switching the account's language to Spanish (via the " +
                 "Edit Basic Information screen's toggle) changes the app's rendered UI language, not " +
                 "that an Accept-Language: es header is sent on API requests — that half stays " +
                 "unverifiable (no proxy/mitm infra). Resets to English first if needed so the switch " +
                 "is a genuine transition, then switches back to English afterward regardless of " +
                 "outcome so later tests in this suite aren't left in a Spanish state.")
    public void switchingToSpanishChangesRenderedLanguage() {
        log.info("Running TS-012-03 (PARTIAL) — switch to Spanish changes rendered UI language");

        Assert.assertTrue(homePage.isDisplayed(),
                "TS-012-03 precondition failed: Home screen not visible — app must be logged in");

        AccountPage accountPage = homePage.navigateToAccountScreen();
        if (USER_INFO_HEADER_ES.equals(accountPage.getUserInfoHeaderText())) {
            log.info("TS-012-03 — account currently Spanish, resetting to English first so the " +
                    "switch below is a genuine transition, not a no-op");
            InAppLanguageSwitchingPage resetPage = accountPage.navigateToEditProfile();
            Assert.assertTrue(resetPage.isDisplayed(),
                    "TS-012-03 precondition failed: Edit Basic Information screen did not open");
            resetPage.selectEnglish();
            accountPage = resetPage.tapSave();
            accountPage.dismissUpdateToastIfPresent();
            Assert.assertEquals(accountPage.getUserInfoHeaderText(), USER_INFO_HEADER_EN,
                    "TS-012-03 precondition failed: could not reset account language to English");
        } else {
            log.info("TS-012-03 — account already in English, no reset needed");
        }

        log.info("TS-012-03 — switching account language to Spanish");
        InAppLanguageSwitchingPage languagePage = accountPage.navigateToEditProfile();
        Assert.assertTrue(languagePage.isDisplayed(),
                "TS-012-03: Edit Basic Information screen did not open");
        languagePage.selectSpanish();
        accountPage = languagePage.tapSave();
        accountPage.dismissUpdateToastIfPresent();

        String headerAfterSwitch = accountPage.getUserInfoHeaderText();
        log.info("TS-012-03 — header after switching to Spanish: '{}'", headerAfterSwitch);
        Assert.assertEquals(headerAfterSwitch, USER_INFO_HEADER_ES,
                "TS-012-03: switching account language to Spanish must change the rendered UI " +
                "language (USER INFORMATION header must read INFORMACIÓN DE USUARIO)");

        log.info("TS-012-03 — switching account language back to English for subsequent tests");
        InAppLanguageSwitchingPage revertPage = accountPage.navigateToEditProfile();
        Assert.assertTrue(revertPage.isDisplayed(),
                "TS-012-03 cleanup failed: Edit Basic Information screen did not open");
        revertPage.selectEnglish();
        accountPage = revertPage.tapSave();
        accountPage.dismissUpdateToastIfPresent();
        Assert.assertEquals(accountPage.getUserInfoHeaderText(), USER_INFO_HEADER_EN,
                "TS-012-03 cleanup failed: could not switch account language back to English — " +
                "subsequent tests in this suite assume English UI text");

        log.info("TS-012-03 PASSED (partial — see class doc) — rendered UI language changed to " +
                "Spanish and back; Accept-Language header remains unverifiable");
    }

    // ── TS-012-05 ────────────────────────────────────────────────────────────
    // AC-012 (offline handling): WebView loading without network must show an
    // appropriate error, not a crash or silent blank screen.

    @Test(priority = 3,
          description = "TS-012-05: WebView loads without network → error shown, not a crash")
    @Story("US-012 Authenticated WebView Loading")
    @Severity(SeverityLevel.NORMAL)
    @Description("Enable Airplane Mode and disable Wi-Fi via the Settings app, reactivate Vivo Control, " +
                 "and confirm the 'No Internet Connection' alert appears — the same proof pattern as " +
                 "TS-005-06, confirming the app surfaces connectivity loss as visible error feedback " +
                 "rather than silently failing. Restores connectivity and confirms the app is back on a " +
                 "stable screen afterward regardless of outcome. Self-skips unless ios.wda.url is a " +
                 "USB/iproxy tunnel — see class doc.")
    public void webViewLoadWithoutNetworkShowsErrorNotCrash() throws InterruptedException {
        log.info("Running TS-012-05");

        String wdaUrl = config.iosWdaUrl();
        if (!wdaUrl.contains("localhost") && !wdaUrl.contains("127.0.0.1")) {
            throw new SkipException(
                "TS-012-05 SKIPPED — ios.wda.url (" + wdaUrl + ") is a Wi-Fi IP, not a USB/iproxy " +
                "tunnel. This test disables Wi-Fi mid-test; over a Wi-Fi WDA connection that kills " +
                "the Appium session itself, so the finally block that restores connectivity never " +
                "runs and the device is left stranded offline. Run `iproxy 8100:8100 -u <udid>` and " +
                "set ios.wda.url=http://localhost:8100 to enable this test."
            );
        }

        Assert.assertTrue(homePage.isDisplayed(),
                "TS-012-05 precondition failed: Home screen not visible — app must be logged in");

        boolean networkErrorAlertShown = false;
        boolean appReactivatedStably;

        try {
            log.info("Enabling Airplane Mode via Settings app");
            settingsPage.enableAirplaneMode();
            Thread.sleep(2000);
            Assert.assertTrue(settingsPage.isAirplaneModeOn(),
                    "TS-012-05 precondition failed: Airplane Mode did not actually turn on — " +
                    "the rest of this test proves nothing if this isn't true first");

            log.info("Disabling Wi-Fi via Settings app");
            boolean wifiOnAfterDisable = settingsPage.disableWifi();
            Assert.assertFalse(wifiOnAfterDisable,
                    "TS-012-05 precondition failed: Wi-Fi did not actually turn off — " +
                    "the rest of this test proves nothing if this isn't true first");

            log.info("Reactivating Vivo Control app to check for offline error feedback");
            DriverManager.activateApp();
            Thread.sleep(2000);

            networkErrorAlertShown = webContentPage.isNetworkErrorAlertDisplayed();
            log.info("'No Internet Connection' alert displayed while offline: {}", networkErrorAlertShown);
            if (networkErrorAlertShown) {
                webContentPage.dismissNetworkErrorAlert();
            }
        } finally {
            log.info("Disabling Airplane Mode via Settings app");
            settingsPage.disableAirplaneMode();

            log.info("Enabling Wi-Fi via Settings app");
            boolean wifiOnAfterEnable = settingsPage.enableWifi();
            log.info("Wi-Fi on after restore: {}", wifiOnAfterEnable);

            log.info("Reactivating Vivo Control app to verify a stable screen after restoring connectivity");
            DriverManager.activateApp();
            Thread.sleep(2000);
        }

        appReactivatedStably = homePage.isDisplayed();
        log.info("Home screen displayed after restoring connectivity: {}", appReactivatedStably);

        Assert.assertTrue(networkErrorAlertShown,
                "TS-012-05: 'No Internet Connection' alert must be shown while offline, confirming the " +
                "app surfaced the connectivity loss as visible error feedback rather than silently " +
                "swallowing it");

        Assert.assertTrue(appReactivatedStably,
                "TS-012-05: Home screen must be displayed again after Wi-Fi is restored and Airplane " +
                "Mode is disabled, confirming the app reactivated into a stable state");

        log.info("TS-012-05 PASSED");
    }
}
