package com.vivocontrol.base;

import com.vivocontrol.pages.ios.HomePage;
import com.vivocontrol.pages.ios.PhoneLoginOtpPage;
import com.vivocontrol.pages.ios.PhoneLoginPage;
import io.appium.java_client.ios.IOSDriver;
import org.testng.Assert;

import java.util.Map;

/**
 * IOSBaseTest
 *
 * Extends BaseTest with iOS-specific helpers.
 * All iOS test classes extend this instead of touching BaseTest directly.
 *
 * - loginToApp()     : full login using iOS page objects (overrides the Android version)
 * - setConnectivity(): toggle Wi-Fi / cellular / airplane mode via mobile:setConnectivity
 */
public class IOSBaseTest extends BaseTest {

    @Override
    protected void loginToApp() {
        log.info("iOS login — phone: {}", config.testPhoneValid());

        PhoneLoginPage loginPage = new PhoneLoginPage();
        loginPage.enterPhoneNumber(config.testPhoneValid());
        loginPage.tapSendCode();

        PhoneLoginOtpPage otpPage = new PhoneLoginOtpPage();
        Assert.assertTrue(otpPage.isStagingOtpAlertDisplayed(),
                "Staging OTP alert must appear after Send Code");

        String otp = otpPage.getStagingOtpAlertText().replace("Staging OTP: ", "").trim();
        log.info("Using staging OTP: {}", otp);
        otpPage.dismissStagingOtpAlert();
        otpPage.enterOtp(otp);

        Assert.assertTrue(new HomePage().isDisplayed(),
                "Home screen must appear after successful OTP verification");
        log.info("iOS login successful");
    }

    /**
     * Enables airplane mode on the connected iOS device/simulator.
     * Requires XCUITest driver 4.x+ and iOS 17+.
     * On a physical device the app must hold the networkextension entitlement.
     */
    protected void enableAirplaneMode() {
        log.info("Enabling airplane mode (iOS)");
        ((IOSDriver) DriverManager.getDriver()).executeScript(
                "mobile: setConnectivity",
                Map.of("wifi", false, "data", false, "airplaneMode", true)
        );
    }

    /**
     * Restores Wi-Fi and cellular after an airplane-mode test.
     */
    protected void disableAirplaneMode() {
        log.info("Disabling airplane mode (iOS)");
        ((IOSDriver) DriverManager.getDriver()).executeScript(
                "mobile: setConnectivity",
                Map.of("wifi", true, "data", true, "airplaneMode", false)
        );
    }

    /** Convenience cast — avoids repeated casting in test classes. */
    protected IOSDriver iosDriver() {
        return (IOSDriver) DriverManager.getDriver();
    }
}
