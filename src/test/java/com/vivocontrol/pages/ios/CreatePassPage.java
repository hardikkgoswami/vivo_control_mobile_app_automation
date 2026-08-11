package com.vivocontrol.pages.ios;

import com.vivocontrol.utils.WaitUtil;
import io.appium.java_client.AppiumBy;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;

/**
 * CreatePassPage — iOS
 *
 * Create Pass form — US-013 (Native Bridge Components), TS-013-02's fallback path
 * when no non-revoked digital pass already exists (see DigitalPassPage). Locators
 * confirmed via user-supplied live page source captures (2026-08-07/2026-08-10).
 *
 * "Create Pass"/"Name"/"Front Door" each appear twice in this screen's tree with
 * different element types (e.g. the "Name" label XCUIElementTypeOther vs. the actual
 * XCUIElementTypeTextField, the "Front Door" label StaticText vs. the
 * XCUIElementTypeSwitch control itself) — every locator here is typed to its specific
 * element type to avoid ambiguity, same reasoning as DigitalPassPage. Same story for
 * "Full Day": the ToggleButton container is XCUIElementTypeOther, its label is a
 * separate XCUIElementTypeStaticText — typing to Other disambiguates.
 *
 * Selecting "Full Day" swaps the form's schedule fields from "One Time"'s Start
 * Date/Time + Duration buttons to a Start Date/End Date pair — endDateField only
 * exists in the tree once Full Day is selected, so selectFullDaySchedule() must run
 * before selectEndDateAsNextMonthLastDay(). selectFullDaySchedule() taps
 * unconditionally rather than checking-then-tapping (2026-08-11 review) — an
 * earlier version read the toggle's "value" attribute and compared it to "1" to
 * skip the tap if already selected, but fullDayToggle is XCUIElementTypeOther (a
 * custom SwiftUI control), and the "1"/"0" convention that check assumed is a
 * UISwitch behavior, unconfirmed for this element type. The only caller
 * (TS-013-02) always hits this on a freshly opened Create Pass form where Full
 * Day isn't pre-selected, so the idempotency check wasn't actually needed —
 * tapping unconditionally avoids guessing at an unverified attribute.
 *
 * End Date opens a native XCUIElementTypeDatePicker in a popover (NOT a WebView/DOM
 * element — genuinely native UIKit, confirmed via live capture, 2026-08-10) with a
 * "Month" header button flanked by DatePicker.PreviousMonth/DatePicker.NextMonth, a
 * day-grid XCUIElementTypeCollectionView whose buttons are named "{Weekday}, {day}
 * {Month}" (today's cell gets a "Today, " prefix instead — irrelevant here since the
 * target is always next month), and a Toolbar with Reset/Done buttons.
 * selectEndDateAsNextMonthLastDay() assumes the picker opens on the current month and
 * taps Next Month exactly once, then computes "next month's last day" from the actual
 * current date (java.time.LocalDate.now(), NOT a hardcoded month) so the day/month
 * selected is always correct regardless of what day this test runs on.
 *
 * tapSubmitCreatePass() checks visibility before scrolling — a live capture
 * (2026-08-10) taken AFTER selecting Full Day showed the submit button already
 * visible without scrolling (Full Day's shorter form, with no Duration button row,
 * fits inside the viewport unlike One Time's taller form used when this page was
 * first built), so blindly scrolling every time risked scrolling PAST it.
 *
 * NOT YET run against the device — confirmed by structure, not yet by a passing test.
 */
public class CreatePassPage {

    private static final Logger log = LoggerFactory.getLogger(CreatePassPage.class);

    // The header is the only XCUIElementTypeOther named "Create Pass" on this screen —
    // the sidebar link, top-of-list link (previous screen), and submit button are all
    // different element types.
    private final By createPassHeader = By.xpath("//XCUIElementTypeOther[@name='Create Pass']");

    private final By nameField = By.xpath("//XCUIElementTypeTextField[@name='Name']");

    private final By fullDayToggle = By.xpath("//XCUIElementTypeOther[@name='Full Day']");

