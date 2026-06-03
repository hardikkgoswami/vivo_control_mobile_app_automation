package com.vivocontrol.base;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;

/**
 * ChromeDriverManager
 *
 * Manages a desktop Chrome WebDriver instance used to trigger calls from the
 * staging door panel web UI. Selenium 4.21 includes Selenium Manager which
 * auto-downloads ChromeDriver — no extra dependency needed.
 *
 * ThreadLocal ensures safety if tests run in parallel.
 */
public class ChromeDriverManager {

    private static final Logger log = LoggerFactory.getLogger(ChromeDriverManager.class);
    private static final ThreadLocal<WebDriver> chromeThread = new ThreadLocal<>();

    private ChromeDriverManager() {}

    public static void initChromeDriver() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--start-maximized");
        options.addArguments("--disable-notifications");
        options.addArguments("--use-fake-ui-for-media-stream"); // auto-allow mic/camera prompts
        WebDriver driver = new ChromeDriver(options);
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
        chromeThread.set(driver);
        log.info("Chrome WebDriver started (Selenium Manager handles ChromeDriver binary)");
    }

    public static WebDriver getChromeDriver() {
        WebDriver driver = chromeThread.get();
        if (driver == null) {
            throw new IllegalStateException(
                "Chrome driver not initialized. Call ChromeDriverManager.initChromeDriver() first.");
        }
        return driver;
    }

    public static void quitChromeDriver() {
        WebDriver driver = chromeThread.get();
        if (driver != null) {
            driver.quit();
            chromeThread.remove();
            log.info("Chrome WebDriver quit");
        }
    }
}
