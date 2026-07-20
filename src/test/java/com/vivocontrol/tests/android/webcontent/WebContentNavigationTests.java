package com.vivocontrol.tests.android.webcontent;

import com.vivocontrol.base.BaseTest;
import com.vivocontrol.base.DriverManager;
import com.vivocontrol.pages.android.HomePage;
import com.vivocontrol.pages.android.PhoneLoginPage;
import com.vivocontrol.pages.android.WebContentPage;
import com.vivocontrol.utils.AdbUtil;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.nativekey.AndroidKey;
import io.appium.java_client.android.nativekey.KeyEvent;
import io.qameta.allure.*;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.*;

/**
 * WebContentNavigationTests — Android
 *
 * Tests for US-012 — Web Content Navigation (Hotwire/Turbo).
 *
 * Covers (UI-observable via Appium):
 *   TS-012-01 — Web content loads after authentication with valid token
 *   TS-012-03 — Server-side auth redirect triggers native login flow
 *   TS-012-06 — Offline error screen shown without network
 *   TS-012-07 — Cached content shown when offline if available
 *
 * SKIPPED at runtime — trigger action not yet known:
 *   TS-012-05 — Path config modal rule presents screen as bottom sheet
 *     Reason: which in-app navigation/link maps to a Hotwire "modal" path rule is
 *     not known without source access. Once identified, replace the SkipException
 *     in pathConfigModalRulePresentsAsBottomSheet() with the real navigation step.
 *
 * SKIPPED — not automatable at the Appium / UI layer (per tracker: Unit/Instrumented only):
 *
 *   TS-012-02 — "Session cookie set before first WebView request"
 *     Reason: verifying CookieManagerHelper sets the session cookie before the
 *     WebView's first request requires intercepting CookieManager/network calls
 *     at the app-internals level. There is no UI signal that distinguishes
 *     "cookie set before first request" from "cookie set after" — both render
 *     identically once the page loads successfully (covered by TS-012-01).
 *     Recommended alternative: Android Instrumentation Test asserting
 *     CookieManager.getInstance().getCookie(url) is non-null before the
 *     WebViewClient's first onPageStarted callback.
 *
 *   TS-012-04 — "JavaScript bridge message handled by NativeBridge"
 *     Reason: verifying a JS→Native bridge message was received and handled
 *     requires intercepting the @JavascriptInterface method call itself; there
 *     is no guaranteed observable UI side effect to assert against generically.
 *     Recommended alternative: Unit test invoking NativeBridge's interface
 *     method directly (Robolectric/JVM) and asserting the expected handler runs.
 *
 * PREREQUISITES before running:
 *   1. Verify all locators in WebContentPage via Appium Inspector — none have
 *      been confirmed against a live app session yet.
 *   2. Confirm the entry point / navigation path used in setUp() actually lands
 *      on the VivoWebFragment screen this suite is meant to exercise.
 *
 * GATED OUT of the primary Android regression suite (testng-android.xml) for the
 * reason above — run separately with: mvn test -Dplatform=webcontent
 * (see testng-webcontent.xml). Move it back into testng-android.xml once the
 * PREREQUISITES are satisfied.
 */
@Epic("Vivo Control Android")
@Feature("US-012 — Web Content Navigation (Hotwire/Turbo)")
public class WebContentNavigationTests extends BaseTest {

    private HomePage       homePage;
    private WebContentPage webContentPage;

    // ── Setup ────────────────────────────────────────────────────────────────

    @BeforeClass(alwaysRun = true)
    @Override
    public void setUp() {
        super.setUp();
        homePage       = new HomePage();
        webContentPage = new WebContentPage();
        if (new PhoneLoginPage().isDisplayed(5)) {
            loginToApp();
        }
    }

    @BeforeMethod(alwaysRun = true)
    @Override
    public void resetBeforeEachTest() {
        log.info("Pre-test check — ensuring user is logged in");
        DriverManager.activateApp();
        if (!homePage.isDisplayed() && new PhoneLoginPage().isDisplayed(5)) {
            loginToApp();
        }
    }

    // ── Tests ────────────────────────────────────────────────────────────────

