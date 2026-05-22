# Vevo Control — Android UI Automation Framework

Built with: Java 11 · Appium 9 · UiAutomator2 · TestNG · Allure Reports

---

## Project Structure

```
vevo-android-automation/
├── src/test/java/com/vevocontrol/
│   ├── base/
│   │   ├── BaseTest.java          # Parent class for all tests — driver lifecycle, screenshots
│   │   └── DriverManager.java     # AndroidDriver init, get, quit (ThreadLocal)
│   ├── config/
│   │   └── ConfigReader.java      # Type-safe config reader from config.properties
│   ├── pages/
│   │   ├── PhoneLoginPage.java    # Page Object — Phone Login screen
│   │   └── OtpVerificationPage.java  # Page Object — OTP screen
│   ├── tests/
│   │   ├── SmokeTest.java         # App launch smoke test
│   │   └── auth/
│   │       ├── PhoneLoginUITests.java   # TS-001-01 to TS-001-08
│   │       └── OtpScreenUITests.java    # TS-002-03, TS-002-07 to TS-002-09
│   └── utils/
│       ├── WaitUtil.java          # Centralised explicit wait helpers
│       └── ScreenshotUtil.java    # Screenshot capture for Allure
├── src/test/resources/
│   ├── config.properties          # All config — device, app, timeouts, test data
│   └── testng.xml                 # TestNG suite — defines run order
└── .github/workflows/
    └── android-ui-tests.yml       # CI/CD — GitHub Actions
```

---

## Setup Before Running

### 1. Prerequisites

- Java 11+ installed
- Maven installed
- Appium 2 installed: `npm install -g appium`
- UiAutomator2 driver: `appium driver install uiautomator2`
- Android device or emulator connected

### 2. Update config.properties

Open `src/test/resources/config.properties` and update:

```properties
# Path to your downloaded staging APK
app.path=/path/to/vevo-control-staging.apk

# Your connected device name (run: adb devices)
device.name=emulator-5554

# Android version on your device
platform.version=13.0
```

### 3. Find real locators with Appium Inspector

The page objects use placeholder locators. Before running:

1. Download [Appium Inspector](https://github.com/appium/appium-inspector/releases)
2. Start the Appium server: `appium`
3. Connect your device and launch the app
4. Inspect each element and update the locators in:
   - `PhoneLoginPage.java`
   - `OtpVerificationPage.java`

### 4. Start Appium server

```bash
appium
```

---

## Running Tests

### Run full suite
```bash
mvn test
```

### Run only smoke test
```bash
mvn test -Dtest=SmokeTest
```

### Run login screen tests only
```bash
mvn test -Dtest=PhoneLoginUITests
```

### Generate Allure report
```bash
mvn allure:serve
```

---

## Test Coverage (Phase 1 — UI only, no API needed)

| Test ID     | Description                                          | Status  |
|-------------|------------------------------------------------------|---------|
| NFT-01      | App launches, login screen shown                     | ✅ Ready |
| TS-001-01   | Valid phone number enables Continue button           | ✅ Ready |
| TS-001-02   | Empty phone number keeps Continue disabled           | ✅ Ready |
| TS-001-03   | Country auto-detected from SIM on launch             | ✅ Ready |
| TS-001-04   | Country change truncates phone number                | ✅ Ready |
| TS-001-05   | Selecting country updates prefix display             | ✅ Ready |
| TS-001-06   | Keyboard shown automatically on screen open          | ✅ Ready |
| TS-001-07   | Keyboard dismissed on outside tap                    | ✅ Ready |
| TS-001-08   | Whitespace-only number rejected                      | ✅ Ready |
| TS-002-03   | Resend button disabled during 60-second cooldown     | ✅ Ready |
| TS-002-07   | OTP field auto-focuses with keyboard on open         | ✅ Ready |
| TS-002-08   | Keyboard dismissed on outside tap (OTP screen)       | TS-002-08 |
| TS-002-09   | Verify not called for OTP shorter than 6 digits      | ✅ Ready |

**Note:** Locators marked with `// TODO` in page objects must be updated with
real resource-ids from Appium Inspector before tests can run against the device.

---

## Next Steps (once Tracy provides credentials)

- Add `test.phone.valid` to `config.properties`
- Write end-to-end login test (TS-001-01 full flow)
- Add token storage verification tests (TS-001-06, TS-001-07)
- Expand to door unlock and call screen tests

---

*Framework built for Vevo Control · QA Automation Engineer: Hardik Goswami*
