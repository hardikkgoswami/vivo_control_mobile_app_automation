package com.vivocontrol.tests.ios.doorzoneunlock;

import com.vivocontrol.base.DriverManager;
import com.vivocontrol.base.IOSCallFlowBaseTest;
import com.vivocontrol.pages.ios.SettingsPage;
import io.qameta.allure.*;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

/**
 * DoorZoneUnlockTests — iOS
 *
 * Test suite for US-005 — Unlock Door from Video Call (P2). Mirrors the Android
 * precedent (tests/android/doorzoneunlock/DoorZoneUnlockTests.java, US-006) — same
 * underlying feature, same trigger mechanism. DoorPanelPage (pure Selenium/web) is
 * reused unchanged — the call trigger itself is platform-agnostic.
 *
 * Covers:
 *   TS-005-01 — Full slide unlocks door, 'Access Granted!' confirmed on the door panel
 *   TS-005-02 — Dedup: a single slide dismisses the lock control entirely, proving no
 *               repeat trigger is even possible (see note below on why this isn't "3
 *               rapid slides" despite the tracker's literal wording)
 *   TS-005-06 — Network unavailable during call → graceful error, no crash. Uses
 *               SettingsPage (real Settings-app UI toggle) instead of the broken
 *               mobile:setConnectivity approach — see note below and SettingsPage's
 *               class doc. PARTIAL — the Settings app's "Airplane Mode" locator is a
 *               well-known stock-iOS identifier, not yet verified on this device.
 *               SKIPPED unless ios.wda.url (config.properties) points at a USB/iproxy
 *               tunnel (http://localhost:8100) — this is now the default (see the
 *               WDA-tunnel note below and DriverManager.ensureIosWdaTunnelRunning()),
 *               so this normally runs; it only self-skips if ios.wda.url is overridden
 *               away from the tunnel.
 *
 * All three share the same setup flow (steps 1-9 from TS-005-01's original design,
 * factored into answerCallAndReachActiveScreen()):
 *   1. Launch app                          — DriverManager.initDriver() (BaseTest.setUp)
 *   2-3. Login if needed, land on Home     — resetBeforeEachTest()
 *   4. Call from the web door panel        — DoorPanelPage
 *   5. Incoming call banner appears        — IncomingCallPage — NOT accessibility-
 *      reachable (confirmed 2026-07-20: full source dumps and Inspector click-to-select
 *      both failed to surface it), so its arrival can't be asserted directly. A fixed
 *      delay stands in for "wait for it to appear" instead.
 *   6. Tap the banner                      — IncomingCallPage.tapBannerByCoordinates() —
 *      CONFIRMED WORKING on a real run 2026-07-22 (the estimated (140, 90) coordinate
 *      successfully reached the full-screen call UI), no longer just an estimate.
 *   7. Tap Accept on the resulting full-screen UI — IncomingCallPage (native CallKit UI,
 *      bundleId com.apple.InCallService, confirmed accessibility locators)
 *   8. Allow camera permission             — ActiveVideoCallPage (custom app alert)
 *   9. Video call screen is active         — ActiveVideoCallPage
 *
 * TS-005-02: initially built as "3 rapid slides," which failed on a real run (2026-07-22)
 * — attempts 2 and 3 hit a stale/missing "lock" element, because a single successful
 * slide already replaces the "lock" button with one named "unlock" plus an "Unlocked"
 * StaticText, and the whole active-call screen dismisses shortly after (same behavior
 * as TS-005-01/Android's precedent — the call ends once the door is unlocked). There is
 * no window in which a second or third slide could ever land. Reinterpreted accordingly:
 * one slide, then assert the lock control is gone (ActiveVideoCallPage.isSlideActionTriggered()),
 * proving dedup is enforced by the UI disappearing outright rather than a "please wait"
 * message during an ongoing call.
 *
 * TS-005-06 history: first attempt (2026-07-22) used IOSBaseTest.enableAirplaneMode()/
 * disableAirplaneMode() (mobile: setConnectivity), which failed with "Method is not
 * implemented" — that command requires the app to hold the networkextension
 * entitlement on physical hardware (Simulators can fake it without one; real devices
 * can't), and Vivo Control doesn't have that entitlement. Rebuilt the same day using
 * SettingsPage instead, which drives the Settings app's Airplane Mode switch via plain
 * UI automation — no entitlement, no special driver capability, portable to any
 * machine/device/pipeline.
 *
 * TS-005-06 WDA-tunnel requirement: this test disables Wi-Fi mid-test (see below on why
 * Airplane Mode alone isn't enough). If ios.wda.url pointed at the phone's Wi-Fi IP,
 * disabling Wi-Fi would kill the Appium session to WDA itself, not just app connectivity
 * — the test's own finally block (which re-enables Wi-Fi) would never run, leaving the
 * device stranded offline. ios.wda.url now defaults to the USB/iproxy tunnel
 * (http://localhost:8100) precisely to avoid this, auto-started by
 * DriverManager.ensureIosWdaTunnelRunning() if it isn't already up — no manual `iproxy`
 * invocation or -D override needed. The test method still self-guards via SkipException
 * in case ios.wda.url is ever explicitly overridden back to a Wi-Fi IP.
 *
 * tapWifiSwitch() is currently unreachable / unverified (confirmed via two live runs,
 * 2026-08-04, over the USB tunnel): enabling Airplane Mode turned Wi-Fi off by itself both
 * times, before disableWifi() ever read the switch — so its "Wi-Fi still on, tap to turn it
 * off" branch never fired. This supersedes the earlier 2026-07-22 finding above ("the call
 * stayed connected via Wi-Fi even with Airplane Mode on") for this device's current iOS
 * version — Airplane Mode alone now also disables Wi-Fi. The explicit disableWifi() call
 * and SettingsPage.tapWifiSwitch()'s `mobile: tap` fallback remain in place as a safety net
 * in case that behavior reverts (e.g. after an iOS update, or if Wi-Fi is ever manually
 * re-enabled while Airplane Mode is on, which iOS does allow as a distinct override state),
 * but neither live run has actually exercised or confirmed the tap-to-toggle code path.
 *
 * NOT automated (see feasibility analysis, 2026-07-20/21):
 *   TS-005-03 (server returns FILTERED) / TS-005-04 (server returns 5xx) — no known
 *   backend test hook to force these responses.
 *   TS-005-05 (expired token → auto-refresh) — only buildable as a pure API contract
 *   test (mirroring SignOutApiTests), blocked on a missing test.zone.id config value.
 */
