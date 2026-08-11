package com.vivocontrol.base;

import com.vivocontrol.pages.ios.IncomingCallPage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;

/**
 * CallBannerUtil
 *
 * Shared wait+tap+retry logic for the in-app incoming-call banner (see
 * IncomingCallPage's class doc for why it isn't accessibility-reachable and has to be
 * tapped by coordinate). Extracted from IOSCallFlowBaseTest so it can also be called
 * by test classes that can't extend that base class — e.g. VideoCallControlsTests
 * (US-010), which keeps one call alive across its whole suite and would have that
 * broken by IOSCallFlowBaseTest's captureOnFailure() terminating the app after every
 * test, and PushNotificationAndDeviceRegistrationTests (US-011), whose tests interleave
 * their own alert/permission checks around the banner tap.
 */
public final class CallBannerUtil {

    private static final Logger log = LoggerFactory.getLogger(CallBannerUtil.class);

    private CallBannerUtil() {}

    // The compact in-app banner isn't accessibility-reachable, so there's no locator to
    // wait on before tapping it — only a fixed delay estimate. VOIP push delivery timing
    // varies enough that a single fixed-delay blind tap sometimes lands before the banner
    // has actually rendered, missing it entirely (observed live, 2026-08-04: 8s wait +
    // tap, banner hadn't appeared yet, full-screen UI never showed within the following
    // 30s wait). Retrying the wait+tap+check cycle absorbs that variance without paying
    // one long fixed delay on every run regardless of how quickly the push actually arrives.
    public static void tapBannerUntilCallKitAppears(IncomingCallPage incomingCallPage, String testId) {
        int maxAttempts = 3;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            int waitSeconds = attempt == 1 ? 8 : 5;
            log.info("Banner tap attempt {}/{} — waiting {}s before tapping", attempt, maxAttempts, waitSeconds);
            try {
                Thread.sleep(waitSeconds * 1000L);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            }

            incomingCallPage.tapBannerByCoordinates();

            if (incomingCallPage.isDisplayed(10)) {
                log.info("Full-screen incoming call UI displayed on attempt {}/{}", attempt, maxAttempts);
                return;
            }
            log.warn("Full-screen incoming call UI not displayed after banner-tap attempt {}/{}",
                    attempt, maxAttempts);
        }
        Assert.fail(testId + " setup failed: full-screen incoming call UI never appeared after " +
                maxAttempts + " banner-tap attempts — banner tap coordinates in IncomingCallPage may " +
                "need calibration, or the VOIP push never arrived");
    }
}
