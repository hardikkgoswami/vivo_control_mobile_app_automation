package com.vivocontrol.tests.android.tokenrefresh;

import com.vivocontrol.base.BaseTest;
import com.vivocontrol.base.ChromeDriverManager;
import com.vivocontrol.base.DriverManager;
import com.vivocontrol.pages.android.HomePage;
import com.vivocontrol.pages.android.PhoneLoginPage;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.nativekey.AndroidKey;
import io.appium.java_client.android.nativekey.KeyEvent;
import io.qameta.allure.*;
import org.testng.Assert;
import org.testng.ITestResult;
import org.testng.annotations.*;

import java.util.List;
import java.util.Map;

/**
 * TokenRefreshTests — Android (Appium / UI layer)
 *
 * Tests for US-008 — Token Refresh (Foreground & Background).
 *
 * Covered here (UI-observable outcomes via Appium) — LOW-FIDELITY PROXY, see NOTE below:
 *   TS-008-02 — No stored session redirects to login on next launch
 *   TS-008-04 — Session wiped while backgrounded forces login on next cold start
 *
 * Covered at API layer (TokenRefreshApiTests.java — REST Assured, no device needed):
 *   TS-008-01 — 401 triggers token refresh and retries original request
 *   TS-008-06 — Refreshed access_token is different from the previous one
 *
 * NOTE on TS-008-02 / TS-008-04 fidelity: both tests use `mobile: clearApp` (see
 * clearStoredTokens()) to wipe ALL app data — SharedPreferences, databases, WebView
 * localStorage, and cookies — before relaunching. That proves the app enforces login
 * when NO session data exists at all. It does NOT simulate an actual expired/rejected
 * refresh token, and it does NOT simulate a background-refresh failure: in both cases
 * the client's stored tokens are preserved in a real scenario, and it's the server
 * rejecting a still-present refresh_token that must trigger the logout transition.
 * A client that redirects correctly on empty storage could still be completely broken
 * at handling a rejected refresh, and these two tests would not catch that.
 * Recommended alternative: induce the actual refresh failure while preserving client
 * state — either (a) a backend/test hook that revokes the specific refresh_token the
 * device is holding, or (b) route the device through a controlled proxy that returns
 * 401 only for POST /api/v1/auth/refresh_token — then assert the logout transition.
 * Neither hook is confirmed to exist in this environment yet; until one does, these
 * two tests stay as the documented lower-fidelity proxy.
 *
 * SKIPPED — not automatable at the Appium / UI layer:
 *
 *   TS-008-03 — "Background worker stores refreshed tokens"
 *     Reason: Verifying that WorkManager writes the new access_token and refresh_token
 *     back to the app's token store after a successful background refresh requires
 *     reading internal SharedPreferences or a Room database at the moment the worker
 *     completes. Appium/UiAutomator2 has no API to inspect in-process memory or
 *     WorkManager task state — there is no UI surface that reflects this write.
 *     Recommended alternative: Android Instrumentation Test with WorkManagerTestInitHelper
 *     + a mock token store (Mockito) to assert the stored values after the worker runs.
 *
 *   TS-008-05 — "Concurrent 401s produce only one refresh request"
 *     Reason: Verifying that multiple simultaneous HTTP 401 responses result in exactly
 *     one outgoing refresh request (and that all queued requests retry with the new token)
 *     requires inspecting the OkHttp interceptor / TokenAuthenticator at the network layer.
 *     There is no visible UI event that distinguishes one refresh call from two.
 *     Recommended alternative: Unit test with OkHttp MockWebServer to count outgoing
 *     requests and assert the refresh endpoint is called exactly once under concurrent 401s.
 */
@Epic("Vivo Control Android")
@Feature("US-008 — Token Refresh")
public class TokenRefreshTests extends BaseTest {

    private HomePage homePage;

    // ── Setup / Teardown ─────────────────────────────────────────────────────

    @BeforeClass(alwaysRun = true)
    @Override
    public void setUp() {
        super.setUp();
        homePage = new HomePage();
    }