    // Only present in the tree once "Full Day" is selected — see class doc.
    private final By endDateField = By.xpath(
            "//XCUIElementTypeOther[@name='End Date *']/following-sibling::XCUIElementTypeOther[1]");

    // Native XCUIElementTypeDatePicker popover elements — confirmed via live capture, 2026-08-10.
    private final By datePickerNextMonthButton = AppiumBy.accessibilityId("DatePicker.NextMonth");
    private final By datePickerDoneButton = AppiumBy.accessibilityId("Done");

    private final By submitButton = By.xpath("//XCUIElementTypeButton[@name='Create Pass']");

    private By zoneToggle(String zoneName) {
        return By.xpath("//XCUIElementTypeSwitch[@name='" + zoneName + "']");
    }

    // Day cells are named "{Weekday}, {day} {Month}" (or "Today, {Weekday}, {day} {Month}"
    // for today's cell) — matching on ", {day} {Month}" hits either form and avoids
    // needing to know the weekday, which the app itself computes.
    private By dayCell(int day, String monthName) {
        return By.xpath("//XCUIElementTypeButton[contains(@name, ', " + day + " " + monthName + "')]");
    }

    @Step("Check if the Create Pass screen is displayed")
    public boolean isCreatePassScreenDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(createPassHeader);
        log.info("Create Pass screen displayed: {}", displayed);
        return displayed;
    }

    @Step("Enter visitor name '{name}'")
    public void enterVisitorName(String name) {
        log.info("Entering visitor name: '{}'", name);
        WaitUtil.waitForVisible(nameField).sendKeys(name);
    }

    @Step("Check if the '{zoneName}' zone toggle is selected")
    public boolean isZoneSelected(String zoneName) {
        String value = WaitUtil.waitForVisible(zoneToggle(zoneName)).getAttribute("value");
        boolean selected = "1".equals(value);
        log.info("Zone '{}' selected: {}", zoneName, selected);
        return selected;
    }

    @Step("Select the '{zoneName}' zone toggle (no-op if already selected)")
    public void selectZone(String zoneName) {
        if (isZoneSelected(zoneName)) {
            log.info("Zone '{}' already selected — no action needed", zoneName);
            return;
        }
        log.info("Tapping '{}' zone toggle", zoneName);
        WaitUtil.waitForClickable(zoneToggle(zoneName)).click();
    }

    @Step("Select 'Full Day' schedule type")
    public void selectFullDaySchedule() {
        log.info("Tapping 'Full Day' schedule toggle");
        WaitUtil.waitForClickable(fullDayToggle).click();
    }

    @Step("Open End Date picker, select next month's last date, and tap Done")
    public void selectEndDateAsNextMonthLastDay() {
        if (!WaitUtil.isElementVisible(endDateField)) {
            log.info("End Date field not yet visible after selecting Full Day — scrolling down");
            WaitUtil.scrollDown(1);
        }
        log.info("Tapping End Date field to open the calendar picker");
        WaitUtil.waitForClickable(endDateField).click();

        log.info("Tapping Next Month");
        WaitUtil.waitForClickable(datePickerNextMonthButton).click();

        LocalDate targetDate = LocalDate.now().plusMonths(1).with(TemporalAdjusters.lastDayOfMonth());
        String targetMonthName = targetDate.format(DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH));
        int targetDay = targetDate.getDayOfMonth();

        log.info("Tapping day {} of {}", targetDay, targetMonthName);
        WaitUtil.waitForClickable(dayCell(targetDay, targetMonthName)).click();

        log.info("Tapping Done on calendar picker");
        WaitUtil.waitForClickable(datePickerDoneButton).click();
    }

    @Step("Scroll down to and tap the Create Pass submit button")
    public void tapSubmitCreatePass() {
        if (!WaitUtil.isElementVisible(submitButton)) {
            log.info("Submit button not yet visible — scrolling down");
            WaitUtil.scrollDown(3);
        }
        log.info("Tapping Create Pass submit button");
        WaitUtil.waitForClickable(submitButton).click();
    }
}
