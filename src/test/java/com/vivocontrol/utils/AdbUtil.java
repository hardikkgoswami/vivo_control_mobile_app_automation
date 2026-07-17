package com.vivocontrol.utils;

import com.vivocontrol.base.DriverManager;
import io.appium.java_client.android.AndroidDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AdbUtil
 *
 * Wraps device-level operations using Appium mobile commands instead of raw ADB shell.
 * All methods route through the Appium server so they work identically on local devices
 * and cloud device farms (BrowserStack, LambdaTest) — no direct ADB access required.
 */
public class AdbUtil {

    private static final Logger log = LoggerFactory.getLogger(AdbUtil.class);
    private static final String APP_PACKAGE = "com.vivotenant";

    private AdbUtil() {}

    // ── Permission management ─────────────────────────────────────────────────

    public static void revokePermission(String permission) {
        log.info("Revoking {} for {}", permission, APP_PACKAGE);
        driver().executeScript("mobile: changePermissions", Map.of(
            "action", "revoke",
            "appPackage", APP_PACKAGE,
            "permissions", List.of(permission)
        ));
    }

    public static void grantPermission(String permission) {
        log.info("Granting {} for {}", permission, APP_PACKAGE);
        driver().executeScript("mobile: changePermissions", Map.of(
            "action", "grant",
            "appPackage", APP_PACKAGE,
            "permissions", List.of(permission)
        ));
    }

    // Ground truth, not a guess: confirmed via
    //   adb shell dumpsys package com.vivotenant | grep -A5 "runtime permissions:"
    // on a live device (2026-07-09) — these are the ONLY 4 dangerous/runtime
    // permissions this app actually declares. `pm revoke` throws a hard
    // SecurityException on any permission the app hasn't requested, which aborts
    // the entire mobile: changePermissions batch — so this list must stay exactly
    // in sync with the app's real manifest, not a generic "commonly used" guess.
    // DriverManager.grantRuntimePermissions() grants a broader guessed list on
    // top of this; grant doesn't fail hard on undeclared permissions the way
    // revoke does, so that mismatch hasn't caused a visible failure — but this
    // revoke list is the one that has to be accurate.
    private static final List<String> ALL_RUNTIME_PERMISSIONS = List.of(
        "android.permission.CAMERA",
        "android.permission.RECORD_AUDIO",
        "android.permission.READ_PHONE_STATE",
        "android.permission.BLUETOOTH_CONNECT"
    );

    public static void revokeAllPermissions() {
        log.info("Revoking all runtime permissions for {}", APP_PACKAGE);
        driver().executeScript("mobile: changePermissions", Map.of(
            "action", "revoke",
            "appPackage", APP_PACKAGE,
            "permissions", ALL_RUNTIME_PERMISSIONS
        ));
    }

    // ── App data ──────────────────────────────────────────────────────────────

    /** Clears all app data including WebView session and cookies — simulates a logged-out state. */
    public static void clearAppData() {
        log.info("Clearing all app data for {}", APP_PACKAGE);
        driver().executeScript("mobile: clearApp", Map.of("appId", APP_PACKAGE));
    }

    // ── Activity launch ───────────────────────────────────────────────────────

    /**
     * Launches MainActivity with door zone intent extras via Appium mobile: startActivity.
     * Used by TS-007-05 and TS-007-09 to simulate a shortcut tap that opens the unlock flow.
     */
    public static void launchUnlockActivity(String zoneId, String zoneName) {
        log.info("Launching MainActivity with unlock intent — zoneId={} zoneName={}", zoneId, zoneName);
        Map<String, Object> args = new HashMap<>();
        args.put("component", APP_PACKAGE + "/.ui.MainActivity");
        args.put("extras", List.of(
            List.of("s", "zoneId", zoneId),
            List.of("s", "zoneName", zoneName)
        ));
        driver().executeScript("mobile: startActivity", args);
    }

    // ── Connectivity ──────────────────────────────────────────────────────────

    public static void enableAirplaneMode() {
        log.info("Enabling airplane mode");
        driver().executeScript("mobile: setConnectivity", Map.of(
            "wifi", false,
            "data", false,
            "airplaneMode", true
        ));
    }

    public static void disableAirplaneMode() {
        log.info("Disabling airplane mode");
        driver().executeScript("mobile: setConnectivity", Map.of(
            "wifi", true,
            "data", true,
            "airplaneMode", false
        ));
    }

    // ── Internal ──────────────────────────────────────────────────────────────

    private static AndroidDriver driver() {
        return (AndroidDriver) DriverManager.getDriver();
    }
}
