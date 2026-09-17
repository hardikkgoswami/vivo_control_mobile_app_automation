package com.vivocontrol.tests.ios.networkerror;

import com.vivocontrol.base.DriverManager;
import com.vivocontrol.base.IOSBaseTest;
import com.vivocontrol.pages.ios.HomePage;
import com.vivocontrol.pages.ios.PhoneLoginPage;
import com.vivocontrol.pages.ios.SettingsPage;
import com.vivocontrol.pages.ios.WebContentPage;
import io.qameta.allure.*;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;

/**
 * NetworkErrorHandlingTests — iOS
 *
 * Test suite for US-015 — Network Error Handling (P7).
 *
 * Covers:
 *   TS-015-02 — API contract: invalid access token -> 401, refresh with an invalid
 *               refresh_token also fails -> 401
 *   TS-015-03 — Device offline → offline message shown, action blocked
 *   TS-015-04 — Network recovers → pending action can be retried
 *   TS-015-05 — API contract: malformed request triggers a safe 5xx, no leaked
 *               stack trace / internal exception detail
 *
 * TS-015-02 and TS-015-05 are pure REST Assured calls against
 * https://staging.vivocontrol.com — neither touches the iOS driver at all. They're kept
 * in this class (rather than a separate API-only class like TokenRefreshApiTests) at the
 * user's explicit request to group all US-015 coverage in one file; the trade-off,
 * called out and accepted: this class's @BeforeClass starts a real iOS/Appium session
 * for every test in it, so both API tests now require a connected device + WDA session
 * to run even though their own logic never uses one — neither runs standalone the way
 * TokenRefreshApiTests does for US-008.
 * NOTE on TS-015-02 scope: proves only the server-side half of TS-015-02/AC-015-B. Does
 * NOT exercise the app's own client-side redirect-to-login behavior — no way to force
 * the app's real, stored refresh_token into a rejected state from outside the app.
 * NOTE on TS-015-05 scope: proves only that the server returns a real 5xx with no
 * leaked stack trace for a malformed request. Does NOT prove the app's own UI shows a
 * friendly message — the malformed body used to trigger the 500 (phone_number as an
 * array) isn't something the real app would ever construct, so there's no way to drive
 * the app into this exact state and observe its rendered UI.
 *
 * TS-015-03/04 are proven in a single continuous flow (go offline, assert; restore,
 * assert) rather than two independent test methods, so the connectivity state
 * transition happens exactly once per run — matching how TS-005-06
 * (DoorZoneUnlockTests) and TS-012-05 (AuthenticatedWebViewLoadingTests) are already
 * structured.
 *
 * "Network-dependent action" chosen for TS-015-03/04: the Home screen's authenticated
 * WebView content (welcome text, Unit 1, Front Door) — the same action TS-012-05
 * already proved offline handling for (confirmed live 2026-08-10), reused here as its
 * own standalone US-015 deliverable rather than folded into the WebView loading suite.
 * Chosen over the door-unlock-during-call flow (TS-005-06) because it needs no call
 * setup — just an authenticated Home screen — and TS-005-06 already covers the
 * call-specific case.
 *
 * TS-015-04's "retry" is the WebView's own reload once the app is reactivated after
 * connectivity is restored — there is no separate manual "Retry" button anywhere in
 * this app (none found in any iOS page object), so recovery is proven by asserting
 * the exact content that was blocked while offline (Unit 1, Front Door, welcome text)
 * successfully renders once back online, not just that Home's static logo reappears.
 *
 * Reuses the exact SettingsPage Airplane-Mode + Wi-Fi-off toggle proven in
 * DoorZoneUnlockTests (TS-005-06) and AuthenticatedWebViewLoadingTests (TS-012-05) —
 * not `mobile: setConnectivity`, which fails on this real device without a
 * networkextension entitlement — and the same CONFIRMED "No Internet Connection"
 * native alert locator. Carries the same WDA-tunnel requirement as both: disabling
 * Wi-Fi mid-test over a Wi-Fi-based WDA connection kills the Appium session itself
 * before the finally block can restore connectivity, so this test self-skips unless
 * ios.wda.url points at a USB/iproxy tunnel (localhost/127.0.0.1).
 */