    @Test(priority = 0, groups = "webcontent",
          description = "TS-012-01: Web content loads after authentication with valid token")
    @Story("US-012 Web Content Navigation")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
        "Given the user is authenticated, verify VivoWebFragment loads the home URL and " +
        "web content renders correctly (AC-012-A)."
    )
    public void webContentLoadsAfterAuthentication() {
        log.info("Running TS-012-01");

        Assert.assertTrue(homePage.isDisplayed(), "Precondition failed: Home screen must be visible");

        Assert.assertTrue(
            webContentPage.isWebContentLoaded(),
            "TS-012-01 failed: web content did not render within 15 s after authentication"
        );
        log.info("TS-012-01 PASSED — web content loaded after authentication");
    }

    @Test(priority = 1, groups = "webcontent",
          description = "TS-012-03: Server-side auth redirect triggers native login flow")
    @Story("US-012 Web Content Navigation")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
        "AC-012-C describes a server-side web session expiry redirecting the WebView to the " +
        "login URL, which the app should turn into native navigation to PhoneLoginActivity. " +
        "There's no way to force a server-side web-session expiry from this test without backend " +
        "access, so this clears the locally stored session (same mechanism as TS-008-02) and " +
        "reloads — verifying the same observable end state: the app lands on the native login " +
        "screen rather than showing stale/broken web content."
    )
    public void sessionExpiredRedirectsToLogin() {
        log.info("Running TS-012-03");

        Assert.assertTrue(homePage.isDisplayed(), "Precondition failed: Home screen must be visible");

        // resetApp() clears app data, relaunches, and re-grants runtime permissions —
        // clearing data alone would leave the app re-prompting for permissions on next launch.
        DriverManager.resetApp();

        // Extra safety net: re-grant explicitly in case a permission dialog raced the
        // relaunch and resetApp()'s internal grant ran before the app was ready for it.
        DriverManager.grantRuntimePermissions();

        Assert.assertTrue(
            new PhoneLoginPage().isDisplayed(10),
            "TS-012-03 failed: login screen must appear after session is cleared — " +
            "app should not show stale/broken web content with no valid session"
        );
        log.info("TS-012-03 PASSED — cleared session redirected to native login screen");
    }

    @Test(priority = 2, groups = "webcontent")
    @Story("US-012 Web Content Navigation")
    @Severity(SeverityLevel.NORMAL)
    @Description(
        "TS-012-05: Path config modal rule presents screen as bottom sheet. " +
        "SKIPPED — the specific in-app navigation action that maps to a Hotwire 'modal' " +
        "path-configuration rule is not known without source access."
    )
    public void pathConfigModalRulePresentsAsBottomSheet() {
        throw new SkipException(
            "TS-012-05 SKIPPED — need to identify which in-app navigation/link triggers a " +
            "Hotwire path-configuration 'modal' rule before this can be automated. Once known, " +
            "perform that navigation here and assert webContentPage.isBottomSheetDisplayed()."
        );
    }

    @Test(priority = 3, groups = "webcontent",
          description = "TS-012-06: Offline error screen shown without network")
    @Story("US-012 Web Content Navigation")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
        "Enable airplane mode to cut all network access, then reload the web content screen. " +
        "Verify VivoWebFragment shows an offline error screen (AC-012-D). " +
        "Disable airplane mode in cleanup to restore connectivity for subsequent tests."
    )
    public void offlineErrorScreenShownWithoutNetwork() {
        log.info("Running TS-012-06");

        Assert.assertTrue(homePage.isDisplayed(), "Precondition failed: Home screen must be visible");

        AdbUtil.enableAirplaneMode();
        try { Thread.sleep(1500); } catch (InterruptedException ignored) {}

        try {
            DriverManager.activateApp();

            Assert.assertTrue(
                webContentPage.isOfflineErrorDisplayed(),
                "TS-012-06 failed: offline error screen not shown within 10 s of losing network"
            );
            log.info("TS-012-06 PASSED — offline error screen shown without network");
        } finally {
            AdbUtil.disableAirplaneMode();
            try { Thread.sleep(1500); } catch (InterruptedException ignored) {}
        }
    }

    @Test(priority = 4, groups = "webcontent",
          description = "TS-012-07: Cached content shown when offline if available")
    @Story("US-012 Web Content Navigation")
    @Severity(SeverityLevel.NORMAL)
    @Description(
        "Load web content while online, background the app via the HOME key, then go offline " +
        "and relaunch. If the content was previously cached, the Home screen should still " +
        "appear instead of falling back to an offline error/blank screen."
    )
    public void cachedContentShownWhenOffline() {
        log.info("Running TS-012-07");

        Assert.assertTrue(homePage.isDisplayed(), "Precondition failed: Home screen must be visible");
        Assert.assertTrue(
            webContentPage.isWebContentLoaded(),
            "TS-012-07 precondition failed: web content must load successfully while online " +
            "before it can be cached"
        );

        AndroidDriver android = (AndroidDriver) DriverManager.getDriver();

        log.info("TS-012-07 Step 1 — Backgrounding app via HOME key");
        android.pressKey(new KeyEvent(AndroidKey.HOME));
        try { Thread.sleep(1000); } catch (InterruptedException ignored) {}

        log.info("TS-012-07 Step 2 — Enabling airplane mode while app is backgrounded");
        AdbUtil.enableAirplaneMode();
        try { Thread.sleep(1500); } catch (InterruptedException ignored) {}

        try {
            log.info("TS-012-07 Step 3 — Relaunching app while offline");
            DriverManager.activateApp();

            Assert.assertTrue(
                webContentPage.isWebContentLoaded(),
                "TS-012-07 failed: Hotwire WebView container did not render after relaunching " +
                "offline — either nothing was cached, or the app fell back to an offline " +
                "error/blank screen. (home_navigator_host alone isn't sufficient here — it's " +
                "present even before web content loads.)"
            );
            log.info("TS-012-07 PASSED — cached web content rendered after backgrounding and relaunching offline");
        } finally {
            AdbUtil.disableAirplaneMode();
            try { Thread.sleep(1500); } catch (InterruptedException ignored) {}
        }
    }
}
