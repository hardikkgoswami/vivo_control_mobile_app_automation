package com.vivocontrol.pages.ios;

import com.vivocontrol.base.DriverManager;
import com.vivocontrol.utils.WaitUtil;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.ios.IOSDriver;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebElement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * DigitalPassPage — iOS
 *
 * Digital Passes list + Pass Details screens — US-013 (Native Bridge Components),
 * TS-013-02. Reached via HomePage.tapNavTab(2), same bottom-nav pattern already
 * confirmed by WebContentPage/AuthenticatedWebViewLoadingTests (US-012 / TS-012-02).
 * Distinct from WebContentPage, which only covers the minimal "did we reach this
 * screen, can we get back" check for US-012 — this page object drives the actual
 * pass list/detail/share flow for US-013.
 *
 * Digital Passes/Pass Details are WebView-rendered content, like the rest of this
 * app (see NativeBridgeComponentsTests' class doc on the "native-elements-only
 * WebView setup") — not native UIKit/SwiftUI screens. The XCUIElementType* locators
 * throughout this class target the native accessibility wrappers XCUITest exposes
 * for that WebView content, the same way WebContentPage's locators do; tapping
 * shareButton is what fires the WebView's NativeBridge share request that
 * TS-013-02 (AC-013-B) actually exercises, not a purely native share action.
 *
 * Locators confirmed via user-supplied live page source captures (2026-08-07) of
 * three screens: the Digital Passes list (with a revoked pass line item), the Pass
 * Details screen, and Create Pass. "Create Pass" appears FOUR times in the tree with
 * different element types (an XCUIElementTypeOther header, a hidden
 * XCUIElementTypeLink in a collapsed sidebar, a visible XCUIElementTypeLink at the
 * top of the list, and — on the Create Pass screen itself — a submit
 * XCUIElementTypeButton), so every locator here is scoped by element type/structure
 * rather than a bare accessibility id, to avoid ambiguity.
 *
 * Pass line items: each is one XCUIElementTypeLink whose accessible name concatenates
 * "{Visitor} {Status?} {Zone} Valid until {date}" — the one captured revoked example
 * has "Revoked" injected into that name. hasNonRevokedPass()/findFirstNonRevokedPassLink()
 * deliberately use an EXCLUDE-"Revoked" strategy (match any link containing "Valid
 * until", then filter out ones containing "Revoked") rather than a positive match on
 * some "Active" keyword — the exact wording of a non-revoked pass's name was not
 * captured live, so a positive-keyword match risked being wrong; exclusion only
 * assumes "Revoked" itself is present when revoked, which IS confirmed.
 *
 * isPassDetailsDisplayed() checks the "Edit Pass" link rather than the "Pass Details"
 * header — see its field doc for why (header can be off-screen after Create Pass
 * lands scrolled to the bottom; Edit Pass also only renders for non-revoked passes).
 *
 * isShareSheetDisplayed()/dismissShareSheet() key off "shareSheet.activity.contentView"
 * / "header.closeButton" — accessibility identifiers, not a generic XCUIElementTypeSheet
 * match.
 *
 * CONFIRMED via live run (2026-08-11, TS-013-02, reuse-existing-pass path):
 * isDigitalPassesScreenDisplayed(), passList/hasNonRevokedPass()/
 * findFirstNonRevokedPassLink()/tapFirstNonRevokedPass() (found "...Valid until Sep 30,
 * 2026 11:59 PM", confirming both the "Valid until" predicate and the /following-sibling::
 * axis fix), isPassDetailsDisplayed() via editPassLink, tapShareButton(),
 * isShareSheetDisplayed() and dismissShareSheet()'s Close-button branch (the
 * swipe-down fallback branch was not exercised, since Close succeeded).
 *
 * NOT YET exercised live: createPassTopLink/tapCreatePassButton() — that run reused
 * an existing non-revoked pass rather than taking the create-pass fallback path, so
 * CreatePassPage (Full Day toggle, End Date picker, submit-scroll) remains unconfirmed.
 */
public class DigitalPassPage {

    private static final Logger log = LoggerFactory.getLogger(DigitalPassPage.class);

    private final By digitalPassesHeader = AppiumBy.accessibilityId("Digital Passes");

    // The visible "Create Pass" link at the top of the list — scoped as the first
    // XCUIElementTypeLink following the "Digital Passes" header, to skip past the
    // hidden sidebar's same-named link (see class doc).
    private final By createPassTopLink = By.xpath(
            "//XCUIElementTypeOther[@name='Digital Passes']/following-sibling::XCUIElementTypeLink[@name='Create Pass'][1]");

    // Any pass line item — see class doc for the exclude-"Revoked" strategy. The
    // "Valid until" predicate is required, not cosmetic: without it this matches every
    // XCUIElementTypeLink after "Create Pass" (nav links, footer links, etc.), and any
    // one of those lacking "Revoked" in its name would be misread as a non-revoked pass.
    // Single-slash /following-sibling:: (not //following-sibling::, which is shorthand
    // for descendant-or-self::node()/following-sibling:: and would evaluate the axis
    // from every descendant of the Create Pass link too, not just the link itself) —
    // same direct-sibling pattern as createPassTopLink above.
    private final By passList = By.xpath(
            "//XCUIElementTypeLink[@name=\"Create Pass\"]/following-sibling::XCUIElementTypeLink[contains(@name, \"Valid until\")]");

    // The "Pass Details" header (top of screen) is unreliable as a screen-detection
    // signal: submitting Create Pass lands scrolled to the BOTTOM of the new pass's
    // details page (confirmed via live capture, 2026-08-10), where the header is
    // present but visible=false. "Edit Pass" is used instead — it's near the bottom
    // (reliably on-screen right after creation) AND only renders for non-revoked
    // passes (the earlier revoked-pass capture had no Edit Pass/Revoke Pass actions
    // at all), so its presence doubles as confirmation this is an editable,
    // non-revoked pass — exactly what every caller of isPassDetailsDisplayed() in
    // this flow actually needs.
    private final By editPassLink = By.xpath("//XCUIElementTypeLink[@name='Edit Pass']");
    private final By shareButton = By.xpath("//XCUIElementTypeButton[@name='Share']");

    // Specific accessibility identifiers, not a generic XCUIElementTypeSheet match —
    // confirmed via live run (2026-08-11), see class doc.
    private final By shareSheet = By.xpath("//XCUIElementTypeOther[@name=\"shareSheet.activity.contentView\"]");
    private final By shareSheetCloseButton = By.xpath("//XCUIElementTypeButton[@name=\"header.closeButton\"]");

    @Step("Check if the Digital Passes list screen is displayed")
    public boolean isDigitalPassesScreenDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(digitalPassesHeader);
        log.info("Digital Passes screen displayed: {}", displayed);
        return displayed;
    }

    @Step("Tap the 'Create Pass' link at the top of the Digital Passes list")
    public void tapCreatePassButton() {
        log.info("Tapping 'Create Pass' link on Digital Passes list");
        WaitUtil.waitForClickable(createPassTopLink).click();
    }

    @Step("Find the first non-revoked pass link, if any")
    private WebElement findFirstNonRevokedPassLink() {
        List<WebElement> passLinks = DriverManager.getDriver().findElements(passList);
        for (WebElement link : passLinks) {
            String name = link.getAttribute("name");
            log.info("Attribute Name :: " + name);
            if (name != null && !name.contains("Revoked")) {
                log.info("Found non-revoked pass: " + name);
                return link;
            }
        }
        return null;
    }

    @Step("Check whether a non-revoked digital pass exists in the list")
    public boolean hasNonRevokedPass() {
        boolean found = findFirstNonRevokedPassLink() != null;
        log.info("Non-revoked digital pass exists: {}", found);
        return found;
    }

    @Step("Tap the first non-revoked digital pass to open its details page")
    public void tapFirstNonRevokedPass() {
        WebElement pass = findFirstNonRevokedPassLink();
        if (pass == null) {
            throw new NoSuchElementException("No non-revoked digital pass link found to tap");
        }
        log.info("Tapping non-revoked pass: '{}'", pass.getAttribute("name"));
        pass.click();
    }

    @Step("Check if the Pass Details screen is displayed (via the 'Edit Pass' link)")
    public boolean isPassDetailsDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(editPassLink);
        log.info("Pass Details screen displayed: {}", displayed);
        return displayed;
    }

    @Step("Tap the 'Share' button on the Pass Details screen")
    public void tapShareButton() {
        log.info("Tapping 'Share' button on Pass Details screen");
        WaitUtil.waitForClickable(shareButton).click();
    }

    @Step("Wait up to {timeoutSeconds} s for the native share sheet to appear")
    public boolean isShareSheetDisplayed(int timeoutSeconds) {
        try {
            WaitUtil.waitForVisible(shareSheet, timeoutSeconds);
            log.info("Native share sheet displayed");
            return true;
        } catch (Exception e) {
            log.warn("Native share sheet not displayed within {} s: {}", timeoutSeconds, e.getMessage());
            return false;
        }
    }

    @Step("Dismiss the native share sheet")
    public void dismissShareSheet() {
        try {
            log.info("Tapping Close to dismiss the native share sheet");
            WaitUtil.waitForClickable(shareSheetCloseButton).click();
        } catch (Exception e) {
            log.warn("Could not tap Close on share sheet — falling back to swipe-down dismiss: {}", e.getMessage());
            ((IOSDriver) DriverManager.getDriver()).executeScript("mobile: swipe", java.util.Map.of("direction", "down"));
        }
    }
}
