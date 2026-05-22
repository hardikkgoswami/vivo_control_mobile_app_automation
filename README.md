# Vivo Control — Mobile UI Automation Framework

Built with: Java 11 · Appium 9 · UiAutomator2 / XCUITest · TestNG · Allure Reports

---

## Project Structure

```
vivocontrol-mobile-automation/
├── src/test/java/com/vivocontrol/
│   ├── base/
│   │   ├── BaseTest.java              # Parent for all tests — driver lifecycle, screenshots
│   │   └── DriverManager.java         # Platform-agnostic driver init (Android + iOS)
│   ├── config/
│   │   └── ConfigReader.java          # Type-safe config reader from config.properties
│   ├── pages/
│   │   ├── android/                   # Android page objects (AndroidDriver)
│   │   │   ├── PhoneLoginPage.java
│   │   │   ├── OtpVerificationPage.java
│   │   │   └── HomePage.java
│   │   └── ios/                       # iOS page objects (IOSDriver) — added as needed
│   ├── tests/
│   │   ├── android/                   # Android test classes
│   │   │   ├── SmokeTest.java
│   │   │   └── auth/
│   │   │       ├── PhoneLoginUITests.java
│   │   │       └── OtpScreenUITests.java
│   │   └── ios/                       # iOS test classes — added as needed
│   └── utils/
│       ├── WaitUtil.java              # Centralised explicit wait helpers
│       └── ScreenshotUtil.java        # Screenshot capture for Allure
├── src/test/resources/
│   ├── config.properties              # All config — platform, device, app, timeouts
│   ├── testng-android.xml             # Android TestNG suite
│   └── testng-ios.xml                 # iOS TestNG suite
└── pom.xml
```

---

## Setup Before Running

### 1. Prerequisites — Android

- Java 11+
- Maven
- Appium 2: `npm install -g appium`
- UiAutomator2 driver: `appium driver install uiautomator2`
- Android device or emulator connected (`adb devices` to verify)

### 2. Prerequisites — iOS

- Xcode installed
- XCUITest driver: `appium driver install xcuitest`
- iOS simulator or physical device connected

### 3. Update config.properties

Open `src/test/resources/config.properties` and update for your environment:

```properties
# Active platform: android | ios
platform=android

# Android
device.name=<your-device-serial>       # from: adb devices
platform.version=13
app.path=/path/to/vivocontrol-staging.apk
app.package=com.vivotenant
app.activity=.ui.splash.ActivitySplash

# iOS (when adding iOS tests)
ios.device.name=iPhone 15
ios.platform.version=17.0
ios.bundle.id=com.vivotenant
# ios.udid=<udid>                       # physical device only
```

---

## Running Tests

### Android (default)
```bash
mvn test
# or explicitly:
mvn test -Dplatform=android
```

### iOS
```bash
mvn test -Dplatform=ios
```

### Run a specific test class
```bash
mvn test -Dplatform=android -Dtest=SmokeTest
mvn test -Dplatform=android -Dtest=PhoneLoginUITests
```

### Generate Allure report
```bash
mvn allure:serve
```

---

## Test Coverage — Vivo Control Android (Phase 1)

| Test ID     | Description                                          | Status   |
|-------------|------------------------------------------------------|----------|
| NFT-01      | App launches, login screen shown                     | ✅ Ready |
| TS-001-01   | Valid phone number enables Continue button           | ✅ Ready |
| TS-001-02   | Empty phone number keeps Continue disabled           | ✅ Ready |
| TS-001-03   | Country auto-detected from SIM on launch             | ✅ Ready |
| TS-001-04   | Country change truncates phone number                | ✅ Ready |
| TS-001-05   | Selecting country updates prefix display             | ✅ Ready |
| TS-001-06   | Keyboard shown automatically on screen open          | ✅ Ready |
| TS-001-07   | Keyboard dismissed on outside tap                    | ✅ Ready |
| TS-001-08   | Whitespace-only number rejected                      | ✅ Ready |
| TS-002-01   | Correct OTP navigates to home screen                 | ✅ Ready |
| TS-002-02   | Incorrect OTP shows error label                      | ✅ Ready |
| TS-002-03   | Resend button disabled during 60-second cooldown     | ✅ Ready |
| TS-002-04   | Resend button enabled after cooldown, new OTP sent   | ✅ Ready |
| TS-002-06   | Network error shown when offline during verification | ✅ Ready |
| TS-002-07   | OTP field auto-focuses on screen open                | ✅ Ready |
| TS-002-08   | Keyboard dismissed on outside tap (OTP screen)       | ✅ Ready |
| TS-002-09   | Verify disabled for OTP shorter than 6 digits        | ✅ Ready |

---

*Framework built for Vivo Control · QA Automation Engineer: Hardik Goswami*
