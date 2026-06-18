# Vivo Control — Mobile UI Automation Framework

Built with: Java 11 · Appium 9 · UiAutomator2 / XCUITest · TestNG · Allure Reports

---

## Project Structure

```
vivocontrol-mobile-automation/
├── src/test/java/com/vivocontrol/
│   ├── base/
│   │   ├── BaseTest.java                        # Parent for all tests — driver lifecycle, screenshots
│   │   ├── IOSBaseTest.java                     # iOS-specific base — iosDriver() helper, WDA setup
│   │   ├── DriverManager.java                   # Platform-agnostic driver init (Android + iOS)
│   │   └── ChromeDriverManager.java             # Chrome WebDriver for door panel web tests
│   ├── config/
│   │   └── ConfigReader.java                    # Type-safe config reader from config.properties
│   ├── pages/
│   │   ├── android/                             # Android page objects (AndroidDriver)
│   │   │   ├── PhoneLoginPage.java
│   │   │   ├── OtpVerificationPage.java
│   │   │   ├── HomePage.java
│   │   │   ├── AccountPage.java
│   │   │   ├── ActivityCallRequestPage.java
│   │   │   ├── IncomingCallNotificationPage.java
│   │   │   └── IncomingVideoCallPage.java
│   │   ├── ios/                                 # iOS page objects (IOSDriver)
│   │   │   ├── PhoneLoginPage.java
│   │   │   ├── PhoneLoginOtpPage.java
│   │   │   └── HomePage.java
│   │   └── web/
│   │       └── DoorPanelPage.java               # Web-based door panel (ChromeDriver)
│   ├── tests/
│   │   ├── android/                             # Android test classes
│   │   │   ├── SmokeTest.java
│   │   │   ├── auth/
│   │   │   │   ├── PhoneLoginUITests.java
│   │   │   │   └── OtpScreenUITests.java
│   │   │   ├── incomingcall/
│   │   │   │   └── IncomingCallTests.java
│   │   │   ├── answervideocall/
│   │   │   │   └── IncomingVideoCallTests.java
│   │   │   ├── declinemissedcall/
│   │   │   │   └── DeclineMissedCallTests.java
│   │   │   └── signout/
│   │   │       └── SignOutTests.java
│   │   └── ios/                                 # iOS test classes
│   │       └── auth/
│   │           └── PhoneNumberLoginWithOtpTests.java
│   └── utils/
│       ├── WaitUtil.java                        # Centralised explicit wait helpers
│       └── ScreenshotUtil.java                  # Screenshot capture for Allure
├── src/test/resources/
│   ├── config.properties                        # All config — platform, device, app, timeouts
│   ├── testng-android.xml                       # Android TestNG suite
│   └── testng-ios.xml                           # iOS TestNG suite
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

### 2. Prerequisites — iOS (Physical Device)

- Xcode installed with a valid Apple Developer account
- XCUITest driver: `appium driver install xcuitest`
- WebDriverAgent (WDA) built and installed on the device via Xcode
- Device connected over USB and trusted on the Mac
- WDA running and accessible at the configured `ios.wda.url`

### 3. Update config.properties

Open `src/test/resources/config.properties` and update for your environment:

```properties
# Active platform: android | ios
platform=android

# Android
device.name=<your-device-serial>          # from: adb devices
platform.version=12
app.path=apps/app-staging-debug.apk
app.package=com.vivotenant
app.activity=.ui.splash.ActivitySplash

