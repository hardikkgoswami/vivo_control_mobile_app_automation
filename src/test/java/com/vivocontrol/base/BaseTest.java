package com.vivocontrol.base;

import com.vivocontrol.config.ConfigReader;
import com.vivocontrol.pages.android.HomePage;
import com.vivocontrol.pages.android.OtpVerificationPage;
import com.vivocontrol.pages.android.PhoneLoginPage;
import com.vivocontrol.utils.ScreenshotUtil;
import io.appium.java_client.android.AndroidDriver;
import io.qameta.allure.Allure;
import org.aeonbits.owner.ConfigFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.ITestResult;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

/**
 * BaseTest
 *
 * All test classes extend this. Handles driver lifecycle,
 * screenshot capture on failure, and Allure reporting hooks.
 */
public class BaseTest {

    protected static final Logger log = LoggerFactory.getLogger(BaseTest.class);
    protected static final ConfigReader config = ConfigFactory.create(ConfigReader.class);

    @BeforeMethod
    public void resetBeforeEachTest() {
        log.info("Resetting app state before test");
        DriverManager.resetApp();
    }

    @BeforeClass
    public void setUp() {
        log.info("=== Starting test class: {} ===", this.getClass().getSimpleName());
        DriverManager.initDriver();
    }

    @AfterMethod
    public void captureOnFailure(ITestResult result) {
        if (result.getStatus() == ITestResult.FAILURE) {
            log.warn("Test FAILED: {}", result.getName());
            try {
                InputStream screenshot = ScreenshotUtil.captureAsStream();
                Allure.addAttachment("Screenshot on failure: " + result.getName(),
                        "image/png", screenshot, "png");
            } catch (Exception e) {
                log.error("Could not capture screenshot after failure", e);
            }
        }
    }

    protected void loginToApp() {
        log.info("Logging in with phone: {}", config.testPhoneValid());

        PhoneLoginPage loginPage = new PhoneLoginPage();
        loginPage.enterPhoneNumber(config.testPhoneValid());
        loginPage.tapSendCode();

        OtpVerificationPage otpPage = new OtpVerificationPage();
        otpPage.isStagingOtpDialogDisplayed();

        String otp = otpPage.getStagingOtpDialogText().replace("Staging OTP: ", "").trim();
        log.info("Using staging OTP: {}", otp);
        otpPage.dismissStagingOtpDialog();
        otpPage.enterOtp(otp);

        Assert.assertTrue(new HomePage().isDisplayed(), "Home screen should appear after login");
        log.info("Login successful");
    }

    protected void enableAirPlaneMode(AndroidDriver android) throws IOException, InterruptedException {
        String udid = (String) android.getCapabilities().getCapability("appium:deviceUDID");
        runAdbShell(udid, "cmd", "connectivity", "airplane-mode", "enable");
        log.info("Airplane mode enabled");
    }

    protected void disableAirPlaneMode(AndroidDriver android) throws IOException, InterruptedException {
        String udid = (String) android.getCapabilities().getCapability("appium:deviceUDID");
        runAdbShell(udid, "cmd", "connectivity", "airplane-mode", "disable");
        log.info("Airplane mode disabled");
    }

    private void runAdbShell(String serial, String... shellArgs) throws IOException, InterruptedException {
        String[] cmd = new String[shellArgs.length + 4];
        cmd[0] = "adb"; cmd[1] = "-s"; cmd[2] = serial; cmd[3] = "shell";
        System.arraycopy(shellArgs, 0, cmd, 4, shellArgs.length);
        Process process = Runtime.getRuntime().exec(cmd);
        process.waitFor(5, TimeUnit.SECONDS);
    }

    @AfterClass
    public void tearDown() {
        log.info("=== Tearing down test class: {} ===", this.getClass().getSimpleName());
        DriverManager.quitDriver();
        try {
            Thread.sleep(3000); // let ADB settle after Appium session cleanup
        } catch (InterruptedException ignored) {}
    }
}