@Epic("Vivo Control iOS")
@Feature("US-015 — Network Error Handling")
public class NetworkErrorHandlingTests extends IOSBaseTest {

    private static final String API_BASE_URL             = "https://staging.vivocontrol.com";
    private static final String ENDPOINT_PROTECTED        = "/api/v1/unit";
    private static final String ENDPOINT_REFRESH_TOKEN    = "/api/v1/auth/refresh_token";
    private static final String ENDPOINT_PHONE            = "/api/v1/auth/phone";

    private HomePage       homePage;
    private WebContentPage webContentPage;
    private SettingsPage   settingsPage;

    private static String safeApiSummary(Response response) {
        return "status=" + response.statusCode() + ", bodyLength=" + response.asString().length() + " chars";
    }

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

    // ── TS-015-02 ────────────────────────────────────────────────────────────

    @Test(priority = 0, groups = "api-networkerror",
          description = "TS-015-02 (API contract): 401 on invalid access token, and refresh with an invalid refresh_token also fails")
    @Story("US-015 — Network Error Handling")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
        "API CONTRACT TEST — proves the server-side half of TS-015-02/AC-015-B only. Does NOT " +
        "exercise the app's own client-side redirect-to-login behavior. " +
        "Step 1 — Call GET /api/v1/unit with a deliberately invalid Bearer token. Expect HTTP 401. " +
        "Step 2 — Call POST /api/v1/auth/refresh_token with a deliberately invalid refresh_token. " +
        "Expect HTTP 401, confirming the server rejects a bad refresh attempt rather than silently " +
        "issuing new tokens."
    )
    public void refreshFailsWithInvalidRefreshToken() {
        log.info("Running TS-015-02 (API contract) — 401 on bad access token, refresh with bad refresh_token also fails");

        RestAssured.baseURI = API_BASE_URL;

        // Step 1: call authenticated endpoint with a bad access token — expect 401
        log.info("TS-015-02 Step 1 — GET {} with invalid Bearer token", ENDPOINT_PROTECTED);
        Response unauthorizedResponse = given()
                .header("Authorization", "Bearer invalid.access.token.that.will.be.rejected")
                .accept("application/json")
                .when()
                .get(ENDPOINT_PROTECTED)
                .then()
                .extract().response();

        log.info("Step 1 response: {}", safeApiSummary(unauthorizedResponse));
        Assert.assertEquals(unauthorizedResponse.statusCode(), 401,
            "TS-015-02 Step 1 failed: expected HTTP 401 for invalid Bearer token, got: " +
            safeApiSummary(unauthorizedResponse));
        log.info("TS-015-02 Step 1 PASSED — server returned 401 for invalid access token");

        // Step 2: attempt refresh with an invalid refresh_token — expect 401, not a new token pair
        log.info("TS-015-02 Step 2 — POST {} with invalid refresh_token", ENDPOINT_REFRESH_TOKEN);
        Map<String, String> body = new HashMap<>();
        body.put("refresh_token", "this.is.not.a.valid.refresh.token");

        Response refreshResponse = given()
                .contentType(ContentType.JSON)
                .body(body)
                .when()
                .post(ENDPOINT_REFRESH_TOKEN)
                .then()
                .extract().response();

        log.info("Step 2 response: {}", safeApiSummary(refreshResponse));
        Assert.assertEquals(refreshResponse.statusCode(), 401,
            "TS-015-02 Step 2 failed: refresh with an invalid refresh_token should return 401, " +
            "got: " + safeApiSummary(refreshResponse));
        log.info("TS-015-02 PASSED — 401 on bad access token; refresh attempt with bad refresh_token also rejected (401)");
    }

    // ── TS-015-03 + TS-015-04 ────────────────────────────────────────────────

    @Test(priority = 1,
          description = "TS-015-03 + TS-015-04: offline blocks action with a visible message; " +
                        "restoring connectivity lets it succeed")
    @Story("US-015 — Network Error Handling")
    @Severity(SeverityLevel.NORMAL)
    @Description("TS-015-03 (AC-015-C UI half): with the device offline, confirm the 'No Internet " +
                 "Connection' alert appears when the app tries to load its network-dependent Home " +
                 "content. TS-015-04: after restoring connectivity and reactivating the app, confirm " +
                 "the same content (welcome text, Unit 1, Front Door) that was blocked now loads " +
                 "successfully — proving the pending load can be retried, not just that the app " +
                 "returns to a stable screen. Self-skips unless ios.wda.url is a USB/iproxy tunnel.")
    public void offlineBlocksActionThenRecoversOnReconnect() throws InterruptedException {
        log.info("Running TS-015-03 + TS-015-04");

        String wdaUrl = config.iosWdaUrl();
        if (!wdaUrl.contains("localhost") && !wdaUrl.contains("127.0.0.1")) {
            throw new SkipException(
                "TS-015-03/04 SKIPPED — ios.wda.url (" + wdaUrl + ") is a Wi-Fi IP, not a USB/iproxy " +
                "tunnel. This test disables Wi-Fi mid-test; over a Wi-Fi WDA connection that kills " +
                "the Appium session itself, so the finally block that restores connectivity never " +
                "runs and the device is left stranded offline. Run `iproxy 8100:8100 -u <udid>` and " +
                "set ios.wda.url=http://localhost:8100 to enable this test."
            );
        }

        Assert.assertTrue(homePage.isDisplayed(),
                "TS-015-03/04 precondition failed: Home screen not visible — app must be logged in");

        boolean networkErrorAlertShown = false;

        try {
            log.info("TS-015-03 — Enabling Airplane Mode via Settings app");
            settingsPage.enableAirplaneMode();
            Thread.sleep(2000);
            Assert.assertTrue(settingsPage.isAirplaneModeOn(),
                    "TS-015-03 precondition failed: Airplane Mode did not actually turn on — " +
                    "the rest of this test proves nothing if this isn't true first");

            log.info("TS-015-03 — Disabling Wi-Fi via Settings app");
            boolean wifiOnAfterDisable = settingsPage.disableWifi();
            Assert.assertFalse(wifiOnAfterDisable,
                    "TS-015-03 precondition failed: Wi-Fi did not actually turn off — " +
                    "the rest of this test proves nothing if this isn't true first");

            log.info("TS-015-03 — Reactivating Vivo Control app to attempt the blocked action");
            DriverManager.activateApp();
            Thread.sleep(2000);

            networkErrorAlertShown = webContentPage.isNetworkErrorAlertDisplayed();
            log.info("TS-015-03 — 'No Internet Connection' alert displayed while offline: {}", networkErrorAlertShown);
            if (networkErrorAlertShown) {
                webContentPage.dismissNetworkErrorAlert();
            }
        } finally {
            log.info("TS-015-04 — Disabling Airplane Mode via Settings app");
            settingsPage.disableAirplaneMode();

            log.info("TS-015-04 — Enabling Wi-Fi via Settings app");
            boolean wifiOnAfterEnable = settingsPage.enableWifi();
            log.info("TS-015-04 — Wi-Fi on after restore: {}", wifiOnAfterEnable);

            log.info("TS-015-04 — Reactivating Vivo Control app to retry the blocked action");
            DriverManager.activateApp();
            Thread.sleep(2000);
        }

        Assert.assertTrue(networkErrorAlertShown,
                "TS-015-03: 'No Internet Connection' alert must be shown while offline, confirming the " +
                "app surfaced the connectivity loss as visible error feedback and blocked the action " +
                "rather than silently failing");

        boolean welcomeTextLoaded = webContentPage.isWebContentLoaded();
        boolean unitLoaded        = webContentPage.isUnitDisplayed();
        boolean frontDoorLoaded   = webContentPage.isFrontDoorDisplayed();
        log.info("TS-015-04 — content reloaded after reconnect: welcomeText={}, unit={}, frontDoor={}",
                welcomeTextLoaded, unitLoaded, frontDoorLoaded);

        Assert.assertTrue(welcomeTextLoaded && unitLoaded && frontDoorLoaded,
                "TS-015-04: the same content blocked while offline (welcome text, Unit 1, Front Door) " +
                "must successfully load after connectivity is restored, proving the pending action " +
                "was retried and succeeded rather than staying stuck in its failed state");

        log.info("TS-015-03 + TS-015-04 PASSED");
    }

    // ── TS-015-05 ────────────────────────────────────────────────────────────

    @Test(priority = 2, groups = "api-networkerror",
          description = "TS-015-05 (API contract): malformed request is rejected, not a leaked stack trace")
    @Story("US-015 — Network Error Handling")
    @Severity(SeverityLevel.NORMAL)
    @Description(
        "API CONTRACT TEST — proves the server-side half of TS-015-05 only: that a genuinely " +
        "malformed request (wrong JSON type for phone_number — an array where a string is expected) " +
        "is rejected with a 4xx/5xx, and the response body is a safe generic error page — no stack " +
        "trace or internal exception detail leaked. Asserts >=400 rather than a specific status " +
        "range on purpose: the endpoint currently returns a 5xx for this malformed input, which is " +
        "itself a latent bug (malformed client input should be a 400, not a server error) — worth " +
        "filing separately, but NOT something this test should encode as the required contract, or " +
        "hardening the endpoint to validate properly and return 400 would turn this test red for " +
        "the server doing the right thing. Confirmed reproducible 3/3 live attempts before writing " +
        "this test. Does NOT prove the app's own UI shows a friendly message for this response: this " +
        "exact malformed body isn't something the real app would ever construct itself (it always " +
        "sends phone_number as a string), so there's no way to drive the app into this exact state " +
        "and observe its rendered UI. " +
        "Step 1 — POST /api/v1/auth/phone with phone_number as an array instead of a string. " +
        "Expect the request to be rejected (HTTP >=400). Step 2 — confirm the response body " +
        "contains no stack trace or raw exception class name, regardless of status code."
    )
    public void malformedRequestTriggersSafeServerError() {
        log.info("Running TS-015-05 (API contract) — malformed phone_number is safely rejected");

        RestAssured.baseURI = API_BASE_URL;

        Map<String, Object> body = new HashMap<>();
        body.put("phone_number", new int[]{1, 2, 3});

        Response response = given()
                .contentType(ContentType.JSON)
                .body(body)
                .when()
                .post(ENDPOINT_PHONE)
                .then()
                .extract().response();

        log.info("Response: {}", safeApiSummary(response));
        Assert.assertTrue(response.statusCode() >= 400,
            "TS-015-05 Step 1 failed: expected the malformed phone_number request to be rejected " +
            "(HTTP >=400), got: " + safeApiSummary(response));
        log.info("TS-015-05 Step 1 PASSED — server rejected malformed phone_number with HTTP {}", response.statusCode());

        String responseBody = response.asString().toLowerCase();
        boolean leaksInternals = responseBody.contains("stacktrace") || responseBody.contains("stack trace")
                || responseBody.contains("exception") || responseBody.contains("traceback")
                || responseBody.contains(".rb:") || responseBody.contains("at com.")
                || responseBody.contains("nomethoderror") || responseBody.contains("typeerror");
        log.info("TS-015-05 Step 2 — response body length: {} chars, leaks internal detail: {}",
                response.asString().length(), leaksInternals);

        Assert.assertFalse(leaksInternals,
            "TS-015-05 Step 2 failed: rejected-request response body appears to leak internal " +
            "implementation detail (stack trace/exception class name) instead of showing a safe " +
            "generic error");

        log.info("TS-015-05 PASSED — malformed request rejected with HTTP {} and no leaked internal detail",
                response.statusCode());
    }

}
