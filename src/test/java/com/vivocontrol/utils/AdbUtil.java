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
