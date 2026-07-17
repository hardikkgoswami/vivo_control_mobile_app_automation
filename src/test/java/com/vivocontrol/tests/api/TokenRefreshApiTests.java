package com.vivocontrol.tests.api;

import io.qameta.allure.*;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;

/**
 * TokenRefreshApiTests — API layer
 *
 * Pure REST API automation for US-008 — Token Refresh.
 * Hits the staging server directly using REST Assured — no Appium / device needed.
 *
 * Base URL  : https://staging.vivocontrol.com
 * Auth flow : POST /api/v1/auth/phone        → request OTP
 *             POST /api/v1/auth/phone/verify  → submit OTP → get access_token + refresh_token
 *             POST /api/v1/auth/refresh_token → exchange refresh_token → get new tokens
 *
 * Covers (server-side API contract only — see NOTE below):
 *   TS-008-01 — server contract: invalid token -> 401, refresh -> new token, new token -> 200
 *   TS-008-06 — Refreshed access_token is different from the previous one
 *
 * Covered at Android UI layer (TokenRefreshTests.java) — low-fidelity proxy, see that
 * class's NOTE for caveats:
 *   TS-008-02 — No stored session redirects to login on next launch
 *   TS-008-04 — Session wiped while backgrounded forces login on next cold start
 *
 * SKIPPED — not automatable at either layer (see TokenRefreshTests.java for reasons):
 *   TS-008-03 — Background worker stores refreshed tokens
 *   TS-008-05 — Concurrent 401s produce only one refresh request
 *
 * NOTE on TS-008-01: this test drives the 401 / refresh / retry steps manually via
 * REST Assured. It does NOT exercise the app's own OkHttp interceptor / TokenAuthenticator,
 * so it can pass even if the client's automatic 401-refresh-retry path is broken. It only
 * proves the three server endpoints behave correctly in sequence. Verifying the app's actual
 * automatic refresh/retry requires an instrumentation test against the client code (see the
 * TS-008-05 "SKIPPED" note in TokenRefreshTests.java for the same gap and recommended approach
 * — OkHttp MockWebServer against the app's TokenAuthenticator) — out of scope for this
 * REST Assured API suite, which has no access to app source.
 *
 * NOTE: Update PHONE_NUMBER before running.
 *       Run with: mvn test -Dplatform=refreshtoken  or  mvn test -Dtest=TokenRefreshApiTests
 */
@Epic("Vivo Control API")
@Feature("US-008 — Token Refresh")
public class TokenRefreshApiTests {

    private static final Logger log = LoggerFactory.getLogger(TokenRefreshApiTests.class);

    // ── Config ────────────────────────────────────────────────────────────────
    private static final String BASE_URL      = "https://staging.vivocontrol.com";
    private static final String PHONE_NUMBER  = "+919016813752";   // staging test number with country code

    // Endpoints
    private static final String ENDPOINT_PHONE         = "/api/v1/auth/phone";
    private static final String ENDPOINT_VERIFY        = "/api/v1/auth/phone/verify";
    private static final String ENDPOINT_REFRESH_TOKEN = "/api/v1/auth/refresh_token";

    // Tokens obtained during setup — shared across tests
    private String accessToken;
    private String refreshToken;

    /**
     * Auth response bodies contain OTPs and access/refresh tokens in plaintext —
     * never log or assert with the raw body, only status code and length.
     */
    private static String safeSummary(Response response) {
        return "status=" + response.statusCode() + ", bodyLength=" + response.asString().length() + " chars";
    }

    // ── Setup ────────────────────────────────────────────────────────────────

    @BeforeClass(alwaysRun = true)
    public void setUp() {
        RestAssured.baseURI = BASE_URL;
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();

        log.info("=== API Test Setup — obtaining tokens via OTP login ===");
        obtainTokensViaOtpLogin();
        log.info("Setup complete — accessToken and refreshToken obtained");
    }

