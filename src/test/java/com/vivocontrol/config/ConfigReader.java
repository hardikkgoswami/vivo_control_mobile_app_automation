package com.vivocontrol.config;

import org.aeonbits.owner.Config;

// system:properties allows -Dplatform=ios at the Maven/JVM level to override the file value.
// MERGE policy: all sources are combined; earlier sources win, so -D flags override config.properties.
// (Default FIRST policy uses only the first *loadable* source — always system:properties — so config.properties would never be read.)
@Config.Sources({"system:properties", "classpath:config.properties"})
@Config.LoadPolicy(Config.LoadType.MERGE)
public interface ConfigReader extends Config {

    @Key("platform")
    @DefaultValue("android")
    String platform();

    @Key("appium.server.url")
    String appiumServerUrl();

    // ── Android ──────────────────────────────────────────────────────────────

    @Key("platform.name")
    String platformName();

    @Key("automation.name")
    String automationName();

    @Key("device.name")
    String deviceName();

    @Key("platform.version")
    String platformVersion();

    @Key("app.path")
    String appPath();

    @Key("app.package")
    String appPackage();

    @Key("app.activity")
    String appActivity();

    // ── iOS ──────────────────────────────────────────────────────────────────

    @Key("ios.device.name")
    @DefaultValue("iPhone 15")
    String iosDeviceName();

    @Key("ios.platform.version")
    @DefaultValue("17.0")
    String iosPlatformVersion();

    @Key("ios.bundle.id")
    @DefaultValue("")
    String iosBundleId();

    @Key("ios.udid")
    @DefaultValue("")
    String iosUdid();

    @Key("ios.xcode.org.id")
    @DefaultValue("")
    String iosXcodeOrgId();

    @Key("ios.xcode.signing.id")
    @DefaultValue("Apple Development")
    String iosXcodeSigningId();

    @Key("ios.wda.bundle.id")
    @DefaultValue("")
    String iosWdaBundleId();

    @Key("ios.wda.url")
    @DefaultValue("")
    String iosWdaUrl();

    // ── Timeouts ─────────────────────────────────────────────────────────────

    @Key("implicit.wait")
    int implicitWait();

    @Key("explicit.wait")
    int explicitWait();

    @Key("page.load.timeout")
    int pageLoadTimeout();

    // ── Test data ────────────────────────────────────────────────────────────

    @Key("test.phone.valid")
    String testPhoneValid();

    @Key("test.phone.unregistered")
    String testPhoneUnregistered();

    @Key("test.country.code.default")
    String testCountryCodeDefault();

    @Key("screenshot.on.failure")
    boolean screenshotOnFailure();

    // ── Web / Door Panel ─────────────────────────────────────────────────────

    @Key("panel.url")
    String panelUrl();
}
