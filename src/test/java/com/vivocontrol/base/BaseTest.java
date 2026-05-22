package com.vivocontrol.base;

import com.vivocontrol.utils.ScreenshotUtil;
import io.qameta.allure.Allure;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestResult;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;

import java.io.InputStream;

/**
 * BaseTest
 *
 * All test classes extend this. Handles driver lifecycle,
 * screenshot capture on failure, and Allure reporting hooks.
 */
public class BaseTest {

    protected static final Logger log = LoggerFactory.getLogger(BaseTest.class);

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

    @AfterClass
    public void tearDown() {
        log.info("=== Tearing down test class: {} ===", this.getClass().getSimpleName());
        DriverManager.quitDriver();
        try {
            Thread.sleep(3000); // let ADB settle after Appium session cleanup
        } catch (InterruptedException ignored) {}
    }
}