@Epic("Vivo Control iOS")
@Feature("US-005 — Unlock Door from Video Call")
public class DoorZoneUnlockTests extends IOSCallFlowBaseTest {

    private SettingsPage settingsPage;

    // ── Setup / Teardown ─────────────────────────────────────────────────────
    // homePage/incomingCallPage/activeCallPage/doorPanel + setUp/resetBeforeEachTest/
    // captureOnFailure/tearDown are inherited from IOSCallFlowBaseTest — only the
    // settingsPage field (TS-005-06-specific) needs adding here.

    @BeforeClass(alwaysRun = true)
    @Override
    public void setUp() {
        super.setUp();
        settingsPage = new SettingsPage();
    }

    // ── Shared setup ─────────────────────────────────────────────────────────

    /** Steps 3-9: verify Home, trigger a call, answer it, allow camera permission. */
    private void answerCallAndReachActiveScreen(String testId) {
        // triggerCallFromPanel() guarantees the full-screen incoming call UI is already
        // displayed (retries the banner tap internally) — no need to re-check it here.
        triggerCallFromPanel(testId);

        log.info("Step 7 — tapping Accept");
        incomingCallPage.tapAccept();

        log.info("Step 8 — allowing camera permission popup, if shown");
        if (activeCallPage.isCameraPermissionAlertDisplayed()) {
            activeCallPage.allowCameraPermission();
        }

        log.info("Step 9 — verifying video call screen is active");
        Assert.assertTrue(activeCallPage.isVideoCallScreenDisplayed(),
                testId + ": active video call screen must be displayed after accepting");
    }

    // ── TS-005-01 ────────────────────────────────────────────────────────────
    // AC-005-A: Tapping unlock during an active call dispatches triggerZone; the
    // door panel shows Access Granted, confirming the server processed it.

