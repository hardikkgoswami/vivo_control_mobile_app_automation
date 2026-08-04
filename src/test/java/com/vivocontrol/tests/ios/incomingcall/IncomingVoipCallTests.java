package com.vivocontrol.tests.ios.incomingcall;

import com.vivocontrol.base.DriverManager;
import com.vivocontrol.base.IOSCallFlowBaseTest;
import io.qameta.allure.*;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * IncomingVoipCallTests — iOS
 *
 * Test suite for US-009 — Receive Incoming VoIP Call (P3). Reuses the same
 * IncomingCallPage/ActiveVideoCallPage/DoorPanelPage infra already proven out for
 * US-005 (tests/ios/doorzoneunlock/DoorZoneUnlockTests.java) — the underlying
 * mechanism (web door panel places a call → VOIP push → CallKit) is identical; US-009
 * just tests the call-receipt surface itself rather than the in-call unlock action.
 *
 * Covers (of the tracker's 8 TS-009 scenarios, these 4 are feasible black-box — see
 * class doc below for why the remaining 4 aren't):
 *   TS-009-01 — VoIP push → CallKit full-screen UI shown with caller label
 *   TS-009-02 — Accept → VideoCallViewController shown, video connects
 *   TS-009-03 — Decline → panel's ringing state clears, no video screen shown
 *   TS-009-05 — VoIP push while app is killed → app relaunches, CallKit shown
 *
 * NOT automated (feasibility analysis, 2026-07-23):
 *   TS-009-04 (answered on another device → auto-dismissed) — would need a second
 *   device/session (e.g. the Android suite's call-answer flow) running in parallel;
 *   real coordination overhead, not a single-device test. No Android device was
 *   connected when this suite was built, and DriverManager only supports one active
 *   platform session at a time — skipped per user decision (2026-07-23), revisit once
 *   a second device is available.
 *   TS-009-06 (malformed payload → not presented, error logged) — no known hook to
 *   send a deliberately broken VOIP push from the web door panel (same blocker class
 *   as TS-005-03/04: no backend test hook).
 *   TS-009-07 (token validation succeeds before presentation) — no observable outcome
 *   distinct from TS-009-01's happy path without log/API access.
 *   TS-009-08 (push token registered on first launch) — nothing in the UI surfaces
 *   token registration; needs a backend endpoint or device log capture, neither of
 *   which exists in this suite.
 *
 * TS-009-01's caller-label assertion checks that the label CONTAINS "Visitor" — the
 * generic caller-ID this door panel's calls show, not a per-visitor custom name
 * (confirmed via IncomingCallPage's own class doc, live Appium Inspector capture,
 * 2026-07-20). Uses contains rather than exact equality because a real run
 * (2026-07-23) showed iOS wraps the value in invisible bidi-isolate marks
 * ("\u202AVisitor\u202C"), not a plain "Visitor" string. The AC's "ring sound plays" is not
 * verified — no audio capture in this framework.
 *
 * TS-009-02's "both video streams render within 5 seconds" (AC-009-B) is logged as a
 * timing observation, not hard-asserted — real network/media timing varies enough
 * that a hard 5s assertion would be flaky without being the actual thing under test.
 *
 * TS-009-05's use of IncomingCallPage.tapBannerByCoordinates() after
 * DriverManager.terminateApp() is CONFIRMED WORKING on a real run (2026-07-23) — the
 * same (140, 90) coordinate lands correctly whether Vivo Control was already
 * foregrounded or freshly relaunched by the VOIP push.
 *
 * TS-009-03 uses DoorPanelPage.isRingingClearedOnPanel() as a proxy for the miss event
 * — confirmed via a live run (2026-07-23) that there is no explicit "Missed"/"Declined"
 * text anywhere in the panel's page source after a decline; the panel just reverts to
 * its idle Call-button state (the ringing "Calling..." + Cancel button disappear).
 * This confirms the panel's ringing state cleared in response to the decline reaching
 * the server, but can't independently confirm the specific POST /events/{id}/miss
 * request fired — that would need a backend hook, same gap as TS-005-03/04/05.
 *
 * All four scenarios CONFIRMED PASSING on a real device (iPhone XR, iOS 18.6.2),
 * individually and run together as a class (2026-07-23). One class-level run did see
 * TS-009-02 fail on a blind banner-tap miss (tapBannerByCoordinates() landed wrong,
 * full-screen UI never appeared within 30s) — pre-existing flakiness in the shared
 * coordinate-tap mechanism (see IncomingCallPage's class doc), not a regression from
 * any scenario in this class; an immediate rerun passed clean 4/4.
 */
@Epic("Vivo Control iOS")
@Feature("US-009 — Receive Incoming VoIP Call")
public class IncomingVoipCallTests extends IOSCallFlowBaseTest {

    // homePage/incomingCallPage/activeCallPage/doorPanel + setUp/resetBeforeEachTest/
    // captureOnFailure/tearDown/triggerCallFromPanel are all inherited from
    // IOSCallFlowBaseTest — nothing class-specific to add here.

    // ── TS-009-01 ────────────────────────────────────────────────────────────
    // AC-009-A: VoIP push triggers CallKit UI with the caller's label.

    @Test(priority = 0,
          description = "TS-009-01: VoIP push received → CallKit native call UI shown with caller name")
    @Story("US-009 Receive Incoming VoIP Call")
    @Severity(SeverityLevel.CRITICAL)
    @Description("AC-009-A: Trigger a call from the web door panel and verify the CallKit full-screen " +
                 "incoming call UI appears with the caller label populated. Ring sound is not verified " +
                 "(no audio capture in this framework).")
    public void voipPushShowsCallKitUiWithCallerName() {
        log.info("Running TS-009-01");

        // triggerCallFromPanel() guarantees the full-screen incoming call UI is already
        // displayed (retries the banner tap internally) — no need to re-check it here.
        triggerCallFromPanel("TS-009-01");

        String callerLabel = incomingCallPage.getCallerLabelText();
        log.info("Caller label text on incoming call UI: '{}'", callerLabel);
        // Contains, not equals — iOS wraps this value in invisible bidi-isolate marks
        // (confirmed on a real run, 2026-07-23: raw text was "\u202AVisitor\u202C", not
        // a plain "Visitor"), so an exact match is brittle to formatting, not content.
        Assert.assertTrue(callerLabel != null && callerLabel.contains("Visitor"),
                "TS-009-01: caller label must show 'Visitor' on the CallKit incoming call UI, got: '" +
                callerLabel + "'");

        log.info("Declining to leave the device in a stable state for the next test");
        incomingCallPage.tapDecline();

        log.info("TS-009-01 PASSED");
    }

    // ── TS-009-02 ────────────────────────────────────────────────────────────
    // AC-009-B: Accepting presents the video screen and connects to the Twilio room.

    @Test(priority = 1,
          description = "TS-009-02: Accept call → VideoCallViewController shown, Twilio connects")
    @Story("US-009 Receive Incoming VoIP Call")
    @Severity(SeverityLevel.CRITICAL)
    @Description("AC-009-B: Trigger a call, tap Accept, allow the camera permission prompt if shown, " +
                 "and verify the active video call screen is displayed. The AC's '5 seconds' render " +
                 "budget is logged as a timing observation, not hard-asserted.")
    public void acceptCallShowsVideoScreen() {
        log.info("Running TS-009-02");

        // triggerCallFromPanel() guarantees the full-screen incoming call UI is already
        // displayed (retries the banner tap internally) — no need to re-check it here.
        triggerCallFromPanel("TS-009-02");

        log.info("Tapping Accept");
        incomingCallPage.tapAccept();

        log.info("Allowing camera permission popup, if shown");
        if (activeCallPage.isCameraPermissionAlertDisplayed()) {
            activeCallPage.allowCameraPermission();
        }

        // Timed from here, not from Accept: isCameraPermissionAlertDisplayed() goes
        // through a bare findElement() (WaitUtil.isElementPresent()), which burns the
        // full implicit.wait (10s) when the alert is absent — counting that against
        // AC-009-B's 5s render budget would make the logged value not actually a render
        // time. This starts the clock once permission-handling is done, so it only
        // measures the video screen's own appearance.
        long renderStartMs = System.currentTimeMillis();

        log.info("Verifying video call screen is active");
        Assert.assertTrue(activeCallPage.isVideoCallScreenDisplayed(),
                "TS-009-02: active video call screen must be displayed after accepting");

        long renderMs = System.currentTimeMillis() - renderStartMs;
        log.info("Video call screen rendered {} ms after camera-permission handling completed " +
                "(AC-009-B budget: 5000 ms)", renderMs);
        if (renderMs > 5000) {
            log.warn("Video call screen took {} ms to render, exceeding AC-009-B's 5 s budget", renderMs);
        }

        log.info("Hanging up to leave the device in a stable state for the next test");
        activeCallPage.tapHangUp();

        log.info("TS-009-02 PASSED");
    }

    // ── TS-009-03 ────────────────────────────────────────────────────────────
    // AC-009-C: Declining must not present the video screen, and the miss event must
    // reach the server. DoorPanelPage.isRingingClearedOnPanel() is used as a proxy for
    // the latter — see class doc for why the specific POST /events/{id}/miss request
    // isn't independently verifiable black-box.

    @Test(priority = 2,
          description = "TS-009-03: Decline call → miss event API called, no video screen shown")
    @Story("US-009 Receive Incoming VoIP Call")
    @Severity(SeverityLevel.NORMAL)
    @Description("AC-009-C: Trigger a call, tap Decline, and verify the video call screen is never " +
                 "shown. Also verifies the web door panel's ringing/Cancel state clears in response — " +
                 "a proxy signal that the decline reached the server, since the specific miss-event API " +
                 "call isn't independently observable black-box.")
    public void declineCallShowsNoVideoScreenAndClearsRingingOnPanel() {
        log.info("Running TS-009-03");

        // triggerCallFromPanel() guarantees the full-screen incoming call UI is already
        // displayed (retries the banner tap internally) — no need to re-check it here.
        triggerCallFromPanel("TS-009-03");

        log.info("Tapping Decline");
        incomingCallPage.tapDecline();

        log.info("Verifying no video call screen appears after declining");
        Assert.assertFalse(activeCallPage.isCallStillActive(),
                "TS-009-03: video call screen must NOT be displayed after declining");

        log.info("Verifying the door panel's ringing/Cancel state clears");
        Assert.assertTrue(doorPanel.isRingingClearedOnPanel(),
                "TS-009-03: door panel's ringing/Cancel UI must clear after decline");

        log.info("TS-009-03 PASSED");
    }

    // ── TS-009-05 ────────────────────────────────────────────────────────────
    // AC-009-E: A VoIP push must relaunch a killed app and present CallKit.

    @Test(priority = 3,
          description = "TS-009-05: VoIP push when app is killed → app relaunches, CallKit shown")
    @Story("US-009 Receive Incoming VoIP Call")
    @Severity(SeverityLevel.NORMAL)
    @Description("AC-009-E: Terminate the app process, trigger a call from the web door panel, and " +
                 "verify the CallKit full-screen incoming call UI still appears — proving iOS relaunched " +
                 "the app in the background to handle the VOIP push.")
    public void voipPushWhenAppKilledRelaunchesAndShowsCallKit() {
        log.info("Running TS-009-05");

        log.info("Terminating the app to simulate the process not running");
        DriverManager.terminateApp();

        log.info("Calling from the web door panel");
        doorPanel.open();
        Assert.assertTrue(doorPanel.isLoaded(), "TS-009-05 setup failed: door panel did not load");
        doorPanel.clickCallButton();

        // Retries the wait+tap+check cycle (same as triggerCallFromPanel()) rather than a
        // single fixed-delay blind tap — VOIP push delivery timing varies enough that one
        // attempt sometimes lands before the banner has rendered, missing it entirely.
        // Also guarantees incomingCallPage.isDisplayed() is true by the time this returns.
        tapBannerUntilCallKitAppears("TS-009-05");

        log.info("Declining to leave the device in a stable state for the next test");
        incomingCallPage.tapDecline();

        log.info("TS-009-05 PASSED");
    }
}
