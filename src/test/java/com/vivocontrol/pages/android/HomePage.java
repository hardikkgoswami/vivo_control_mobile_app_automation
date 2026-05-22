package com.vivocontrol.pages.android;

import com.vivocontrol.utils.WaitUtil;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * HomePage — Android
 */
public class HomePage {

    private static final Logger log = LoggerFactory.getLogger(HomePage.class);

    private final By homeNavigatorHost = By.id("com.vivotenant:id/home_navigator_host");

    @Step("Check if Home screen is displayed")
    public boolean isDisplayed() {
        boolean displayed = WaitUtil.isElementPresent(homeNavigatorHost);
        log.info("Home screen displayed: {}", displayed);
        return displayed;
    }
}
