package com.vivocontrol.base;

import com.vivocontrol.config.ConfigReader;

import io.appium.java_client.AppiumDriver;
import io.appium.java_client.AppiumClientConfig;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import io.appium.java_client.ios.IOSDriver;
import io.appium.java_client.ios.options.XCUITestOptions;
import org.aeonbits.owner.ConfigFactory;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.openqa.selenium.logging.LogEntry;

import java.net.MalformedURLException;
import java.net.URL;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * DriverManager
 *
 * Platform-agnostic driver lifecycle — supports Android (UiAutomator2) and iOS (XCUITest).
 * Active platform is read from config.properties (platform=android|ios),
 * overridable at runtime with: mvn test -Dplatform=ios
 * ThreadLocal ensures parallel test runs don't share driver instances.
 */
public class DriverManager {

    private static final Logger log = LoggerFactory.getLogger(DriverManager.class);
    private static final ThreadLocal<AppiumDriver> driverThread = new ThreadLocal<>();
    private static final ConfigReader config = ConfigFactory.create(ConfigReader.class);

    private DriverManager() {}

    public static void initDriver() {
        String platform = config.platform().toLowerCase();
        try {
            AppiumDriver driver = platform.equals("ios") ? createIosDriver() : createAndroidDriver();
            driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(config.implicitWait()));
            driverThread.set(driver);
            log.info("Driver started | Platform: {} | Device: {}", platform,
                    platform.equals("ios") ? config.iosDeviceName() : config.deviceName());
            if (!platform.equals("ios")) {
                grantRuntimePermissions();
            }
        } catch (MalformedURLException e) {
            log.error("Invalid Appium server URL: {}", config.appiumServerUrl(), e);
            throw new RuntimeException("Failed to initialise driver", e);
        }
    }

    private static AndroidDriver createAndroidDriver() throws MalformedURLException {
        String appPath = config.appPath();
        if (!appPath.startsWith("/")) {
            appPath = System.getProperty("user.dir") + "/" + appPath;
        }
        UiAutomator2Options options = new UiAutomator2Options()
                .setPlatformName("Android")
                .setAutomationName("UiAutomator2")
                .setDeviceName(config.deviceName())
                .setPlatformVersion(config.platformVersion())
                .setApp(appPath)
                .setAppPackage(config.appPackage())
                .setAppActivity(config.appActivity())
                .setNoReset(true)
                .setFullReset(false)
                .setNewCommandTimeout(Duration.ofSeconds(120))
                .setAutoGrantPermissions(true);
        return new AndroidDriver(
                AppiumClientConfig.defaultConfig().baseUrl(new URL(config.appiumServerUrl())),
                options
        );
    }

    private static IOSDriver createIosDriver() throws MalformedURLException {
        XCUITestOptions options = new XCUITestOptions()
                .setPlatformName("iOS")
                .setDeviceName(config.iosDeviceName())
                .setPlatformVersion(config.iosPlatformVersion())
                .setBundleId(config.iosBundleId())
                .setNoReset(false)
                .setNewCommandTimeout(Duration.ofSeconds(120));
        if (config.iosUdid() != null && !config.iosUdid().isEmpty()) {
            options.setUdid(config.iosUdid());
        }
        if (config.iosXcodeOrgId() != null && !config.iosXcodeOrgId().isEmpty()) {
            options.setCapability("appium:xcodeOrgId", config.iosXcodeOrgId());
            options.setCapability("appium:xcodeSigningId", config.iosXcodeSigningId());
        }
        if (config.iosWdaBundleId() != null && !config.iosWdaBundleId().isEmpty()) {
            options.setCapability("appium:updatedWDABundleId", config.iosWdaBundleId());
        }
        options.setCapability("appium:usePrebuiltWDA", true);
        if (config.iosWdaUrl() != null && !config.iosWdaUrl().isEmpty()) {
            options.setCapability("appium:webDriverAgentUrl", config.iosWdaUrl());
        }
        return new IOSDriver(
                AppiumClientConfig.defaultConfig().baseUrl(new URL(config.appiumServerUrl())),
                options
        );
    }

    public static AppiumDriver getDriver() {
        AppiumDriver driver = driverThread.get();
        if (driver == null) {
            throw new IllegalStateException(
                    "Driver not initialised. Call DriverManager.initDriver() in @BeforeClass first.");
        }
        return driver;
    }

    public static WebDriverWait getWait() {
        return new WebDriverWait(getDriver(), Duration.ofSeconds(config.explicitWait()));
    }

    public static void quitDriver() {
        AppiumDriver driver = driverThread.get();
        if (driver != null) {
            driver.quit();
            driverThread.remove();
            log.info("Driver quit successfully.");
        }
    }

    public static void terminateApp() {
        String platform = config.platform().toLowerCase();
        if (platform.equals("ios")) {
            ((IOSDriver) driverThread.get()).terminateApp(config.iosBundleId());
        } else {
            ((AndroidDriver) driverThread.get()).terminateApp(config.appPackage());
        }
        log.info("App terminated — login session preserved.");
    }

    public static void activateApp() {
        String platform = config.platform().toLowerCase();
        if (platform.equals("ios")) {
            ((IOSDriver) driverThread.get()).activateApp(config.iosBundleId());
        } else {
            ((AndroidDriver) driverThread.get()).activateApp(config.appPackage());
        }
        log.info("App activated.");
    }

    public static void resetApp() {
        String platform = config.platform().toLowerCase();
        if (platform.equals("ios")) {
            IOSDriver ios = (IOSDriver) driverThread.get();
            ios.terminateApp(config.iosBundleId());
            // mobile: clearApp is simulator-only; on real devices just relaunch
            if (config.iosUdid() == null || config.iosUdid().isEmpty()) {
                ios.executeScript("mobile: clearApp", Map.of("bundleId", config.iosBundleId()));
                log.info("App reset — data cleared and relaunched (iOS simulator).");
            } else {
                log.info("App reset — relaunched without data clear (iOS real device).");
            }
            ios.activateApp(config.iosBundleId());
        } else {
            AndroidDriver android = (AndroidDriver) driverThread.get();
            android.terminateApp(config.appPackage());
            android.executeScript("mobile: clearApp", Map.of("appId", config.appPackage()));
            android.activateApp(config.appPackage());
            grantRuntimePermissions();
            log.info("App reset — data cleared and relaunched (Android).");
        }
    }

    // ── Logcat utilities (shared by all page objects) ────────────────────────

    public static void drainLogcat() {
        try {
            driverThread.get().manage().logs().get("logcat").getAll();
        } catch (Exception e) {
            log.warn("Could not drain logcat buffer: {}", e.getMessage());
        }
    }

    public static boolean checkLogcat(String token, String description) {
        try {
            List<LogEntry> logs = driverThread.get().manage().logs().get("logcat").getAll();
            boolean found = logs.stream().anyMatch(e -> e.getMessage().contains(token));
            if (found) {
                log.info("'{}' confirmed in logcat — {}", token, description);
            } else {
                log.warn("'{}' not found in logcat — {}", token, description);
            }
            return found;
        } catch (Exception e) {
            log.warn("Could not read logcat while checking '{}': {}", token, e.getMessage());
            return false;
        }
    }

    private static void grantRuntimePermissions() {
        AndroidDriver android = (AndroidDriver) driverThread.get();
        List<String> permissions = Arrays.asList(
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
        );
        try {
            android.executeScript("mobile: changePermissions", Map.of(
                "action", "grant",
                "appPackage", config.appPackage(),
                "permissions", permissions
            ));
            log.info("Runtime permissions granted for {}", config.appPackage());
        } catch (Exception e) {
            log.warn("Could not grant runtime permissions via mobile: changePermissions — {}", e.getMessage());
        }
    }
}