    /**
     * Full OTP login flow:
     *   Step 1 — POST /api/v1/auth/phone → triggers OTP SMS
     *   Step 2 — POST /api/v1/auth/phone/verify → submit OTP → get tokens
     *
     * The staging server returns the OTP in the response body (staging-only debug field).
     * Update the field name if the actual response key is different.
     */
    private void obtainTokensViaOtpLogin() {
        // Step 1: request OTP
        log.info("Step 1 — Requesting OTP for phone: {}", PHONE_NUMBER);
        Map<String, String> phoneBody = new HashMap<>();
        phoneBody.put("phone_number", PHONE_NUMBER);

        Response otpResponse = given()
                .contentType(ContentType.JSON)
                .body(phoneBody)
                .when()
                .post(ENDPOINT_PHONE)
                .then()
                .statusCode(200)
                .extract().response();

        log.info("OTP request response: {}", safeSummary(otpResponse));

        // Step 2: submit OTP
        // Staging response: { "success": true, "expires_in": 600, "otp_code": "123456" }
        String otp = otpResponse.jsonPath().getString("otp_code");
        Assert.assertNotNull(otp,
            "Setup failed: 'otp_code' not returned in staging response - " + safeSummary(otpResponse));

        log.info("Step 2 — Submitting OTP (redacted)");
        Map<String, String> verifyBody = new HashMap<>();
        verifyBody.put("phone_number", PHONE_NUMBER);
        verifyBody.put("code",         otp);

        Response tokenResponse = given()
                .contentType(ContentType.JSON)
                .body(verifyBody)
                .when()
                .post(ENDPOINT_VERIFY)
                .then()
                .statusCode(200)
                .extract().response();

        log.info("Verify response: {}", safeSummary(tokenResponse));

        // Verify response shape (confirmed against live staging 2026-07-17):
        // { "success": true, "data": { "token": "...", "refresh_token": "...", ... } }
        // NOTE: the verify endpoint uses "data.token" while /auth/refresh_token uses
        // "data.access_token" (see Step 2 of serverSupportsRefreshAndRetryContract below) —
        // genuinely different field names on the two endpoints, not a typo; both confirmed
        // by a passing end-to-end run of TS-008-01 against staging.
        accessToken  = tokenResponse.jsonPath().getString("data.token");
        refreshToken = tokenResponse.jsonPath().getString("data.refresh_token");

        Assert.assertNotNull(accessToken,
            "Setup failed: 'data.token' not found in verify response - " + safeSummary(tokenResponse));
        Assert.assertNotNull(refreshToken,
            "Setup failed: 'data.refresh_token' not found in verify response - " + safeSummary(tokenResponse));

        log.info("Tokens obtained — accessToken length: {}, refreshToken length: {}",
                accessToken.length(), refreshToken.length());
    }

    // ── Tests ────────────────────────────────────────────────────────────────

