package com.vivocontrol.pages.ios;

import com.vivocontrol.utils.WaitUtil;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HomePage {

    private static final Logger log = LoggerFactory.getLogger(HomePage.class);

    // Logo in the banner — visible=true when authenticated; primary home screen anchor
    private final By logoImage       = By.xpath("//XCUIElementTypeImage[@name='Vivo Control']");

    // Welcome text is dynamic (includes user name) — match on the prefix
    private final By welcomeText     = By.xpath("//XCUIElementTypeStaticText[contains(@name, 'Welcome,')]");

    // Door panel elements
    private final By slideToOpen     = By.xpath("//XCUIElementTypeStaticText[@name='Slide to Open']");
    private final By slideInstruction = By.xpath("//XCUIElementTypeStaticText[contains(@name, 'Slide right to open')]");

    // Community / unit info
    private final By unitLabel       = By.xpath("(//XCUIElementTypeStaticText[contains(@name, 'Unit')])[1]");

    // Hamburger menu button inside banner (no name — first button in banner)
    private final By menuButton      = By.xpath("//XCUIElementTypeOther[@name='banner']//XCUIElementTypeButton");

    // Bottom nav links have no name/label — navigated by position
    // Confirmed via Appium Inspector: tab 3 (index 2) opens the Account screen
    private final By navTab1         = By.xpath("(//XCUIElementTypeOther[@name='navigation']//XCUIElementTypeLink)[1]");
    private final By navTab2         = By.xpath("(//XCUIElementTypeOther[@name='navigation']//XCUIElementTypeLink)[2]");
    private final By navTab3         = By.xpath("(//XCUIElementTypeOther[@name='navigation']//XCUIElementTypeLink)[3]");
    private final By navTab4         = By.xpath("(//XCUIElementTypeOther[@name='navigation']//XCUIElementTypeLink)[4]");
    private final By navTab5         = By.xpath("(//XCUIElementTypeOther[@name='navigation']//XCUIElementTypeLink)[5]");

    // ── Actions ──────────────────────────────────────────────────────────────

    @Step("Tap hamburger menu button")
    public void tapMenuButton() {
        log.info("Tapping menu button");
        WaitUtil.waitForClickable(menuButton).click();
    }

    @Step("Tap nav tab {index}")
    public void tapNavTab(int index) {
        By[] tabs = {navTab1, navTab2, navTab3, navTab4, navTab5};
        if (index < 1 || index > tabs.length) {
            throw new IllegalArgumentException("Nav tab index must be 1–5, got: " + index);
        }
        log.info("Tapping nav tab {}", index);
        WaitUtil.waitForClickable(tabs[index - 1]).click();
    }

    @Step("Navigate to Account screen via bottom nav")
    public AccountPage navigateToAccountScreen() {
        log.info("Tapping bottom nav tab 3 to reach Account screen");
        tapNavTab(3);
        return new AccountPage();
    }

    // ── Assertions / State ───────────────────────────────────────────────────

    @Step("Check if Home screen is displayed")
    public boolean isDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(logoImage);
        log.info("Home screen displayed: {}", displayed);
        return displayed;
    }

    @Step("Get welcome text")
    public String getWelcomeText() {
        return WaitUtil.waitForVisible(welcomeText).getText();
    }

    @Step("Get unit label text")
    public String getUnitText() {
        return WaitUtil.waitForVisible(unitLabel).getText();
    }

    @Step("Check if Slide to Open panel is visible")
    public boolean isSlideToOpenVisible() {
        return WaitUtil.isElementPresent(slideToOpen);
    }

    @Step("Check if slide instruction is visible")
    public boolean isSlideInstructionVisible() {
        return WaitUtil.isElementPresent(slideInstruction);
    }
}
