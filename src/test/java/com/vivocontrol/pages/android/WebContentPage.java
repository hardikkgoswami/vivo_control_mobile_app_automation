package com.vivocontrol.pages.android;

import com.vivocontrol.utils.WaitUtil;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WebContentPage — Android
 *
 * Page Object for VivoWebFragment — the Hotwire/Turbo-driven in-app web screens
 * (US-012). This is Hotwire Native for Android: the WebView is hosted inside a
 * 'hotwire_view' → 'hotwire_webView_container' hierarchy, and its rendered DOM is
 * exposed to UiAutomator2 as native-accessible child nodes — no Chromedriver
 * context switch needed. Confirmed via Appium Inspector XML on the Home screen:
 *
 *   FrameLayout[@resource-id='home_navigator_host']  (present even before content loads —
 *                                                       this is what HomePage.isDisplayed() checks)
 *     └ FrameLayout[@resource-id='hotwire_view']
 *         └ ViewGroup[@resource-id='hotwire_webView_container']
 *             └ WebView (text="Vivo Control" — page title)
 *                 ├ View[@resource-id='mobile-header-permanent']
 *                 ├ View[@resource-id='mobile-content']   ← rendered page body (Home URL specific)
 *                 └ View[@resource-id='mobile-footer-permanent']
 *                      └ NavigationView (home / digital_passes / amenity_bookings / tickets / account)
 *
 * webContentLoadedIndicator uses 'hotwire_webView_container' rather than the outer
 * 'home_navigator_host' shell (already covered by HomePage.isDisplayed()) so this
 * verifies the Hotwire WebView itself, not just the native navigation frame around
 * it — and it's reusable across any Hotwire-routed screen, not just Home.
 *
 * REMAINING PLACEHOLDERS — not covered by the Home screen XML above, still need
 * verification via Appium Inspector on the actual screen/state each applies to:
 *   - offlineErrorHeading: the error screen VivoWebFragment shows when the home
 *     URL fails to load with no network
 *   - bottomSheetContainer: the native container Hotwire's path configuration
 *     uses to present a "modal" rule as a bottom sheet
 */
public class WebContentPage {

    private static final Logger log = LoggerFactory.getLogger(WebContentPage.class);

    // Confirmed via Appium Inspector XML (Home screen, logged-in state)
    private final By hotwireView             = By.xpath("//android.widget.FrameLayout[@resource-id='com.vivotenant:id/hotwire_view']");
    private final By webContentLoadedIndicator = By.xpath("//android.view.ViewGroup[@resource-id='com.vivotenant:id/hotwire_webView_container']");

    // ── Locators (PLACEHOLDER — verify via Appium Inspector) ─────────────────
    private final By offlineErrorHeading       = By.xpath("//android.widget.ScrollView[@resource-id='com.vivotenant:id/hotwire_error_container']");
    private final By bottomSheetContainer      = By.xpath("//*[@resource-id='com.vivotenant:id/bottom_sheet_container']");

    // ── Assertions ─────────────────────────────────────────────────────────

    @Step("Check if the Hotwire WebView fragment is attached (hotwire_view present)")
    public boolean isHotwireViewDisplayed() {
        try {
            WaitUtil.waitForVisible(hotwireView, 15);
            log.info("Hotwire view container visible");
            return true;
        } catch (Exception e) {
            log.warn("Hotwire view container not visible within 15 s: {}", e.getMessage());
            return false;
        }
    }

    @Step("Check if web content has loaded (Hotwire WebView container rendered)")
    public boolean isWebContentLoaded() {
        try {
            WaitUtil.waitForVisible(webContentLoadedIndicator, 15);
            log.info("Hotwire WebView container visible — web content loaded");
            return true;
        } catch (Exception e) {
            log.warn("Hotwire WebView container not visible within 15 s: {}", e.getMessage());
            return false;
        }
    }

    @Step("Check if offline error screen is displayed")
    public boolean isOfflineErrorDisplayed() {
        try {
            WaitUtil.waitForVisible(offlineErrorHeading, 10);
            log.info("Offline error screen visible");
            return true;
        } catch (Exception e) {
            log.warn("Offline error screen not visible within 10 s: {}", e.getMessage());
            return false;
        }
    }

    @Step("Check if a Hotwire path-configuration modal is presented as a bottom sheet")
    public boolean isBottomSheetDisplayed() {
        try {
            WaitUtil.waitForVisible(bottomSheetContainer, 10);
            log.info("Bottom sheet container visible");
            return true;
        } catch (Exception e) {
            log.warn("Bottom sheet container not visible within 10 s: {}", e.getMessage());
            return false;
        }
    }
}