    @Test(priority = 0, groups = "api-tokenrefresh",
          description = "TS-008-01 (API contract): server supports 401 -> refresh -> retry sequence")
    @Story("US-008 — Token Refresh")
    @Severity(SeverityLevel.BLOCKER)
    @Description(
        "API CONTRACT TEST — drives the three server endpoints manually; does NOT exercise the " +
        "app's own client-side auto-refresh (OkHttp interceptor / TokenAuthenticator). " +
        "It can pass even if the app's automatic 401-refresh-retry logic is broken. " +
        "Step 1 — Call GET /api/v1/unit with a deliberately invalid Bearer token. " +
        "Expect HTTP 401 (unauthorized). " +
        "Step 2 — Call POST /api/v1/auth/refresh_token with the valid refresh_token. " +
        "Expect HTTP 200 and a new access_token in data.access_token. " +
        "Step 3 — Retry GET /api/v1/unit with the new access_token. " +
        "Expect HTTP 200, confirming the server-side contract for this sequence."
    )
    public void serverSupportsRefreshAndRetryContract() {
        log.info("Running TS-008-01 (API contract) — 401 -> refresh_token -> retry, server-side only");

        // Step 1: call authenticated endpoint with a bad token — expect 401
        log.info("TS-008-01 Step 1 — GET /api/v1/unit with invalid Bearer token");
        Response unauthorizedResponse = given()
                .header("Authorization", "Bearer invalid.access.token.that.will.be.rejected")
                .accept("application/json")
                .when()
                .get("/api/v1/unit")
                .then()
                .extract().response();

        log.info("Step 1 response: {}", safeSummary(unauthorizedResponse));
        Assert.assertEquals(unauthorizedResponse.statusCode(), 401,
            "TS-008-01 Step 1 failed: expected HTTP 401 for invalid Bearer token, got: " +
            safeSummary(unauthorizedResponse));
        log.info("TS-008-01 Step 1 PASSED — server returned 401 for invalid token");

        // Step 2: refresh token to obtain a new access_token
        log.info("TS-008-01 Step 2 — POST {} to obtain new access_token", ENDPOINT_REFRESH_TOKEN);
        Map<String, String> body = new HashMap<>();
        body.put("refresh_token", refreshToken);

        Response refreshResponse = given()
                .contentType(ContentType.JSON)
                .body(body)
                .when()
                .post(ENDPOINT_REFRESH_TOKEN)
                .then()
                .extract().response();

        log.info("Step 2 response: {}", safeSummary(refreshResponse));
        Assert.assertEquals(refreshResponse.statusCode(), 200,
            "TS-008-01 Step 2 failed: refresh endpoint should return 200, " +
            "got: " + refreshResponse.statusCode());

        String newAccessToken = refreshResponse.jsonPath().getString("data.access_token");
        Assert.assertNotNull(newAccessToken,
            "TS-008-01 Step 2 failed: 'data.access_token' missing from refresh response");
        log.info("TS-008-01 Step 2 PASSED — new access_token obtained (length: {})", newAccessToken.length());

        // Update stored tokens for subsequent tests
        accessToken  = newAccessToken;
        refreshToken = refreshResponse.jsonPath().getString("data.refresh_token");

        // Step 3: retry original request with the new access_token — expect 200
        log.info("TS-008-01 Step 3 — retrying GET /api/v1/unit with new access_token");
        Response retryResponse = given()
                .header("Authorization", "Bearer " + accessToken)
                .accept("application/json")
                .when()
                .get("/api/v1/unit")
                .then()
                .extract().response();

        log.info("Step 3 response: {}", safeSummary(retryResponse));
        Assert.assertEquals(retryResponse.statusCode(), 200,
            "TS-008-01 Step 3 failed: retry with new access_token should return 200, got: " +
            safeSummary(retryResponse));
        log.info("TS-008-01 PASSED — 401 triggered refresh; retry with new token succeeded (HTTP 200)");
    }

    @Test(priority = 1, groups = "api-tokenrefresh",
          dependsOnMethods = "serverSupportsRefreshAndRetryContract",
          description = "TS-008-06 (API): Refreshed access_token is different from the previous one")
    @Story("US-008 — Token Refresh")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
        "Call POST /api/v1/auth/refresh_token using the current refresh_token and Bearer access_token. " +
        "Verify the server returns HTTP 200 and the new access_token in the response " +
        "is NOT the same as the Bearer token sent in the request — confirming a fresh token is issued."
    )
    public void refreshedAccessTokenIsDifferentFromPrevious() {
        log.info("Running TS-008-06 (API) — POST {} and compare old vs new access_token", ENDPOINT_REFRESH_TOKEN);

        String oldAccessToken = accessToken;

        Map<String, String> body = new HashMap<>();
        body.put("refresh_token", refreshToken);

        Response response = given()
                .header("Authorization", "Bearer " + accessToken)
                .contentType(ContentType.JSON)
                .body(body)
                .when()
                .post(ENDPOINT_REFRESH_TOKEN)
                .then()
                .extract().response();

        log.info("Refresh response: {}", safeSummary(response));

        Assert.assertEquals(response.statusCode(), 200,
            "TS-008-06 Step 1 failed: expected HTTP 200 - got: " + response.statusCode());

        String newAccessToken = response.jsonPath().getString("data.access_token");
        Assert.assertNotNull(newAccessToken,
            "TS-008-06 Step 2 failed: 'data.access_token' missing from response");

        Assert.assertNotEquals(newAccessToken, oldAccessToken,
            "TS-008-06 Step 3 failed: new access_token must be different from the previous Bearer token - " +
            "server should always issue a fresh token on refresh");

        accessToken  = newAccessToken;
        refreshToken = response.jsonPath().getString("data.refresh_token");

        log.info("TS-008-06 PASSED — new access_token is different from the old Bearer token");
    }

}
