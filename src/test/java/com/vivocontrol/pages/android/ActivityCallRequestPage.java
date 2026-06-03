package com.vivocontrol.pages.android;

import com.vivocontrol.base.DriverManager;
import io.appium.java_client.android.AndroidDriver;
import io.qameta.allure.Step;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * ActivityCallRequestPage — Android
 *
 * Verifies that com.vivotenant/.ui.video.ActivityCallRequest is registered
 * as a pending intent when an incoming VOIP call notification arrives.
 *
 * ActivityCallRequest does not auto-launch as a foreground activity — it sits
 * in the system's pending intent queue ready to launch when the user taps the
 * notification. Verification is done by running dumpsys activity intents via
 * ProcessBuilder on the host machine (no adb_shell Appium permission required).
 */
public class ActivityCallRequestPage {

    private static final Logger log = LoggerFactory.getLogger(ActivityCallRequestPage.class);
    private static final String EXPECTED_ACTIVITY = "ActivityCallRequest";

    // ── Verification ─────────────────────────────────────────────────────────

    @Step("Verify ActivityCallRequest is registered in pending intents when call notification arrives")
    public boolean isActivityLaunched() {
        try {
            String udid = (String) ((AndroidDriver) DriverManager.getDriver())
                    .getCapabilities().getCapability("appium:deviceUDID");

            ProcessBuilder pb = new ProcessBuilder(
                    "adb", "-s", udid, "shell", "dumpsys", "activity", "intents"
            );
            pb.redirectErrorStream(true);
            Process process = pb.start();
            String output = new String(process.getInputStream().readAllBytes());
            process.waitFor();

            boolean found = output.contains(EXPECTED_ACTIVITY);
            log.info("ActivityCallRequest in pending intents: {}", found);
            return found;
        } catch (Exception e) {
            log.warn("Could not verify ActivityCallRequest in pending intents: {}", e.getMessage());
            return false;
        }
    }
}
