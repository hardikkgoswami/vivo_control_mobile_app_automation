package com.vivocontrol.pages.android;

import com.vivocontrol.base.DriverManager;
import io.appium.java_client.android.AndroidDriver;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.PointerInput;
import org.openqa.selenium.interactions.Sequence;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;

/**
 * DoorShortcutPage — Android
 *
 * Page object for the door shortcut section visible on the Home screen.
 * The UI is Hotwire/WebView-rendered but its elements are accessible via
 * UiAutomator2 as native Android views.
 *
 * From Appium Inspector XML (home screen, logged-in state):
 *   - Door name label       : android.widget.TextView[@text='Front Door']
 *   - Slide control outer   : parent of "Slide to Open" text
 *   - Slide to Open text    : android.widget.TextView[@text='Slide to Open']
 *   - Add to Google button  : android.widget.Button[@content-desc='Add to Google Front Door']
 *
 * Success result after slide unlock:
 *   The app shows a native toast (android.view.View[@resource-id='vivo-door-toast'])
 *   containing two TextViews: "Door Opened" and the door name (e.g. "Front Door").
 *   Confirmed via Appium Inspector on a live unlock.
 *
 * Error result locators are placeholder — verify via Appium Inspector on a failed unlock.
 */
public class DoorShortcutPage {

    private static final Logger log = LoggerFactory.getLogger(DoorShortcutPage.class);

    // ── Home screen shortcut locators (confirmed from Appium Inspector XML) ──

    private final By doorNameLabel    = By.xpath("//android.widget.TextView[@text='Front Door']");
    private final By slideToOpenText  = By.xpath("//android.widget.TextView[@text='Slide to Open']");
    private final By addToGoogleBtn   = By.xpath("//android.widget.Button[@content-desc='Add to Google Front Door']");

    // ── Unlock success toast (confirmed via Appium Inspector) ────────────────
    // android.view.View[@resource-id='vivo-door-toast']
    //   ├── android.widget.TextView text="Door Opened"
    //   └── android.widget.TextView text="Front Door"
    private final By doorToast       = By.xpath("//android.view.View[@resource-id='vivo-door-toast']");
    private final By toastOpenedText = By.xpath(
        "//android.view.View[@resource-id='vivo-door-toast']//android.widget.TextView[@text='Door Opened']"
    );
    private final By toastDoorName   = By.xpath(
        "//android.view.View[@resource-id='vivo-door-toast']//android.widget.TextView[not(@text='Door Opened')]"
    );

    // ── Unlock error locators (placeholder — verify via Appium Inspector on a failed unlock) ──
    private final By errorOverlay = By.xpath(
        "//android.view.View[@resource-id='vivo-door-toast-error'] | " +
        "//*[contains(@text,'failed') or contains(@text,'Failed') or " +
        "    contains(@text,'Error') or contains(@text,'Unable to unlock')]"
    );
    private final By errorMessage = By.xpath(
        "//*[contains(@text,'failed') or contains(@text,'Failed') or " +
        "    contains(@text,'Error') or contains(@text,'Unable to unlock')]"
    );

    // ── Home screen shortcut checks ───────────────────────────────────────────

