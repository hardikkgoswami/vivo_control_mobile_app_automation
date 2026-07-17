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
 * SignOutApiTests — API layer
 *
 * Pure REST API automation for US-004 — Logout.
 * Hits the staging server directly using REST Assured — no Appium / device needed.
 * Same structure/pattern as TokenRefreshApiTests.java (US-008).
 *
 * Covers:
 *   TS-004-03 — After logout, attempt API call with old token → 401 response
 *
 * This is the highest-fidelity check available for AC-004-A's "clears access and
 * refresh tokens" / "sends POST /api/v1/auth/sign_out" behavior: it proves the server
 * actually invalidates the token on sign-out, rather than just observing that the iOS
 * UI navigated away (see SignOutTests.java for the UI-level proxy of that).
 *
 * NOT covered — TS-004-04 (device unregistered from backend): no known endpoint exists
 * to verify device-registry state from the client (same gap Android's SignOutTests
 * documents for its TS-009-04). Nothing to assert against until one surfaces.
 *
 * NOTE: Update PHONE_NUMBER before running if the staging test number changes.
 *       Run with: mvn test -Dplatform=signout  or  mvn test -Dtest=SignOutApiTests
 */
@Epic("Vivo Control API")
@Feature("US-004 — Logout")
public class SignOutApiTests {

    private static final Logger log = LoggerFactory.getLogger(SignOutApiTests.class);

    // ── Config ────────────────────────────────────────────────────────────────
    private static final String BASE_URL     = "https://staging.vivocontrol.com";
    private static final String PHONE_NUMBER = "+919016813752";   // staging test number with country code

    // Endpoints
    private static final String ENDPOINT_PHONE  = "/api/v1/auth/phone";
    private static final String ENDPOINT_VERIFY = "/api/v1/auth/phone/verify";
    private static final String ENDPOINT_SIGN_OUT = "/api/v1/auth/sign_out";
    private static final String ENDPOINT_PROTECTED = "/api/v1/unit";

    private String accessToken;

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

        log.info("=== API Test Setup — obtaining access token via OTP login ===");
        obtainAccessTokenViaOtpLogin();
        log.info("Setup complete — accessToken obtained");
    }

    /**
     * Full OTP login flow:
     *   Step 1 — POST /api/v1/auth/phone → triggers OTP SMS
     *   Step 2 — POST /api/v1/auth/phone/verify → submit OTP → get access token
     *
     * The staging server returns the OTP in the response body (staging-only debug field).
     */
    private void obtainAccessTokenViaOtpLogin() {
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

        String otp = otpResponse.jsonPath().getString("otp_code");
        Assert.assertNotNull(otp,
            "Setup failed: 'otp_code' not returned in staging response - " + safeSummary(otpResponse));

        log.info("Step 2 — Submitting OTP (redacted)");
        Map<String, String> verifyBody = new HashMap<>();
        verifyBody.put("phone_number", PHONE_NUMBER);
        verifyBody.put("code", otp);

        Response tokenResponse = given()
                .contentType(ContentType.JSON)
                .body(verifyBody)
                .when()
                .post(ENDPOINT_VERIFY)
                .then()
                .statusCode(200)
                .extract().response();

        log.info("Verify response: {}", safeSummary(tokenResponse));

        accessToken = tokenResponse.jsonPath().getString("data.token");
        Assert.assertNotNull(accessToken,
            "Setup failed: 'data.token' not found in verify response - " + safeSummary(tokenResponse));

        log.info("Access token obtained — length: {}", accessToken.length());
    }

    // ── Tests ────────────────────────────────────────────────────────────────

    @Test(priority = 0, groups = "api-signout",
          description = "TS-004-03: After logout, attempt API call with old token → 401 response")
    @Story("US-004 — Logout")
    @Severity(SeverityLevel.BLOCKER)
    @Description(
        "AC-004-A: Step 1 — confirm the access token works by calling GET /api/v1/unit, expect 200. " +
        "Step 2 — call POST /api/v1/auth/sign_out with that token to log out server-side. " +
        "Step 3 — retry GET /api/v1/unit with the SAME now-signed-out token. Expect HTTP 401, " +
        "proving the server actually invalidates the token on sign-out rather than just the " +
        "client discarding it locally."
    )
    public void oldTokenRejectedAfterSignOut() {
        log.info("Running TS-004-03 — sign out, then confirm the old token is rejected");

        log.info("TS-004-03 Step 1 — confirm token is valid before sign-out");
        Response beforeResponse = given()
                .header("Authorization", "Bearer " + accessToken)
                .accept("application/json")
                .when()
                .get(ENDPOINT_PROTECTED)
                .then()
                .extract().response();

        log.info("Step 1 response: {}", safeSummary(beforeResponse));
        Assert.assertEquals(beforeResponse.statusCode(), 200,
            "TS-004-03 Step 1 failed: token should be valid before sign-out, got: " +
            safeSummary(beforeResponse));

        log.info("TS-004-03 Step 2 — POST {} to sign out", ENDPOINT_SIGN_OUT);
        Response signOutResponse = given()
                .header("Authorization", "Bearer " + accessToken)
                .accept("application/json")
                .when()
                .post(ENDPOINT_SIGN_OUT)
                .then()
                .extract().response();

        log.info("Step 2 response: {}", safeSummary(signOutResponse));
        Assert.assertTrue(signOutResponse.statusCode() == 200 || signOutResponse.statusCode() == 204,
            "TS-004-03 Step 2 failed: sign_out should return 200/204, got: " +
            safeSummary(signOutResponse));

        log.info("TS-004-03 Step 3 — retry GET {} with the now-signed-out token", ENDPOINT_PROTECTED);
        Response afterResponse = given()
                .header("Authorization", "Bearer " + accessToken)
                .accept("application/json")
                .when()
                .get(ENDPOINT_PROTECTED)
                .then()
                .extract().response();

        log.info("Step 3 response: {}", safeSummary(afterResponse));
        Assert.assertEquals(afterResponse.statusCode(), 401,
            "TS-004-03 Step 3 failed: old token must be rejected (401) after sign-out, got: " +
            safeSummary(afterResponse));

        log.info("TS-004-03 PASSED — old token rejected with 401 after sign-out");
    }
}
