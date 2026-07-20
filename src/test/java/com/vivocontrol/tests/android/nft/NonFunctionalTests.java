package com.vivocontrol.tests.android.nft;

import com.vivocontrol.base.BaseTest;
import com.vivocontrol.base.ChromeDriverManager;
import com.vivocontrol.base.DriverManager;
import com.vivocontrol.pages.android.HomePage;
import com.vivocontrol.pages.android.PermissionDialogPage;
import com.vivocontrol.pages.android.PhoneLoginPage;
import com.vivocontrol.pages.web.DoorPanelPage;
import com.vivocontrol.utils.AdbUtil;
import io.appium.java_client.android.AndroidDriver;
import io.qameta.allure.*;
import org.openqa.selenium.logging.LogEntry;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.*;

import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.stream.Collectors;

/**
 * NonFunctionalTests — Android
 *
 * Tests for the NFT (Non-Functional) tab — "Global Regression Scenarios" that
 * apply across all user stories rather than to a single US.
 *
 * Covers (UI-observable via Appium):
 *   NFT-02 — App does not crash when all permissions are denied
 *   NFT-04 — App recovers gracefully after its process is stopped during an active call
 *            (PROXY — see method doc; true SIGKILL is not exercised)
 *
 * Already covered elsewhere — not duplicated here:
 *   NFT-01 — App does not crash on cold start — see SmokeTest.appLaunchesAndShowsLoginScreen()
 *
 * SKIPPED — not automatable at the Appium / UI layer:
 *
 *   NFT-03 — "No memory leaks in video call activities"
 *     Reason: needs a memory profiler (Android Studio Profiler / LeakCanary) attached
 *     to the process; there is no UI signal for a leak. Recommended alternative:
 *     LeakCanary integrated into the debug build, or manual Android Studio Profiler
 *     heap-dump comparison across repeated call cycles.
 *
 *   NFT-05 — "Sentry error not triggered for expected/handled errors"
 *     Reason: requires querying the Sentry dashboard/API for error events in the test
 *     time window; nothing about this is visible in the app's UI. Recommended
 *     alternative: a post-run check against the Sentry API asserting no new
 *     issues were created during the suite's execution window.
 *
 *   NFT-06 — "App supports Android API 29-35 without UI regressions"
 *     Reason: not a single test case — it's "re-run the existing regression suite
 *     against a device/emulator matrix spanning API 29-35." An infra/CI concern
 *     (e.g. GitHub Actions matrix, BrowserStack device matrix), not new test code.
 *
 *   NFT-07 — "Proguard/R8 build does not break runtime behavior"
 *     Reason: same as NFT-06 — "re-run SmokeTest (and ideally the full suite)
 *     against a release/minified build artifact instead of the staging-debug APK."
 *     An infra/CI build-variant concern, not new test code.
 *
 *   NFT-08 — "Release build shows no DEBUG-level entries in Logcat"
 *     Reason: config.properties' app.path (apps/app-staging-debug.apk) is a debug
 *     build, which legitimately emits DEBUG-level logs by design — asserting "zero
 *     DEBUG entries" against it would fail spuriously (or pass vacuously if the
 *     D→FINE priority mapping doesn't hold). The test method is implemented and
 *     self-guards via SkipException — see noDebugLogsInReleaseLogcat() — until
 *     app.path points at a release/minified build artifact. Once one is configured,
 *     point the guard at it (or parameterize) and move this back up to "Covers".
 */
@Epic("Vivo Control Android")
@Feature("Non-Functional — Global Regression")
public class NonFunctionalTests extends BaseTest {

    private HomePage           homePage;
    private DoorPanelPage      doorPanel;
    private PermissionDialogPage permissionDialog;

    // ── Setup ────────────────────────────────────────────────────────────────

    @BeforeClass(alwaysRun = true)
    @Override
    public void setUp() {
        super.setUp();
        homePage         = new HomePage();
        permissionDialog = new PermissionDialogPage();
        if (new PhoneLoginPage().isDisplayed(5)) {
            loginToApp();
        }
        ChromeDriverManager.initChromeDriver();
        doorPanel = new DoorPanelPage();
    }