    @BeforeMethod(alwaysRun = true)
    @Override
    public void resetBeforeEachTest() {
        DriverManager.activateApp();
        if (new PhoneLoginPage().isDisplayed(5)) {
            log.info("Login screen detected — logging in before test");
            loginToApp();
        }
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

    // ── Automatable Tests ────────────────────────────────────────────────────

    @Test(priority = 0, groups = "tokenrefresh",
          description = "TS-008-02 (proxy): No stored session redirects to login on next launch")
    @Story("US-008 Token Refresh")
    @Severity(SeverityLevel.BLOCKER)
    @Description(
        "LOW-FIDELITY PROXY — wipes all app data via mobile: clearApp rather than rejecting " +
        "a still-present refresh_token server-side; see the class-level NOTE for why this is " +
        "not equivalent to a genuinely expired refresh token. " +
        "Terminate and relaunch the app. The app must show PhoneLoginActivity — " +
        "confirming it detected no valid session and redirected to login."
    )
    public void noStoredSessionRedirectsToLogin() throws InterruptedException {
        log.info("Running TS-008-02 (proxy — no stored session, not a genuine expired-token scenario)");

        AndroidDriver android = (AndroidDriver) DriverManager.getDriver();

        Assert.assertTrue(
                homePage.isDisplayed(10),
                "TS-008-02: precondition — user must be on Home screen before token clearing"
        );

        log.info("TS-008-02: Wiping all app data via mobile: clearApp (proxy for 'no session')");
        clearStoredTokens(android);

        android.terminateApp(config.appPackage());
        Thread.sleep(2000);
        android.activateApp(config.appPackage());

        Assert.assertTrue(
                new PhoneLoginPage().isDisplayed(10),
                "TS-008-02: login screen must appear after session tokens are cleared"
        );
        Assert.assertFalse(
                homePage.isDisplayed(),
                "TS-008-02: home screen must NOT appear — no valid session should remain"
        );

        log.info("TS-008-02 PASSED");
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test(priority = 1, groups = "tokenrefresh",
          description = "TS-008-04 (proxy): Session wiped while backgrounded forces login on next cold start")
    @Story("US-008 Token Refresh")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
        "LOW-FIDELITY PROXY — wipes all app data via mobile: clearApp while the app is " +
        "backgrounded, rather than a real background-refresh failure (server rejecting a " +
        "still-present refresh_token); see the class-level NOTE for why this is not equivalent. " +
        "Background the app (HOME press), then wipe all app data. Cold-kill and relaunch the app. " +
        "The app must show PhoneLoginActivity on next launch — confirming the app enforces " +
        "sign-out on the next cold start when no session data exists."
    )
    public void sessionWipedInBackgroundForcesLoginOnNextLaunch() throws InterruptedException {
        log.info("Running TS-008-04 (proxy — session wiped while backgrounded, not a genuine refresh failure)");

        AndroidDriver android = (AndroidDriver) DriverManager.getDriver();

        Assert.assertTrue(
                homePage.isDisplayed(10),
                "TS-008-04: precondition — user must be on Home screen"
        );

        log.info("TS-008-04: Sending app to background to simulate active background worker state");
        android.pressKey(new KeyEvent(AndroidKey.HOME));
        Thread.sleep(1500);

        log.info("TS-008-04: Wiping all app data via mobile: clearApp while backgrounded (proxy)");
        clearStoredTokens(android);
        Thread.sleep(2000);

        log.info("TS-008-04: Cold-killing app to trigger next-launch check");
        android.terminateApp(config.appPackage());
        Thread.sleep(2000);
        android.activateApp(config.appPackage());

        Assert.assertTrue(
                new PhoneLoginPage().isDisplayed(10),
                "TS-008-04: login screen must appear on next launch after background refresh failure"
        );
        Assert.assertFalse(
                homePage.isDisplayed(),
                "TS-008-04: home screen must NOT appear — session should be signed out"
        );
        log.info("TS-008-04 PASSED");
    }

    // ── Private Helpers ──────────────────────────────────────────────────────

    /**
     * Clears ALL app data via mobile: clearApp, then re-grants runtime permissions.
     *
     * The app is a Hotwire/WebView hybrid — auth tokens are held in the WebView's
     * localStorage and cookies (WorkOS session), not in Android SharedPreferences.
     * mobile: clearApp wipes SharedPreferences, databases, WebView localStorage, and
     * cookies in one shot, but it also resets all runtime permissions. Re-granting them
     * here matches what DriverManager.grantRuntimePermissions() does on every fresh launch,
     * so the app does not present permission dialogs on the next activateApp() call.
     *
     * Using Appium mobile commands instead of ADB shell so this works on cloud device
     * farms (BrowserStack, LambdaTest) as well as local devices.
     */
    private void clearStoredTokens(AndroidDriver android) {
        String pkg = config.appPackage();

        android.executeScript("mobile: clearApp", Map.of("appId", pkg));
        log.info("All app data cleared via mobile: clearApp — WebView session and tokens wiped");

        android.executeScript("mobile: changePermissions", Map.of(
            "action", "grant",
            "appPackage", pkg,
            "permissions", List.of(
                "android.permission.CAMERA",
                "android.permission.RECORD_AUDIO",
                "android.permission.READ_MEDIA_IMAGES",
                "android.permission.READ_MEDIA_VIDEO",
                "android.permission.READ_EXTERNAL_STORAGE",
                "android.permission.WRITE_EXTERNAL_STORAGE",
                "android.permission.BLUETOOTH_SCAN",
                "android.permission.BLUETOOTH_CONNECT",
                "android.permission.BLUETOOTH_ADVERTISE",
                "android.permission.NEARBY_WIFI_DEVICES",
                "android.permission.CALL_PHONE",
                "android.permission.READ_PHONE_STATE"
            )
        ));
        log.info("Runtime permissions re-granted after mobile: clearApp");
    }
}
