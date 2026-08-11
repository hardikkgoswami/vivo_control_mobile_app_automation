package com.vivocontrol.tests.ios.nativebridge;

import com.vivocontrol.base.DriverManager;
import com.vivocontrol.base.IOSCallFlowBaseTest;
import com.vivocontrol.pages.ios.CreatePassPage;
import com.vivocontrol.pages.ios.DigitalPassPage;
import com.vivocontrol.pages.ios.PermissionDialogPage;
import io.qameta.allure.*;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * NativeBridgeComponentsTests — iOS
 *
 * Test suite for US-013 (Native Bridge Components, P5) — TS-013-01 and TS-013-02.
 * The remaining 3 TS-013 scenarios were triaged not automatable: TS-013-03 (App Store
 * review prompt) can't render on this dev-signed build (config.properties:
 * ios.xcode.signing.id=Apple Development — SKStoreReviewController never shows UI
 * outside App Store/TestFlight); TS-013-04 (push token to JS callback) has no native
 * UI surface to observe in this project's native-elements-only WebView setup;
 * TS-013-05 (barcode scanner) — user confirmed 2026-08-07 there is no
 * barcode-scanning feature anywhere in the app.
 *
 * TS-013-01 flow (per user, 2026-08-07): reset the app's camera/microphone permission
 * state, log in, trigger a call from the web door panel, accept it, then assert +
 * allow the native camera permission alert, then assert + allow the native microphone
 * permission alert.
 *
 * The "reset" step uses DriverManager.resetIosCameraAndMicrophonePermissions()
 * ("mobile: resetPermission") rather than a full app reinstall — this project has no
 * .ipa/install-app setup for iOS (config.properties only defines app.path for
 * Android), and DriverManager.resetApp()'s "mobile: clearApp" is simulator-only on
 * this real device. "mobile: resetPermission" is a distinct WDA command confirmed to
 * work on real devices (Xcode SDK 11.4+) and reverts only this app's camera/microphone
 * TCC decision, without touching other apps or requiring reinstall. The app is
 * terminated and relaunched after the reset (matching IncomingVoipCallTests'
 * TS-009-05 terminate/relaunch precedent) so the running process picks up the reset
 * permission state cleanly rather than relying on an already-running session's cached
 * authorization view.
 *
 * These are the standard one-time iOS AVFoundation "Would Like to Access..." dialogs
 * (XCUIElementTypeAlert) — distinct from ActiveVideoCallPage's cameraPermissionAlert,
 * which is a CUSTOM app-rendered "Turn on camera" / "Yes" / "Not now" prompt shown
 * every call regardless of OS permission state. Both can appear in sequence on a
 * freshly-reset device, so this test also drains the custom prompt if it appears,
 * mirroring TS-009-02's existing "if displayed, allow" handling — otherwise the test
 * would hang waiting for the active call screen behind an unhandled alert.
 *
 * PermissionDialogPage originally used XCUIElementTypeAlert xpath locators — FAILED live
 * (2026-08-07): the OS-level permission alert is owned by com.apple.springboard on a
 * real device, a different process from the app under test, so it never appears in
 * findElement/page-source queries scoped to the AUT. Rewritten to use the "mobile:
 * alert" execute-method and the standard Selenium Alert API instead, both of which
 * talk to WDA's alert-specific endpoint independent of which process owns the alert —
 * see PermissionDialogPage's class doc for the full root-cause/fix writeup. Re-run
 * against the device with this fix, confirmed passing (2026-08-10).
 *
 * BOTH TS-013-01 and TS-013-02 CONFIRMED PASSING on a real run (2026-08-11) — camera
 * then microphone native permission alerts both appeared and were handled in order,
 * and the share flow found an existing non-revoked pass, opened its details, and
 * dismissed the native share sheet via its Close button. TS-013-02's create-pass
 * fallback path (CreatePassPage) was NOT exercised this run — see DigitalPassPage's
 * class doc.
 */
@Epic("Vivo Control iOS")
@Feature("US-013 — Native Bridge Components")
public class NativeBridgeComponentsTests extends IOSCallFlowBaseTest {

    private final PermissionDialogPage permissionDialog = new PermissionDialogPage();
    private final DigitalPassPage digitalPassPage = new DigitalPassPage();
    private final CreatePassPage createPassPage = new CreatePassPage();

    // ── TS-013-01 ────────────────────────────────────────────────────────────
    // AC-013-A: web app requests camera/microphone permission via NativeBridge ->
    // native iOS permission dialogs are presented and the result is sent back.

