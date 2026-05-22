package com.vivocontrol.tests.android;

import com.vivocontrol.base.BaseTest;
import com.vivocontrol.pages.android.PhoneLoginPage;
import io.qameta.allure.*;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * SmokeTest — Android
 *
 * Validates that Appium connects, the app launches, and the
 * Phone Login screen is visible. If this passes — the framework is working.
 *
 * Covers: NFT-01 — App does not crash on cold start
 */
@Epic("Vivo Control Android")
@Feature("Smoke — App Launch")
public class SmokeTest extends BaseTest {

    @Test(priority = 1,
          description = "NFT-01: App launches successfully and Phone Login screen is shown")
    @Story("App Cold Start")
    @Severity(SeverityLevel.BLOCKER)
    @Description("Launch the Vivo Control app from scratch. The Phone Login screen must be visible. No crash should occur.")
    public void appLaunchesAndShowsLoginScreen() {
        log.info("Running smoke test — app launch");

        PhoneLoginPage loginPage = new PhoneLoginPage();

        Assert.assertTrue(
                loginPage.isDisplayed(),
                "Phone Login screen should be displayed after app launch"
        );

        log.info("Smoke test passed — app launched successfully and login screen is visible.");
    }
}