    @BeforeMethod(alwaysRun = true)
    @Override
    public void resetBeforeEachTest() {
        log.info("Pre-test check — ensuring user is logged in");
        DriverManager.activateApp();
        if (!homePage.isDisplayed() && new PhoneLoginPage().isDisplayed(5)) {
            loginToApp();
        }
    }

    @AfterClass(alwaysRun = true)
    @Override
    public void tearDown() {
        try {
            ChromeDriverManager.quitChromeDriver();
        } finally {
            super.tearDown();
        }
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    /**
     * Returns true if the app package is currently running in the foreground
     * (mobile: queryAppState state 4) — the standard "process is alive and not
     * crashed to the launcher" signal, without needing raw shell access.
     */
    private boolean isAppRunningInForeground() {
        AndroidDriver android = (AndroidDriver) DriverManager.getDriver();
        Object state = android.executeScript("mobile: queryAppState", Map.of("appId", config.appPackage()));
        long stateCode = ((Number) state).longValue();
        log.info("App state for {}: {}", config.appPackage(), stateCode);
        return stateCode == 4;
    }

    // ── Tests ────────────────────────────────────────────────────────────────

    @Test(priority = 0, groups = "nft",
          description = "NFT-02: App does not crash when all permissions are denied")
    @Story("Global Regression")
    @Severity(SeverityLevel.BLOCKER)
    @Description(
        "Revoke every runtime permission the app normally holds, relaunch it, dismiss the " +
        "resulting OS permission dialog(s) and the app's own 'permissions rejected' warning " +
        "(via PermissionDialogPage — real, previously-confirmed locators), then verify the " +
        "app returns gracefully to the Home screen instead of crashing. Permissions are " +
        "re-granted in cleanup regardless of outcome so later tests aren't affected."
    )
    public void appDoesNotCrashWhenAllPermissionsDenied() {
        log.info("Running NFT-02");

        Assert.assertTrue(homePage.isDisplayed(), "Precondition failed: Home screen must be visible");

        try {
            AdbUtil.revokeAllPermissions();
            DriverManager.activateApp();

            log.info("NFT-02 Step 1 — Dismissing OS permission dialog(s) with 'Don't allow'");
            if (permissionDialog.isPermissionDialogDisplayed(10)) {
                permissionDialog.tapDontAllow();
                // App may request more than one revoked permission in sequence (e.g. camera then mic)
                while (permissionDialog.isAnotherDialogPresent()) {
                    permissionDialog.tapDontAllow();
                }
            } else {
                log.info("NFT-02 Step 1 — No OS permission dialog appeared");
            }

            log.info("NFT-02 Step 2 — Checking for app's own 'permissions rejected' warning dialog");
            if (permissionDialog.isAppPermissionWarningDisplayed(5)) {
                permissionDialog.tapCancelOnPermissionWarning();
            } else {
                log.info("NFT-02 Step 2 — No app permission warning dialog appeared");
            }

            Assert.assertTrue(
                homePage.isDisplayed(10),
                "NFT-02 failed: app did not return to the Home screen after all permissions " +
                "were denied and dialogs dismissed — it likely crashed or got stuck"
            );
            log.info("NFT-02 PASSED — app returned to Home screen gracefully with all permissions denied");
        } finally {
            DriverManager.grantRuntimePermissions();
            DriverManager.activateApp();
            try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
        }
    }

    @Test(priority = 1, groups = "nft",
          description = "NFT-04: App recovers gracefully after its process is stopped during an active call")
    @Story("Global Regression")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
        "PROXY — true SIGKILL (raw process kill) requires the Appium server to be started " +
        "with --allow-insecure=adb_shell, which isn't enabled for this suite (broadens what " +
        "any connected client can do on the device). This uses terminateApp() (force-stop, " +
        "the same mechanism IncomingCallTests already uses) as the closest available proxy: " +
        "trigger an incoming call from the door panel, force-stop the app while it's ringing, " +
        "relaunch, and verify the app recovers to a known screen instead of crash-looping."
    )
    public void appRecoversAfterProcessStopDuringActiveCall() {
        log.info("Running NFT-04");

        Assert.assertTrue(homePage.isDisplayed(), "Precondition failed: Home screen must be visible");

        log.info("NFT-04 Step 1 — Triggering call from staging door panel");
        doorPanel.open();
        Assert.assertTrue(doorPanel.isLoaded(), "NFT-04 Step 1 failed: door panel did not load");
        doorPanel.clickCallButton();
        try { Thread.sleep(3000); } catch (InterruptedException ignored) {}
        log.info("NFT-04 Step 1 — Call triggered; app should be ringing");

        try {
            log.info("NFT-04 Step 2 — Force-stopping app while call is active");
            DriverManager.terminateApp();
            try { Thread.sleep(1500); } catch (InterruptedException ignored) {}

            log.info("NFT-04 Step 3 — Relaunching app");
            DriverManager.activateApp();
            try { Thread.sleep(2000); } catch (InterruptedException ignored) {}

            Assert.assertTrue(
                isAppRunningInForeground(),
                "NFT-04 failed: app is not running in the foreground after relaunch — " +
                "it likely crash-looped instead of recovering"
            );
            Assert.assertTrue(
                homePage.isDisplayed(10) || new PhoneLoginPage().isDisplayed(5),
                "NFT-04 failed: app did not recover to a known screen (Home or Login) " +
                "after being stopped and relaunched"
            );
            log.info("NFT-04 PASSED — app recovered to a known screen after being force-stopped mid-call");
        } finally {
            doorPanel.open();
            if (doorPanel.isLoaded()) {
                try { doorPanel.clickCancelButton(); } catch (Exception ignored) {}
            }
        }
    }