    @Step("Check if door shortcut (Slide to Open) is visible on Home screen")
    public boolean isDoorShortcutVisible() {
        boolean visible = new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(10))
                .until(ExpectedConditions.visibilityOfElementLocated(slideToOpenText))
                .isDisplayed();
        log.info("Door shortcut visible: {}", visible);
        return visible;
    }

    @Step("Get door name text from Home screen shortcut")
    public String getDoorName() {
        try {
            String name = DriverManager.getDriver().findElement(doorNameLabel).getText();
            log.info("Door name on shortcut: '{}'", name);
            return name;
        } catch (Exception e) {
            log.warn("Could not read door name: {}", e.getMessage());
            return "";
        }
    }

    @Step("Check if 'Add to Google' button is visible for door shortcut")
    public boolean isAddToGoogleButtonVisible() {
        boolean visible = new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(5))
                .until(ExpectedConditions.visibilityOfElementLocated(addToGoogleBtn))
                .isDisplayed();
        log.info("'Add to Google' button visible: {}", visible);
        return visible;
    }

    // ── Slide gesture ─────────────────────────────────────────────────────────

    /**
     * Performs the slide-to-open gesture on the home screen door shortcut.
     *
     * Uses the "Slide to Open" text element's parent as the slide container
     * to calculate device-agnostic start and end coordinates.
     *
     * @param percentage fraction of total slide distance to travel (0.0–1.0).
     *                   Use 0.85 to reliably trigger the unlock (threshold is 80%).
     *                   Use 0.50 to test the snap-back behaviour.
     */
    @Step("Perform slide gesture at {percentage}% of total distance on home screen shortcut")
    public boolean performSlideGesture(double percentage) {
        try {
            // Parent of "Slide to Open" text is the slide control container
            WebElement slideContainer = DriverManager.getDriver()
                    .findElement(By.xpath("//android.widget.TextView[@text='Slide to Open']/.."));

            int containerX     = slideContainer.getLocation().getX();
            int containerWidth = slideContainer.getSize().getWidth();
            int centerY        = slideContainer.getLocation().getY()
                                 + slideContainer.getSize().getHeight() / 2;

            // Start at 10% from left (lock icon area), end at percentage of width
            int startX = containerX + (int) (containerWidth * 0.10);
            int endX   = containerX + (int) (containerWidth * percentage);

            PointerInput finger = new PointerInput(PointerInput.Kind.TOUCH, "finger");
            Sequence swipe = new Sequence(finger, 1);
            swipe.addAction(finger.createPointerMove(Duration.ZERO,
                    PointerInput.Origin.viewport(), startX, centerY));
            swipe.addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()));
            swipe.addAction(finger.createPointerMove(Duration.ofMillis(800),
                    PointerInput.Origin.viewport(), endX, centerY));
            swipe.addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()));
            ((AndroidDriver) DriverManager.getDriver()).perform(List.of(swipe));

            log.info("Slide gesture performed at {}% — startX={} endX={} y={}",
                    (int) (percentage * 100), startX, endX, centerY);
            return true;
        } catch (Exception e) {
            log.warn("Slide gesture failed: {}", e.getMessage());
            return false;
        }
    }

    // ── Overlay assertions ────────────────────────────────────────────────────

    @Step("Wait up to 5 s for 'Door Opened' toast to appear")
    public boolean isSuccessOverlayDisplayed() {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(5))
                    .until(ExpectedConditions.visibilityOfElementLocated(toastOpenedText));
            log.info("'Door Opened' toast visible");
            return true;
        } catch (Exception e) {
            log.warn("'Door Opened' toast not visible within 5 s");
            return false;
        }
    }

    @Step("Get door name text from 'Door Opened' toast")
    public String getSuccessOverlayDoorName() {
        try {
            String name = DriverManager.getDriver().findElement(toastDoorName).getText();
            log.info("Toast door name: '{}'", name);
            return name;
        } catch (Exception e) {
            log.warn("Could not read toast door name: {}", e.getMessage());
            return "";
        }
    }

    @Step("Wait up to 5 s for error toast/message to appear")
    public boolean isErrorOverlayDisplayed() {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(5))
                    .until(ExpectedConditions.visibilityOfElementLocated(errorOverlay));
            log.info("Error toast/message visible");
            return true;
        } catch (Exception e) {
            log.warn("Error toast not visible within 5 s — verify locator via Appium Inspector on a failed unlock");
            return false;
        }
    }

    @Step("Get error message text from error toast")
    public String getErrorMessage() {
        try {
            String msg = DriverManager.getDriver().findElement(errorMessage).getText();
            log.info("Error message: '{}'", msg);
            return msg;
        } catch (Exception e) {
            log.warn("Could not read error message: {}", e.getMessage());
            return "";
        }
    }

    /**
     * Waits up to 5 s for the 'Door Opened' toast to appear, then waits for it to disappear.
     * Returns elapsed milliseconds from toast appearance to disappearance,
     * or -1 if the toast never appeared or did not auto-dismiss within maxWaitSec.
     */
    @Step("Wait for 'Door Opened' toast to appear then auto-dismiss — returns elapsed ms")
    public long waitForOverlayToAutoDismiss(int maxWaitSec) {
        // Step A: wait for toast to appear
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(5))
                    .until(ExpectedConditions.visibilityOfElementLocated(doorToast));
        } catch (Exception e) {
            log.warn("'Door Opened' toast did not appear within 5 s — cannot measure auto-dismiss");
            return -1;
        }

        // Step B: measure time from appearance to disappearance
        long start = System.currentTimeMillis();
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(maxWaitSec))
                    .until(ExpectedConditions.invisibilityOfElementLocated(doorToast));
            long elapsed = System.currentTimeMillis() - start;
            log.info("Toast auto-dismissed after {} ms from appearance", elapsed);
            return elapsed;
        } catch (Exception e) {
            log.warn("Toast did not auto-dismiss within {} s", maxWaitSec);
            return -1;
        }
    }

    @Step("Check if toast is dismissed and Home screen shortcut is restored")
    public boolean isHomeShortcutRestoredAfterDismiss() {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(6))
                    .until(ExpectedConditions.visibilityOfElementLocated(slideToOpenText));
            log.info("Home screen shortcut visible — toast dismissed, home screen restored");
            return true;
        } catch (Exception e) {
            log.warn("Home screen shortcut not visible after expected toast dismissal");
            return false;
        }
    }

    // ── Lock screen toast check ───────────────────────────────────────────────

    /**
     * Verifies the 'Door Opened' toast is visible over the lock screen.
     * Call this after locking the device and launching MainActivity via ADB.
     * UiAutomator2 can read elements displayed over the keyguard without unlocking.
     */
    @Step("Wait up to 5 s for 'Door Opened' toast over lock screen (no keyguard dismiss)")
    public boolean isOverlayVisibleOverLockScreen() {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(5))
                    .until(ExpectedConditions.visibilityOfElementLocated(doorToast));
            log.info("'Door Opened' toast visible over lock screen");
            return true;
        } catch (Exception e) {
            log.warn("'Door Opened' toast not visible over lock screen within 5 s");
            return false;
        }
    }
}
