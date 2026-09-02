package com.vivocontrol.pages.ios;

import com.vivocontrol.utils.WaitUtil;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * InAppLanguageSwitchingPage — iOS
 *
 * Page object for the "Edit Basic Information" screen (reached via
 * AccountPage.navigateToEditProfile()) — US-014 (In-App Language Switching).
 * Holds the English/Spanish toggle pair and Save button driving TS-014-01/03/04.
 *
 * All locators from live Appium page source the user captured on-device 2026-08-12
 * (English-selected state of this screen). englishToggle/spanishToggle target the
 * XCUIElementTypeOther ToggleButton nodes specifically — each has a sibling
 * XCUIElementTypeStaticText with the same name, so the xpath is scoped to the Other
 * element type to avoid ambiguity. The pair behaves as a mutually-exclusive radio
 * group (value="1"/"0" in the capture), so selecting one is enough — no need to
 * also deselect the other.
 *
 * BUG FOUND 2026-08-12 via a live TS-014-04 run: this ENTIRE screen localizes, not
 * just the Account screen — "Basic Information" -> "Información básica", "Save" ->
 * "Guardar", and even the toggle labels themselves: "English" -> "Inglés", "Spanish"
 * -> "Español". The original locators were English-only and worked for TS-014-01
 * only because that test's capture happened to be taken while the account was still
 * English going into this screen; TS-014-04 opens this same screen from an
 * already-Spanish account and every original locator failed to match. Fixed by
 * pulling the live Spanish page source directly via the Appium REST API (raw
 * session, not through a test) and combining EN/ES in each locator, same pattern as
 * AccountPage's userInfoHeaderText/signOutButtonLocalized. CONFIRMED via a passing
 * live run of TS-014-04 (2026-08-12), which opens this screen with Spanish already
 * active and exercises the fixed locators end to end.
 */
public class InAppLanguageSwitchingPage {

    private static final Logger log = LoggerFactory.getLogger(InAppLanguageSwitchingPage.class);

    private final By basicInformationHeader = By.xpath(
            "//XCUIElementTypeOther[@name='Basic Information' or @name='Información básica']");
    private final By saveButton = By.xpath(
            "//XCUIElementTypeButton[@name='Save' or @name='Guardar']");
    private final By englishToggle = By.xpath(
            "//XCUIElementTypeOther[@name='English' or @name='Inglés']");
    private final By spanishToggle = By.xpath(
            "//XCUIElementTypeOther[@name='Spanish' or @name='Español']");

    // ── Actions ──────────────────────────────────────────────────────────────

    @Step("Select Spanish language toggle")
    public void selectSpanish() {
        log.info("Selecting Spanish language toggle");
        WaitUtil.waitForClickable(spanishToggle).click();
    }

    @Step("Select English language toggle")
    public void selectEnglish() {
        log.info("Selecting English language toggle");
        WaitUtil.waitForClickable(englishToggle).click();
    }

    @Step("Tap Save to apply language change")
    public AccountPage tapSave() {
        log.info("Tapping Save to apply language change");
        WaitUtil.waitForClickable(saveButton).click();
        return new AccountPage();
    }

    // ── Assertions ───────────────────────────────────────────────────────────

    @Step("Check if Edit Basic Information screen is displayed")
    public boolean isDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(basicInformationHeader);
        log.info("Edit Basic Information screen displayed: {}", displayed);
        return displayed;
    }
}