    @Test(priority = 0,
          description = "TS-005-01: Tap unlock during call → POST to /zones/{id}/trigger, status 'OK', UI confirmation")
    @Story("US-005 Unlock Door from Video Call")
    @Severity(SeverityLevel.CRITICAL)
    @Description("AC-005-A: Trigger a call from the door panel, answer it on-device, allow camera " +
                 "permission, perform the slide-to-open gesture on the active call screen, and verify " +
                 "the door panel shows 'Access Granted!' — confirming the triggerZone request was " +
                 "dispatched and processed.")
    public void fullSlideUnlocksDoorAndShowsAccessGranted() {
        log.info("Running TS-005-01");

        answerCallAndReachActiveScreen("TS-005-01");

        Assert.assertTrue(activeCallPage.isSlideToOpenVisible(),
                "TS-005-01: unlock slider must be visible on the active call screen");

        log.info("Step 10 — swiping slider to unlock the door");
        Assert.assertTrue(activeCallPage.performSlideGesture(0.85),
                "TS-005-01: could not perform slide gesture");

        log.info("Verifying 'Access Granted!' overlay on door panel");
        Assert.assertTrue(doorPanel.isAccessGrantedDisplayed(),
                "TS-005-01: 'Access Granted!' overlay must appear on the door panel — " +
                "confirms the server processed the triggerZone request");

        log.info("TS-005-01 PASSED");
    }

    // ── TS-005-02 ────────────────────────────────────────────────────────────
    // AC-005-B: Repeated unlock triggers must result in only one dispatched request.
    // Confirmed on a real run (2026-07-22): a single successful slide replaces the
    // "lock" button with "unlock" + an "Unlocked" label, and the whole active-call
    // screen dismisses shortly after (same behavior as TS-005-01/Android's precedent —
    // the call ends once the door is unlocked). There is no window in which a second or
    // third slide could ever land, since the control is gone before another gesture can
    // be performed — dedup is enforced by the UI disappearing outright, not by a
    // "please wait" message during an ongoing call. Reinterpreted accordingly: verify
    // the lock control is gone after a single slide, rather than attempting 3 slides.

    @Test(priority = 1,
          description = "TS-005-02: Single slide removes the lock control, preventing any repeat " +
                        "unlock attempt (deduplication) — see class doc for why this replaces the " +
                        "tracker's literal '3 rapid slides' wording")
    @Story("US-005 Unlock Door from Video Call")
    @Severity(SeverityLevel.NORMAL)
    @Description("AC-005-B: During an active call, perform the slide-to-open gesture once. The lock " +
                 "control must disappear afterward (screen dismisses), proving no further unlock " +
                 "attempt is even possible — the UI's own dismissal is what enforces dedup. NOTE: this " +
                 "is a UI-level proxy — it cannot confirm exactly one API request was sent server-side, " +
                 "since there is no iOS log-capture utility in this framework (unlike Android's " +
                 "logcat-based check).")
    public void singleSlideRemovesLockControlPreventingRepeat() {
        log.info("Running TS-005-02");

        answerCallAndReachActiveScreen("TS-005-02");

        Assert.assertTrue(activeCallPage.isSlideToOpenVisible(),
                "TS-005-02: unlock slider must be visible on the active call screen");

        log.info("Performing slide gesture to trigger unlock");
        Assert.assertTrue(activeCallPage.performSlideGesture(0.85),
                "TS-005-02: could not perform slide gesture");

        log.info("Verifying the lock control disappears after unlock — screen must dismiss, " +
                "preventing any further duplicate unlock attempt");
        Assert.assertTrue(activeCallPage.isSlideActionTriggered(),
                "TS-005-02: lock control must no longer be visible after unlock");

        log.info("TS-005-02 PASSED");
    }

    // ── TS-005-06 ────────────────────────────────────────────────────────────
    // Network unavailable during an active call must produce graceful error feedback,
    // not a crash. Uses SettingsPage — drives the real iOS Settings app's Airplane
    // Mode AND Wi-Fi switches via normal UI automation, instead of
    // `mobile: setConnectivity`, which fails on this real device without a special app
    // entitlement (see SettingsPage's class doc, and the memory on this). This
    // approach is portable across any machine/device/pipeline since it depends only on
    // Apple's own Settings app, not on any driver capability, entitlement, or local
    // network config.
    //
    // Both Airplane Mode AND Wi-Fi must be toggled off — enabling Airplane Mode alone
    // does NOT disable Wi-Fi on modern iOS (Apple changed this years ago so Wi-Fi can
    // stay on in flight mode), confirmed on a real run (2026-07-22): the call stayed
    // connected via Wi-Fi even with Airplane Mode on.
    //
    // Flow (2026-07-23 rewrite): go offline, confirm the app surfaces the "No Internet
    // Connection" alert while still offline, then come back online and confirm the app
    // reactivated into a stable state. Reactivating lands on either the Home screen (call
    // dropped during the outage) or back on the video call screen (call survived) — both
    // observed across real runs — so this is checked as HomePage.isDisplayed() OR
    // ActiveVideoCallPage.isLockButtonDisplayed(), not either alone.