    @Test(priority = 2, groups = "nft",
          description = "NFT-08: Release build shows no DEBUG-level entries in Logcat")
    @Story("Global Regression")
    @Severity(SeverityLevel.NORMAL)
    @Description(
        "SKIPPED against a debug build — see class-level SKIPPED note. When app.path points " +
        "at a release/minified artifact: drain the logcat buffer, let the app run idle for a " +
        "few seconds, then pull fresh logcat entries and assert none are DEBUG-level. Relies " +
        "on Appium/Selenium's standard Android logcat priority mapping " +
        "(D → java.util.logging.Level.FINE)."
    )
    public void noDebugLogsInReleaseLogcat() {
        log.info("Running NFT-08");

        if (config.appPath().toLowerCase().contains("debug")) {
            throw new SkipException(
                "NFT-08 SKIPPED — app.path (" + config.appPath() + ") is a debug build, which " +
                "legitimately emits DEBUG-level logs by design. Asserting 'zero DEBUG entries' " +
                "against it would fail spuriously or pass vacuously. Point app.path at a " +
                "release/minified build artifact to enable this test."
            );
        }

        Assert.assertTrue(homePage.isDisplayed(), "Precondition failed: Home screen must be visible");

        AndroidDriver android = (AndroidDriver) DriverManager.getDriver();
        DriverManager.drainLogcat();
        try { Thread.sleep(3000); } catch (InterruptedException ignored) {}

        List<LogEntry> logs = android.manage().logs().get("logcat").getAll();
        List<String> debugEntries = logs.stream()
                .filter(entry -> entry.getLevel() == Level.FINE)
                .map(LogEntry::getMessage)
                .collect(Collectors.toList());

        Assert.assertTrue(
            debugEntries.isEmpty(),
            "NFT-08 failed: found " + debugEntries.size() + " DEBUG-level logcat " +
            "entries in a release build — first one: " +
            (debugEntries.isEmpty() ? "" : debugEntries.get(0))
        );
        log.info("NFT-08 PASSED — no DEBUG-level logcat entries found");
    }
}
