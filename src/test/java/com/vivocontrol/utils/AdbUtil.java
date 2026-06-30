package com.vivocontrol.utils;

import com.vivocontrol.base.DriverManager;
import io.appium.java_client.android.AndroidDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * AdbUtil
 *
 * Thin wrapper around ProcessBuilder-based ADB shell commands.
 * Follows the same pattern as ActivityCallRequestPage for host-side ADB calls.
 * All methods are no-ops (logged warnings) if the ADB command fails, so tests
 * that use this utility fail gracefully rather than blowing up in setup/teardown.
 */
public class AdbUtil {

    private static final Logger log = LoggerFactory.getLogger(AdbUtil.class);
    private static final String APP_PACKAGE = "com.vivotenant";

    private AdbUtil() {}

    // ── Permission management ─────────────────────────────────────────────────

    public static void revokePermission(String permission) {
        log.info("Revoking {} for {}", permission, APP_PACKAGE);
        runShell("pm", "revoke", APP_PACKAGE, permission);
    }

    public static void grantPermission(String permission) {
        log.info("Granting {} for {}", permission, APP_PACKAGE);
        runShell("pm", "grant", APP_PACKAGE, permission);
    }

    // ── App data ──────────────────────────────────────────────────────────────

    /** Clears all app data including Keychain tokens — simulates an expired/logged-out session. */
    public static void clearAppData() {
        log.info("Clearing all app data for {}", APP_PACKAGE);
        runShell("pm", "clear", APP_PACKAGE);
    }

    // ── Activity launch ───────────────────────────────────────────────────────

    /**
     * Launches the app's MainActivity via ADB with door zone intent extras.
     * The app uses a single-activity architecture (/.ui.MainActivity handles all navigation).
     * Used by TS-007-05 (lock screen) and TS-007-09 (unauthenticated redirect) to simulate
     * a shortcut tap that normally opens the unlock flow directly.
     *
     * @param zoneId   the door zone ID passed as an intent extra
     * @param zoneName the human-readable door name passed as an intent extra
     */
    public static void launchUnlockActivity(String zoneId, String zoneName) {
        log.info("Launching MainActivity via ADB with unlock intent — zoneId={} zoneName={}", zoneId, zoneName);
        runShell("am", "start",
                "-n", APP_PACKAGE + "/.ui.MainActivity",
                "--es", "zoneId", zoneId,
                "--es", "zoneName", zoneName);
    }

    // ── Connectivity ──────────────────────────────────────────────────────────

    public static void enableAirplaneMode() {
        log.info("Enabling airplane mode via ADB");
        runShell("cmd", "connectivity", "airplane-mode", "enable");
    }

    public static void disableAirplaneMode() {
        log.info("Disabling airplane mode via ADB");
        runShell("cmd", "connectivity", "airplane-mode", "disable");
    }

    // ── Internal ──────────────────────────────────────────────────────────────

    private static void runShell(String... shellArgs) {
        try {
            String udid = (String) ((AndroidDriver) DriverManager.getDriver())
                    .getCapabilities().getCapability("appium:deviceUDID");

            String[] cmd = new String[shellArgs.length + 4];
            cmd[0] = "adb"; cmd[1] = "-s"; cmd[2] = udid; cmd[3] = "shell";
            System.arraycopy(shellArgs, 0, cmd, 4, shellArgs.length);

            Process process = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            process.waitFor();
        } catch (Exception e) {
            log.warn("ADB shell command failed: {}", e.getMessage());
        }
    }
}
