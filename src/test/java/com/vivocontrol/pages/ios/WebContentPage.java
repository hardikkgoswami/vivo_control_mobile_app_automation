package com.vivocontrol.pages.ios;

import com.vivocontrol.base.DriverManager;
import com.vivocontrol.utils.WaitUtil;
import io.appium.java_client.AppiumBy;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WebContentPage — iOS
 *
 * Page object for the Hotwire/Turbo-driven in-app web content — US-012 (Authenticated
 * WebView Loading). Mirrors Android's WebContentPage.java in spirit (same underlying
 * feature, different tracker/TS numbering): iOS's WKWebView content is likewise
 * exposed as native-accessible XCUIElement nodes with no webview/chromedriver context
 * switch needed — already proven by WorkOSSignInPage.java ("the WebView's DOM is
 * exposed as native XCUIElement nodes... no webview/chromedriver context switch is
 * needed") and by HomePage's own locators (XCUIElementTypeLink nodes under an
 * XCUIElementTypeOther[@name='navigation'] container — DOM element types, not native
 * UIKit ones).
 *
 * isWebContentLoaded() intentionally checks the dynamic, personalized welcome text
 * (includes the user's name) rather than the static logo image HomePage.isDisplayed()
 * uses — the logo could plausibly be a native shell element present before the
 * WebView's own content renders, the same "shell vs. content" distinction Android's
 * WebContentPage draws between home_navigator_host (present before content loads) and
 * hotwire_webView_container (the content itself). Personalized welcome text can only
 * come from the authenticated session's rendered content, not a static shell.
 *
 * isNetworkErrorAlertDisplayed()/dismissNetworkErrorAlert() reuse the exact "No
 * Internet Connection" native alert locator already CONFIRMED WORKING live
 * (2026-07-23) in ActiveVideoCallPage — that locator is a generic
 * XCUIElementTypeAlert match, not scoped to the video-call screen, so it's the
 * established, already-proven mechanism this app uses for network errors app-wide
 * rather than a newly-guessed WebView-specific error element.
 *
 * isWebViewPresent()/isFrontDoorDisplayed() — US-012 / TS-012-01, added 2026-08-05.
 * "Welcome, Hardik Goswami", "Unit 1", and "Front Door" accessibility ids CONFIRMED via
 * live Appium page source captured by the user on this device.
 *
 * TS-012-02's back navigation went through TWO failed guesses at a back-button locator
 * (2026-08-06): first a positional xpath under XCUIElementTypeNavigationBar, then
 * accessibilityId("Back") — both generic guesses, both failed live. A third attempt
 * (an edge-swipe-from-left gesture, sidestepping the need for any specific locator)
 * was written but never run before being superseded by this: the user captured the
 * REAL page source of the Digital Passes screen (reached via the 2nd bottom nav tab —
 * see HomePage.tapNavTab(2), same unnamed-link-by-position pattern HomePage already
 * documents) and it shows an unnamed XCUIElementTypeLink at x=16,y=129,w=40,h=41 —
 * positioned immediately below the banner, top-left, icon-sized — as the FIRST direct
 * child Link of the page's outer content wrapper
 * (XCUIElementTypeOther[@name="Vivo Control"]). That's backLink below: a real,
 * XML-derived locator, not a generic guess. digitalPassesHeader
 * (accessibilityId("Digital Passes"), also confirmed in that same capture) is used as
 * the "did we actually reach the detail screen" signal, replacing the earlier "Front
 * Door disappeared" proxy with something directly confirmed present on that screen.
 * NOT YET run against the device — confirmed by structure, not yet by a passing test.
 */
public class WebContentPage {

    private static final Logger log = LoggerFactory.getLogger(WebContentPage.class);

    // Same locator as HomePage.welcomeText — dynamic, personalized content that can
    // only render from an authenticated session, not a static shell.
    private final By welcomeText = By.xpath("//XCUIElementTypeStaticText[contains(@name, 'Welcome,')]");

    // Confirmed via live Appium Inspector XML (2026-07-23) — see ActiveVideoCallPage's
    // identical locator/history for the full finding.
    private final By networkErrorAlert = By.xpath("//XCUIElementTypeAlert[@name='No Internet Connection']");
    private final By networkErrorOkayButton = By.xpath(
            "//XCUIElementTypeAlert[@name='No Internet Connection']//XCUIElementTypeButton[@name='Okay']");

    // TS-012-01 — CONFIRMED live: the Hotwire WebView itself is present as a plain
    // XCUIElementTypeWebView node in the accessibility tree.
    private final By webView = AppiumBy.className("XCUIElementTypeWebView");

    // TS-012-01/02 — CONFIRMED via live Appium page source (user capture, 2026-08-05).
    private final By unitOne   = AppiumBy.accessibilityId("Unit 1");
    private final By frontDoor = AppiumBy.accessibilityId("Front Door");

    // TS-012-02 — CONFIRMED via live Appium page source of the Digital Passes screen
    // (user capture, 2026-08-06). See class doc for the full derivation.
    private final By digitalPassesHeader = AppiumBy.accessibilityId("Digital Passes");
    private final By backLink = By.xpath("//XCUIElementTypeOther[@name=\"Vivo Control\"]/XCUIElementTypeLink[1]");

    @Step("Check if authenticated web content has loaded (dynamic welcome text rendered)")
    public boolean isWebContentLoaded() {
        try {
            WaitUtil.waitForVisible(welcomeText, 15);
            log.info("Authenticated web content loaded — welcome text visible");
            return true;
        } catch (Exception e) {
            log.warn("Web content did not render within 15 s — welcome text not visible: {}", e.getMessage());
            return false;
        }
    }

    @Step("Check if the Hotwire WKWebView element is present")
    public boolean isWebViewPresent() {
        boolean present = !DriverManager.getDriver().findElements(webView).isEmpty();
        log.info("XCUIElementTypeWebView present: {}", present);
        return present;
    }

    @Step("Check if 'Unit 1' is displayed")
    public boolean isUnitDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(unitOne);
        log.info("'Unit 1' displayed: {}", displayed);
        return displayed;
    }

    @Step("Check if 'Front Door' is displayed")
    public boolean isFrontDoorDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(frontDoor);
        log.info("'Front Door' displayed: {}", displayed);
        return displayed;
    }

    @Step("Tap 'Front Door' to navigate to its detail screen")
    public void tapFrontDoor() {
        log.info("Tapping 'Front Door'");
        WaitUtil.waitForClickable(frontDoor).click();
    }

    @Step("Check if the Digital Passes screen is displayed")
    public boolean isDigitalPassesScreenDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(digitalPassesHeader);
        log.info("Digital Passes screen displayed: {}", displayed);
        return displayed;
    }

    @Step("Tap the back link to return from the Digital Passes screen")
    public void tapBackLink() {
        log.info("Tapping back link");
        WaitUtil.waitForClickable(backLink).click();
    }

    @Step("Check if 'No Internet Connection' alert is displayed")
    public boolean isNetworkErrorAlertDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(networkErrorAlert);
        log.info("'No Internet Connection' alert displayed: {}", displayed);
        return displayed;
    }

    @Step("Dismiss 'No Internet Connection' alert")
    public void dismissNetworkErrorAlert() {
        log.info("Tapping Okay to dismiss 'No Internet Connection' alert");
        WaitUtil.waitForClickable(networkErrorOkayButton).click();
    }
}
