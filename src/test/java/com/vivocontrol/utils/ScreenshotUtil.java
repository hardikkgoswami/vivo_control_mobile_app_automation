package com.vivocontrol.utils;

import com.vivocontrol.base.DriverManager;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

/**
 * ScreenshotUtil
 *
 * Captures screenshots for Allure report attachment on test failure.
 */
public class ScreenshotUtil {

    private static final Logger log = LoggerFactory.getLogger(ScreenshotUtil.class);

    private ScreenshotUtil() {}

    public static InputStream captureAsStream() {
        try {
            byte[] screenshot = ((TakesScreenshot) DriverManager.getDriver())
                    .getScreenshotAs(OutputType.BYTES);
            return new ByteArrayInputStream(screenshot);
        } catch (Exception e) {
            log.error("Failed to capture screenshot", e);
            return InputStream.nullInputStream();
        }
    }
}