    @Test(priority = 0,
          description = "TS-013-01: Web requests camera permission -> iOS dialog shown, result returned to JS")
    @Story("US-013 Native Bridge Components")
    @Severity(SeverityLevel.CRITICAL)
    @Description("AC-013-A: Reset the app's camera/microphone permission state, trigger a call from the " +
                 "web door panel, accept it, and verify the native camera then microphone permission " +
                 "alerts are shown and can be allowed, letting the call proceed to the active video " +
                 "call screen.")
    public void cameraAndMicrophonePermissionDialogsShownAndAllowed() {
        log.info("Running TS-013-01");

        log.info("Resetting camera and microphone permissions so the native dialogs are shown again");
        DriverManager.resetIosCameraAndMicrophonePermissions();

        log.info("Terminating and relaunching the app so the reset permission state is picked up cleanly");
        DriverManager.terminateApp();
        DriverManager.activateApp();

        log.info("Verifying Home screen is displayed after relaunch");
        Assert.assertTrue(homePage.isDisplayed(),
                "TS-013-01 precondition failed: Home screen not visible after relaunch");

        triggerCallFromPanel("TS-013-01");

        log.info("Tapping Accept");
        incomingCallPage.tapAccept();

        log.info("Verifying native camera permission alert is displayed");
        Assert.assertTrue(permissionDialog.isSystemAlertDisplayed(15),
                "TS-013-01: native camera permission alert must be displayed after accepting the call");
        Assert.assertTrue(permissionDialog.isCameraPermissionAlertText(),
                "TS-013-01: displayed alert must be the camera permission dialog, got: " +
                permissionDialog.getSystemAlertText());
        permissionDialog.allowSystemAlert();

        log.info("Verifying native microphone permission alert is displayed");
        Assert.assertTrue(permissionDialog.isSystemAlertDisplayed(15),
                "TS-013-01: native microphone permission alert must be displayed after allowing camera");
        Assert.assertTrue(permissionDialog.isMicrophonePermissionAlertText(),
                "TS-013-01: displayed alert must be the microphone permission dialog, got: " +
                permissionDialog.getSystemAlertText());
        permissionDialog.allowSystemAlert();

        log.info("Allowing the app's custom 'Turn on camera' prompt, if shown");
        if (activeCallPage.isCameraPermissionAlertDisplayed()) {
            activeCallPage.allowCameraPermission();
        }

        log.info("Verifying video call screen is active after both permissions were allowed");
        Assert.assertTrue(activeCallPage.isVideoCallScreenDisplayed(),
                "TS-013-01: active video call screen must be displayed after allowing camera and microphone");

        log.info("Hanging up to leave the device in a stable state for the next test");
        activeCallPage.tapHangUp();

        log.info("TS-013-01 PASSED");
    }

    // ── TS-013-02 ────────────────────────────────────────────────────────────
    // AC-013-B: web app triggers a share action via NativeBridge -> the native share
    // sheet is presented. Digital Passes/Pass Details are WebView content (see
    // DigitalPassPage's class doc) — digitalPassPage.tapShareButton() taps the native
    // accessibility wrapper XCUITest exposes for that WebView's Share control, which is
    // what actually fires the NativeBridge share request this scenario is testing, not
    // a separately-implemented native share action. Flow (per user, 2026-08-07/
    // 2026-08-10): Digital Passes tab -> reuse an existing non-revoked pass if one
    // exists, otherwise create one -> open its details -> tap Share -> verify the
    // native share sheet appears.
    //
    // Submitting Create Pass navigates DIRECTLY to the new pass's own Pass Details
    // page (confirmed via live capture, 2026-08-10 — "Edit Pass"/"Revoke Pass" and
    // the just-entered visitor name are present), not back to the Digital Passes
    // list — so the create-path asserts Pass Details directly and skips the
    // find-and-tap-the-pass step the reuse-path still needs.

    @Test(priority = 1,
          description = "TS-013-02: Web requests share -> native share sheet opens with correct content")
    @Story("US-013 Native Bridge Components")
    @Severity(SeverityLevel.NORMAL)
    @Description("AC-013-B: Navigate to Digital Passes, ensure a non-revoked pass exists (creating one if " +
                 "not), open its details, tap Share, and verify the native share sheet is presented. " +
                 "\"Correct content\" is only partially verifiable — see DigitalPassPage class doc.")
    public void shareActionOpensNativeShareSheet() {
        log.info("Running TS-013-02");

        Assert.assertTrue(homePage.isDisplayed(),
                "TS-013-02 precondition failed: Home screen not visible — app must be logged in");

        log.info("Navigating to Digital Passes tab (bottom nav tab 2)");
        homePage.tapNavTab(2);
        Assert.assertTrue(digitalPassPage.isDigitalPassesScreenDisplayed(),
                "TS-013-02: Digital Passes screen must be displayed after tapping nav tab 2");

        if (!digitalPassPage.hasNonRevokedPass()) {
            log.info("No non-revoked pass found — creating one");
            digitalPassPage.tapCreatePassButton();
            Assert.assertTrue(createPassPage.isCreatePassScreenDisplayed(),
                    "TS-013-02 setup failed: Create Pass screen did not open");

            createPassPage.enterVisitorName("QA Automation " + System.currentTimeMillis());
            createPassPage.selectZone("Front Door");
            createPassPage.selectFullDaySchedule();
            createPassPage.selectEndDateAsNextMonthLastDay();
            createPassPage.tapSubmitCreatePass();

            log.info("Submitting Create Pass navigates directly to the new pass's Pass Details page");
            Assert.assertTrue(digitalPassPage.isPassDetailsDisplayed(),
                    "TS-013-02 setup failed: Pass Details screen must be displayed after creating a pass");
        } else {
            log.info("Existing non-revoked pass found — reusing it");
            digitalPassPage.tapFirstNonRevokedPass();
            Assert.assertTrue(digitalPassPage.isPassDetailsDisplayed(),
                    "TS-013-02: Pass Details screen must be displayed after tapping a non-revoked pass");
        }

        log.info("Tapping Share");
        digitalPassPage.tapShareButton();

        Assert.assertTrue(digitalPassPage.isShareSheetDisplayed(10),
                "TS-013-02: native share sheet must be displayed after tapping Share");

        log.info("Dismissing share sheet to leave the device in a stable state for the next test");
        digitalPassPage.dismissShareSheet();

        log.info("TS-013-02 PASSED");
    }
}