    @Test(priority = 2,
          description = "TS-005-06: Network unavailable → error feedback without crashing")
    @Story("US-005 Unlock Door from Video Call")
    @Severity(SeverityLevel.NORMAL)
    @Description("During an active call, enable Airplane Mode and disable Wi-Fi via the Settings app, " +
                 "then reactivate Vivo Control and confirm a 'No Internet Connection' alert appears, " +
                 "proving the lost connection surfaced as visible error feedback rather than being " +
                 "silently swallowed. Then disable Airplane Mode, re-enable Wi-Fi, and reactivate Vivo " +
                 "Control again — the app must be back on either the Home screen or the video call " +
                 "screen, confirming it is in a stable state.")
    public void networkUnavailableDuringCallShowsErrorWithoutCrash() throws InterruptedException {
        log.info("Running TS-005-06");

        String wdaUrl = config.iosWdaUrl();
        if (!wdaUrl.contains("localhost") && !wdaUrl.contains("127.0.0.1")) {
            throw new SkipException(
                "TS-005-06 SKIPPED — ios.wda.url (" + wdaUrl + ") is a Wi-Fi IP, not a USB/iproxy " +
                "tunnel. This test disables Wi-Fi mid-test; over a Wi-Fi WDA connection that kills " +
                "the Appium session itself, so the finally block that restores connectivity never " +
                "runs and the device is left stranded offline. Run `iproxy 8100:8100 -u <udid>` and " +
                "set ios.wda.url=http://localhost:8100 to enable this test."
            );
        }

        answerCallAndReachActiveScreen("TS-005-06");

        // Captured inside try/finally but asserted on AFTER both complete — an assertion
        // failure before network restoration runs would leave the device offline.
        boolean networkErrorAlertShown = false;
        boolean appReactivatedStably;

        try {
            log.info("Enabling Airplane Mode via Settings app during active call");
            settingsPage.enableAirplaneMode();
            Thread.sleep(2000);
            Assert.assertTrue(settingsPage.isAirplaneModeOn(),
                    "TS-005-06 precondition failed: Airplane Mode did not actually turn on — " +
                    "the rest of this test proves nothing if this isn't true first");

            log.info("Disabling Wi-Fi via Settings app during active call");
            boolean wifiOnAfterDisable = settingsPage.disableWifi();
            Assert.assertFalse(wifiOnAfterDisable,
                    "TS-005-06 precondition failed: Wi-Fi did not actually turn off — " +
                    "the rest of this test proves nothing if this isn't true first");

            log.info("Reactivating Vivo Control app to check for offline error feedback");
            DriverManager.activateApp();
            Thread.sleep(2000);

            networkErrorAlertShown = activeCallPage.isNetworkErrorAlertDisplayed();
            log.info("'No Internet Connection' alert displayed while offline: {}", networkErrorAlertShown);
            if (networkErrorAlertShown) {
                activeCallPage.dismissNetworkErrorAlert();
            }
        } finally {
            log.info("Disabling Airplane Mode via Settings app");
            settingsPage.disableAirplaneMode();

            log.info("Enabling Wi-Fi via Settings app");
            boolean wifiOnAfterEnable = settingsPage.enableWifi();
            log.info("Wi-Fi on after restore: {}", wifiOnAfterEnable);

            log.info("Reactivating Vivo Control app to verify the Home screen after restoring connectivity");
            DriverManager.activateApp();
            Thread.sleep(2000);
        }

        boolean homeScreenDisplayed = homePage.isDisplayed();
        boolean lockButtonDisplayed = activeCallPage.isLockButtonDisplayed();
        appReactivatedStably = homeScreenDisplayed || lockButtonDisplayed;
        log.info("Home screen displayed: {} | Lock button displayed: {}", homeScreenDisplayed, lockButtonDisplayed);

        Assert.assertTrue(networkErrorAlertShown,
                "TS-005-06: 'No Internet Connection' alert must be shown while offline, confirming the " +
                "app surfaced the connectivity loss as visible error feedback rather than silently " +
                "swallowing it");

        Assert.assertTrue(appReactivatedStably,
                "TS-005-06: app must be back on either the Home screen or the video call screen after " +
                "Wi-Fi is restored and Airplane Mode is disabled, confirming it reactivated into a " +
                "stable state");

        log.info("TS-005-06 PASSED");
    }
}
