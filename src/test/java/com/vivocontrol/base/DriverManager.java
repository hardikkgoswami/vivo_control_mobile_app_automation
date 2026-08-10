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
import java.net.URI;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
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

    // Auto-manages the USB (iproxy) tunnel that ios.wda.url now defaults to (localhost:8100)
    // instead of the phone's Wi-Fi IP — that IP drifts on DHCP reassignment and this Mac has
    // repeatedly been unable to reach the phone directly over Wi-Fi even when the IP itself
    // is current (subnet mismatches). USB sidesteps all of that. Tracked here (not per-test)
    // since it's process-level state shared across the whole JVM run.
    private static Process iosWdaTunnelProcess;
    private static final String[] IPROXY_CANDIDATE_PATHS = {
            "iproxy", "/opt/homebrew/bin/iproxy", "/usr/local/bin/iproxy"
    };

    private static void ensureIosWdaTunnelRunning() {
        String wdaUrl = config.iosWdaUrl();
        if (wdaUrl == null || !(wdaUrl.contains("localhost") || wdaUrl.contains("127.0.0.1"))) {
            return; // ios.wda.url points elsewhere (e.g. a Wi-Fi IP override) — nothing to tunnel
        }
        if (isWdaReachable(wdaUrl)) {
            log.info("iOS WDA already reachable at {} — reusing existing tunnel/session", wdaUrl);
            return;
        }

        String udid = config.iosUdid();
        if (udid == null || udid.isEmpty()) {
            log.warn("ios.wda.url is a local tunnel URL but ios.udid is not set — cannot auto-start iproxy");
            return;
        }

        log.info("iOS WDA not reachable at {} — starting iproxy USB tunnel (8100:8100 -u {})", wdaUrl, udid);
        Exception lastError = null;
        for (String iproxyPath : IPROXY_CANDIDATE_PATHS) {
            try {
                ProcessBuilder pb = new ProcessBuilder(iproxyPath, "8100:8100", "-u", udid);
                pb.redirectErrorStream(true);
                pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
                iosWdaTunnelProcess = pb.start();
                Process startedProcess = iosWdaTunnelProcess;
                Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                    if (startedProcess.isAlive()) {
                        startedProcess.destroy();
                    }
                }));
                lastError = null;
                break;
            } catch (Exception e) {
                lastError = e;
            }
        }
        if (lastError != null) {
            throw new RuntimeException(
                    "Could not start iproxy (tried: " + String.join(", ", IPROXY_CANDIDATE_PATHS) + ") — " +
                    "is libimobiledevice installed? (brew install libimobiledevice)", lastError);
        }

        long deadline = System.currentTimeMillis() + 15000;
        while (System.currentTimeMillis() < deadline) {
            if (isWdaReachable(wdaUrl)) {
                log.info("iproxy tunnel up — WDA reachable at {}", wdaUrl);
                return;
            }
            try {
                Thread.sleep(300);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            }
        }
        log.warn("iproxy tunnel started but WDA at {} did not become reachable within 15s — " +
                "is WebDriverAgentRunner actually running on the device? Proceeding anyway.", wdaUrl);
    }

    private static boolean isWdaReachable(String baseUrl) {
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofMillis(800))
                    .build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/status"))
                    .timeout(Duration.ofMillis(800))
                    .GET()
                    .build();
            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            return response.statusCode() == 200;
        } catch (Exception e) {
            return false;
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
        ensureIosWdaTunnelRunning();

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

    // US-013 / TS-013-01 — "mobile: resetPermission" is a distinct WDA command from
    // "mobile: clearApp" (used by resetApp() above): it works on real devices as well
    // as simulators (Xcode SDK 11.4+), reverting only this app's camera/microphone TCC
    // decision so the native "Would Like to Access..." dialog is shown again on the
    // next request — without a full app reinstall or device-wide privacy reset.
    public static void resetIosCameraAndMicrophonePermissions() {
        IOSDriver ios = (IOSDriver) driverThread.get();
        ios.executeScript("mobile: resetPermission", Map.of("service", "camera"));
        ios.executeScript("mobile: resetPermission", Map.of("service", "microphone"));
        log.info("Camera and microphone permissions reset — next request will show the native dialog");
    }

    public static void grantRuntimePermissions() {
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
