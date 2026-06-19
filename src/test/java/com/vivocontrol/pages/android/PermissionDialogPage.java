package com.vivocontrol.pages.android;

import com.vivocontrol.base.DriverManager;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;

/**
 * PermissionDialogPage — Android
 *
 * Handles the OS-level runtime permission dialog shown when the app requests
 * camera or microphone access and the permission has not been granted.
 *
 * Samsung (One UI) renders this as a bottom-sheet with text-only buttons —
 * NOT the AOSP permissioncontroller resource IDs. Locators use @text matching
 * so they work regardless of Samsung's resource-id changes across OS updates.
 *
 * Observed dialog (Samsung SM-N975F, Android 12):
 *   "Allow Vivo Tenant to take pictures and record video?"
 *   Buttons: "While using the app" | "Only this time" | "Don't allow"
 */
public class PermissionDialogPage {

    private static final Logger log = LoggerFactory.getLogger(PermissionDialogPage.class);

    // Dialog presence — detect by the "Don't allow" button which is always present
    private final By dialogDetector = By.xpath(
            "//android.widget.Button[@text=\"Don't allow\"]"
    );

    // Permission message text (e.g. "Allow Vivo Tenant to take pictures and record video?")
    private final By permissionMessage = By.xpath(
            "//android.widget.TextView[contains(@text,'Allow') and contains(@text,'Vivo Tenant')]"
    );

    private final By allowWhileUsingAppButton = By.xpath(
            "//android.widget.Button[@text='While using the app']"
    );

    private final By allowOnlyThisTimeButton = By.xpath(
            "//android.widget.Button[@text='Only this time']"
    );

    private final By dontAllowButton = By.xpath(
            "//android.widget.Button[@text=\"Don't allow\"]"
    );

    // App-owned "permissions rejected" dialog (com.vivotenant package)
    // Shown after user denies the OS permission prompt.
    // Message: "If you reject permission, you can not use this service"
    // Buttons: CANCEL (android:id/button2) | SETTINGS (android:id/button1)
    private final By appPermissionWarning = By.id("android:id/message");
    private final By appPermissionWarningCancelButton = By.id("android:id/button2");

    // ── Assertions ────────────────────────────────────────────────────────────

    @Step("Wait up to {timeoutSec} s for runtime permission dialog to appear")
    public boolean isPermissionDialogDisplayed(int timeoutSec) {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(timeoutSec))
                    .until(ExpectedConditions.visibilityOfElementLocated(dialogDetector));
            log.info("Permission dialog visible — '{}'", getPermissionMessageText());
            return true;
        } catch (Exception e) {
            log.warn("Permission dialog not visible within {} s", timeoutSec);
            return false;
        }
    }

    @Step("Get permission dialog message text")
    public String getPermissionMessageText() {
        try {
            return DriverManager.getDriver().findElement(permissionMessage).getText();
        } catch (Exception e) {
            return "(message not found)";
        }
    }

    @Step("Check if another permission dialog is still present (sequential camera → mic requests)")
    public boolean isAnotherDialogPresent() {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(3))
                    .until(ExpectedConditions.visibilityOfElementLocated(dialogDetector));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Step("Wait up to {timeoutSec} s for app's 'permissions rejected' warning dialog to appear")
    public boolean isAppPermissionWarningDisplayed(int timeoutSec) {
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(timeoutSec))
                    .until(ExpectedConditions.visibilityOfElementLocated(appPermissionWarning));
            log.info("App permission warning dialog visible — 'If you reject permission...'");
            return true;
        } catch (Exception e) {
            log.warn("App permission warning dialog not visible within {} s", timeoutSec);
            return false;
        }
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    @Step("Tap 'While using the app' on permission dialog")
    public void tapAllowWhileUsingApp() {
        new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(10))
                .until(ExpectedConditions.elementToBeClickable(allowWhileUsingAppButton))
                .click();
        log.info("Tapped 'While using the app' on permission dialog");
    }

    @Step("Tap 'Only this time' on permission dialog")
    public void tapAllowOnce() {
        new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(10))
                .until(ExpectedConditions.elementToBeClickable(allowOnlyThisTimeButton))
                .click();
        log.info("Tapped 'Only this time' on permission dialog");
    }

    @Step("Tap 'Don't allow' on permission dialog")
    public void tapDontAllow() {
        new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(10))
                .until(ExpectedConditions.elementToBeClickable(dontAllowButton))
                .click();
        log.info("Tapped 'Don't allow' on permission dialog");
    }

    @Step("Tap CANCEL on app's 'permissions rejected' warning dialog to return to Home screen")
    public void tapCancelOnPermissionWarning() {
        new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(10))
                .until(ExpectedConditions.elementToBeClickable(appPermissionWarningCancelButton))
                .click();
        log.info("Tapped CANCEL on app permission warning dialog");
    }
}
