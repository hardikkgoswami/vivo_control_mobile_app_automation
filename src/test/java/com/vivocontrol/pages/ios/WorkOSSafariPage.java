package com.vivocontrol.pages.ios;

import com.vivocontrol.utils.WaitUtil;
import io.appium.java_client.AppiumBy;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WorkOSSafariPage — iOS
 *
 * Page object for the in-app browser (TopBrowserBar / BottomBrowserToolbar) presented
 * for the WorkOS OAuth login (US-002). Confirmed via live Appium Inspector XML: this
 * browser renders as a child of the SAME XCUIElementTypeApplication window as the host
 * app (bundleId com.vivo.tenant.VivoTenant) — it is not a separate Safari.app process,
 * so no context or app switch is ever required, and even the WorkOS page's DOM (Email
 * field, "Continue with Google" link, etc.) is exposed as native XCUIElement nodes.
 *
 * Confirmed structure (Phone Login → "Sign in with email"):
 *   TopBrowserBar
 *     ├ Button[name='Done', label='Done']                          ← dismiss
 *     └ Button[name='URL', label='Address']                        ← tap to expand/edit
 *         └ Other[name='URL', label='Address']  value='<truncated host>'  ← compact text
 *   BottomBrowserToolbar → Back / Forward / Share / "Open in Safari" buttons
 *
 * The address bar shows only the truncated host (e.g. "nifty-dream-16-staging.authkit.app")
 * until tapped; tapping it is expected to reveal the full URL (with client_id,
 * redirect_uri, state) in an editable field. The exact locator for that EXPANDED state
 * is unverified — still need an Inspector capture of the address bar mid-edit — so
 * getAddressBarUrl() falls back through a couple of likely candidates and logs what it
 * finds either way.
 */
public class WorkOSSafariPage {

    private static final Logger log = LoggerFactory.getLogger(WorkOSSafariPage.class);

    // Left-to-right mark (U+200E) — iOS prefixes the address bar value with this;
    // Java's String.trim() only strips chars <= U+0020, so it must be stripped explicitly.
    private static final String LRM = "\u200E";

    // Locators — verified against live iOS XML source (Appium Inspector)
    private final By doneButton          = AppiumBy.accessibilityId("Done");
    private final By addressBarButton    = By.xpath("//XCUIElementTypeButton[@name='URL' and @label='Address']");
    private final By addressBarText      = By.xpath(
            "//XCUIElementTypeButton[@name='URL' and @label='Address']/XCUIElementTypeOther[@name='URL']");
    // Placeholder — the expanded/editable address bar hasn't been captured yet.
    private final By addressBarExpanded  = By.xpath(
            "//XCUIElementTypeTextField[@name='URL' or contains(@value, 'http')]");

    // ── Actions ──────────────────────────────────────────────────────────────

    @Step("Check if WorkOS in-app browser is displayed")
    public boolean isDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(doneButton) || WaitUtil.isElementPresent(addressBarButton);
        log.info("WorkOS in-app browser displayed: {}", displayed);
        return displayed;
    }

    @Step("Get WorkOS OAuth URL from the in-app browser address bar")
    public String getAddressBarUrl() {
        String url = readAddressBarValue(addressBarText);
        if (url != null && url.contains("client_id")) {
            log.info("WorkOS OAuth URL (compact bar already had full URL): {}", url);
            return url;
        }

        // Compact bar only shows the truncated host — tap it to expand to the full URL.
        log.info("Address bar shows truncated host ('{}') — tapping to expand", url);
        WaitUtil.waitForClickable(addressBarButton).click();

        String expanded = readAddressBarValue(addressBarExpanded);
        if (expanded != null && !expanded.isEmpty()) {
            log.info("WorkOS OAuth URL (expanded): {}", expanded);
            return expanded;
        }

        log.warn("Could not read expanded address bar — falling back to truncated host: {}", url);
        return url;
    }

    @Step("Dismiss WorkOS in-app browser")
    public void tapDone() {
        log.info("Tapping Done to dismiss the in-app browser");
        WaitUtil.waitForClickable(doneButton).click();
    }

    private String readAddressBarValue(By locator) {
        try {
            WebElement el = WaitUtil.waitForVisible(locator, 5);
            String value = el.getAttribute("value");
            if (value == null || value.isEmpty()) {
                value = el.getText();
            }
            return value != null ? value.replace(LRM, "").trim() : null;
        } catch (Exception e) {
            return null;
        }
    }
}