# iOS (physical device)
ios.device.name=iPhone XR
ios.platform.version=18.6
ios.bundle.id=com.vivo.tenant.VivoTenant
ios.udid=<your-device-udid>               # from: instruments -s devices
ios.xcode.org.id=<your-team-id>           # Apple Developer Team ID
ios.xcode.signing.id=Apple Development
ios.wda.bundle.id=<your-wda-bundle-id>    # e.g. com.yourname.WebDriverAgentLib
ios.wda.url=http://<device-ip>:8100       # WDA must be running on the device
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
mvn test -Dplatform=ios -Dtest=PhoneNumberLoginWithOtpTests
```

### Run a single test method
```bash
mvn test -Dplatform=ios -Dtest=PhoneNumberLoginWithOtpTests#validPhoneReceivesOtpAndNavigatesToHome
```

### Generate Allure report
```bash
mvn allure:serve
```

---

## Test Coverage — Vivo Control Android (Phase 1)

### Smoke

| Test ID   | Description                                        | Class          |
|-----------|----------------------------------------------------|----------------|
| NFT-01    | App launches successfully, Phone Login screen shown | SmokeTest      |

### US-001 — Phone Number Login

| Test ID     | Description                                                   | Class                |
|-------------|---------------------------------------------------------------|----------------------|
| AC-001-A    | Valid phone number entry navigates to OTP screen, OTP sent    | PhoneLoginUITests    |
| TS-001-01   | Valid 10-digit phone number enables the Continue button        | PhoneLoginUITests    |
| TS-001-02   | Empty phone number keeps Continue disabled                     | PhoneLoginUITests    |
| TS-001-03   | Country auto-detected from SIM on launch                       | PhoneLoginUITests    |
| TS-001-04   | Switching country truncates phone number to new max length     | PhoneLoginUITests    |
| TS-001-05   | Selecting country updates prefix display                       | PhoneLoginUITests    |
| TS-001-06   | Keyboard shown automatically on screen open                    | PhoneLoginUITests    |
| TS-001-07   | Keyboard dismissed on outside tap                              | PhoneLoginUITests    |
| TS-001-08   | Whitespace-only number rejected, Continue stays disabled       | PhoneLoginUITests    |

### US-002 — OTP Verification

| Test ID     | Description                                                   | Class              |
|-------------|---------------------------------------------------------------|--------------------|
| TS-002-01   | Correct OTP authenticates user and navigates to home          | OtpScreenUITests   |
| TS-002-02   | Incorrect OTP shows error label, screen stays visible         | OtpScreenUITests   |
| TS-002-03   | Resend button disabled during 60-second cooldown              | OtpScreenUITests   |
| TS-002-04   | Resend button enabled after cooldown, new OTP sent            | OtpScreenUITests   |
| TS-002-06   | Network error shown when offline during verification          | OtpScreenUITests   |
| TS-002-07   | OTP field auto-focuses on screen open                         | OtpScreenUITests   |
| TS-002-08   | Keyboard dismissed on outside tap (OTP screen)                | OtpScreenUITests   |
| TS-002-09   | Verify disabled for OTP shorter than 6 digits                 | OtpScreenUITests   |

### US-003 — Incoming Call

| Test ID     | Description                                                         | Class                |
|-------------|---------------------------------------------------------------------|----------------------|
| TC-003-01   | Incoming call notification received when visitor triggers door panel | IncomingCallTests    |
| TC-003-02   | cancel_call / hangup notification dismisses incoming call UI         | IncomingCallTests    |
| TC-003-03   | Missed call notification appears in status bar when not answered     | IncomingCallTests    |
| TC-003-08   | VOIP notification wakes screen when device is locked                 | IncomingCallTests    |

### US-004 — Answer Video Call

| Test ID                         | Description                              | Class                    |
|---------------------------------|------------------------------------------|--------------------------|
| TS-004-01 through TS-004-08     | Full incoming video call E2E flow        | IncomingVideoCallTests   |

### US-005 — Decline / Missed Call

| Test ID     | Description                                                            | Class                    |
|-------------|------------------------------------------------------------------------|--------------------------|
| TS-005-01   | Decline incoming call — notification dismissed, ActivityCallRequest removed | DeclineMissedCallTests |

### US-009 — Sign Out

| Test ID     | Description                                                        | Class          |
|-------------|--------------------------------------------------------------------|----------------|
| TS-009-01   | Sign out dialog verified, login screen appears after confirming    | SignOutTests   |
| TS-009-02   | App relaunched after sign out lands on login screen, not home      | SignOutTests   |
| TS-009-03   | Back navigation after sign out stays on login screen               | SignOutTests   |
| TS-009-05   | Sign out while offline still clears session and navigates to login | SignOutTests   |

---

## Test Coverage — Vivo Control iOS (Phase 1)

Locators verified from live device XML (Appium Inspector on iPhone XR, iOS 18.6).

| Test ID       | Description                                                        | Status   |
|---------------|--------------------------------------------------------------------|----------|
| TS-001-01     | Valid phone + staging OTP -> home screen (E2E)                     | Ready    |
| TS-001-02     | Wrong OTP -> inline error message, OTP screen stays visible        | Ready    |
| TS-001-03     | Empty OTP -> Verify button disabled, no API call possible          | Ready    |
| TS-001-04     | Unregistered phone -> OTP entered -> "Invalid phone number or code"| Ready    |
| TS-001-05     | Country code picker -> selecting country updates dial prefix       | Ready    |
| TS-001-06     | Tokens stored in iOS Keychain after login (persist across terminate)| Ready   |
| TS-001-07     | Kill app after login, relaunch -> lands on home (token survives)   | Ready    |
| TS-001-08     | OTP input accepts only digits (non-digits filtered by model layer) | Ready    |
| TS-001-09     | OTP auto-advance: each digit moves focus to next field             | Ready    |

---

*Framework built for Vivo Control · QA Automation Engineer: Hardik Goswami*
