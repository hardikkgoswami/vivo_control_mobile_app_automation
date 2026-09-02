# Vivo Control — Mobile UI Automation Framework

Built with: Java 11 · Appium 9 · UiAutomator2 / XCUITest · TestNG · REST Assured · Allure Reports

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
│   │   │   ├── IncomingVideoCallPage.java
│   │   │   ├── DoorShortcutPage.java            # Home screen "Slide to Open" shortcut (US-007)
│   │   │   ├── DoorUnlockInCallPage.java        # In-call Unlock Door control (US-006)
│   │   │   ├── PermissionDialogPage.java        # OS runtime permission dialogs
│   │   │   └── WebContentPage.java              # VivoWebFragment / Hotwire web screens (US-012)
│   │   ├── ios/                                 # iOS page objects (IOSDriver)
│   │   │   ├── PhoneLoginPage.java
│   │   │   ├── PhoneLoginOtpPage.java
│   │   │   ├── HomePage.java
│   │   │   ├── AccountPage.java
│   │   │   ├── SettingsPage.java                # iOS Settings app — Airplane Mode / Wi-Fi toggles
│   │   │   ├── PermissionDialogPage.java        # OS runtime permission dialogs
│   │   │   ├── IncomingCallPage.java             # CallKit incoming call UI
│   │   │   ├── ActiveVideoCallPage.java          # In-call controls (mute/camera/speaker/end call)
│   │   │   ├── NotificationCenterPage.java
│   │   │   ├── WebContentPage.java               # Hotwire WKWebView content (US-012)
│   │   │   ├── DigitalPassPage.java              # Digital Passes tab
│   │   │   ├── CreatePassPage.java
│   │   │   ├── GoogleAccountChooserPage.java     # WorkOS OAuth — Google account chooser
│   │   │   ├── WorkOSSafariPage.java             # WorkOS OAuth — Safari hand-off
│   │   │   └── WorkOSSignInPage.java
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
│   │   │   ├── doorzoneunlock/
│   │   │   │   └── DoorZoneUnlockTests.java     # US-006 — in-call door unlock
│   │   │   ├── doorunlockshortcut/
│   │   │   │   └── DoorUnlockShortcutTests.java # US-007 — home screen slide-to-open shortcut
│   │   │   ├── tokenrefresh/
│   │   │   │   └── TokenRefreshTests.java       # US-008 — UI-observable token refresh outcomes
│   │   │   ├── signout/
│   │   │   │   └── SignOutTests.java
│   │   │   ├── webcontent/
│   │   │   │   └── WebContentNavigationTests.java # US-012 — Hotwire/Turbo web content navigation
│   │   │   └── nft/
│   │   │       └── NonFunctionalTests.java      # NFT-02/04/08 — global regression scenarios
│   │   ├── api/                                 # Pure REST API tests — no device/Appium needed
│   │   │   ├── TokenRefreshApiTests.java        # US-008 — REST Assured against staging auth endpoints
│   │   │   └── SignOutApiTests.java             # US-004 — old token rejected (401) after sign-out
│   │   └── ios/                                 # iOS test classes
│   │       ├── auth/
│   │       │   ├── PhoneNumberLoginWithOtpTests.java  # US-001 — phone + OTP login
│   │       │   └── EmailSignInWorkOSTests.java  # US-002 — email sign-in via WorkOS (OAuth)
│   │       ├── signout/
│   │       │   └── SignOutTests.java            # US-004 — logout
│   │       ├── doorzoneunlock/
│   │       │   └── DoorZoneUnlockTests.java     # US-005 — in-call door unlock
│   │       ├── incomingcall/
│   │       │   └── IncomingVoipCallTests.java   # US-009 — incoming VoIP call (CallKit)
│   │       ├── videocallcontrols/
│   │       │   └── VideoCallControlsTests.java  # US-010 — active call controls
│   │       ├── pushnotification/
│   │       │   └── PushNotificationAndDeviceRegistrationTests.java # US-011
│   │       ├── webcontent/
│   │       │   └── AuthenticatedWebViewLoadingTests.java # US-012 — authenticated WebView loading
│   │       ├── nativebridge/
│   │       │   └── NativeBridgeComponentsTests.java # US-013 — native bridge components
│   │       └── networkerror/
│   │           └── NetworkErrorHandlingTests.java # US-015 — network error handling
│   └── utils/
│       ├── WaitUtil.java                        # Centralised explicit wait helpers
│       ├── ScreenshotUtil.java                  # Screenshot capture for Allure
│       └── AdbUtil.java                         # Device-level operations via Appium mobile: commands
│                                                 # (permissions, airplane mode, activity launch, app data
│                                                 #  clear) — no raw `adb shell` calls, so tests run
│                                                 #  unmodified on cloud device farms (BrowserStack/LambdaTest)
├── src/test/resources/
│   ├── config.properties                        # All config — platform, device, app, timeouts
│   ├── testng-android.xml                       # Main Android TestNG suite
│   ├── testng-ios.xml                           # iOS TestNG suite
│   ├── testng-refreshtoken.xml                  # US-008 Token Refresh — API + Android UI suite
│   ├── testng-signout.xml                       # US-004 Logout — API + iOS UI suite
│   └── testng-webcontent.xml                    # US-012 Web Content Navigation — gated Android suite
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

### 3. Prerequisites — API tests (US-008 Token Refresh)

- No device or Appium server needed — `TokenRefreshApiTests` hits the staging REST API directly
  via REST Assured
- Update the `PHONE_NUMBER` constant in `TokenRefreshApiTests.java` to a valid staging test number
  before running

### 4. Update config.properties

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

### US-008 Token Refresh (API + Android UI suite)
```bash
mvn test -Dplatform=refreshtoken
```

### US-004 Logout (API + iOS UI suite)
```bash
mvn test -Dplatform=signout
```

### US-012 Web Content Navigation (gated Android suite)
```bash
mvn test -Dplatform=webcontent
```

### Run a specific test class
```bash
mvn test -Dplatform=android -Dtest=SmokeTest
mvn test -Dplatform=android -Dtest=PhoneLoginUITests
mvn test -Dplatform=ios -Dtest=PhoneNumberLoginWithOtpTests
mvn test -Dtest=TokenRefreshApiTests   # API-only, no -Dplatform / device needed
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
|-------------|-----------------------------------------------------------------|----------------------|
| AC-001-A    | Valid phone number entry navigates to OTP screen, OTP sent    | PhoneLoginUITests    |
| TS-001-01   | Valid 10-digit phone number enables the Continue button        | PhoneLoginUITests    |
| TS-001-02   | Empty phone number keeps Continue disabled                     | PhoneLoginUITests    |
| TS-001-03   | Country auto-detected from SIM on launch                       | PhoneLoginUITests    |
| TS-001-04   | Switching country truncates phone number to new max length     | PhoneLoginUITests    |
| TS-001-05   | Selecting country updates prefix display                       | PhoneLoginUITests    |
| TS-001-06   | Keyboard shown automatically on screen open                    | PhoneLoginUITests    |
| TS-001-07   | Keyboard dismissed on outside tap                               | PhoneLoginUITests    |
| TS-001-08   | Whitespace-only number rejected, Continue stays disabled        | PhoneLoginUITests    |

### US-002 — OTP Verification

| Test ID     | Description                                                   | Class              |
|-------------|-----------------------------------------------------------------|--------------------|
| TS-002-01   | Correct OTP authenticates user and navigates to home           | OtpScreenUITests   |
| TS-002-02   | Incorrect OTP shows error label, screen stays visible          | OtpScreenUITests   |
| TS-002-03   | Resend button disabled during 60-second cooldown                | OtpScreenUITests   |
| TS-002-04   | Resend button enabled after cooldown, new OTP sent               | OtpScreenUITests   |
| TS-002-06   | Network error shown when offline during verification            | OtpScreenUITests   |
| TS-002-07   | OTP field auto-focuses on screen open                            | OtpScreenUITests   |
| TS-002-08   | Keyboard dismissed on outside tap (OTP screen)                  | OtpScreenUITests   |
| TS-002-09   | Verify disabled for OTP shorter than 6 digits                    | OtpScreenUITests   |

### US-003 — Incoming Call

| Test ID     | Description                                                         | Class                |
|-------------|-----------------------------------------------------------------------|----------------------|
| TC-003-01   | Incoming call notification received when visitor triggers door panel | IncomingCallTests    |
| TC-003-02   | cancel_call / hangup notification dismisses incoming call UI         | IncomingCallTests    |
| TC-003-03   | Missed call notification appears in status bar when not answered     | IncomingCallTests    |
| TC-003-08   | VOIP notification wakes screen when device is locked                 | IncomingCallTests    |

### US-004 — Answer Video Call

| Test ID     | Description                                                                  | Class                  |
|-------------|---------------------------------------------------------------------------------|------------------------|
| TS-004-01→08 | Full incoming video call flow (ring → answer → in-call UI → hang up)         | IncomingVideoCallTests |
| TS-004-11   | Slide-to-open gesture at ≥80% triggers door unlock action                    | IncomingVideoCallTests |
| TS-004-12   | Slide-to-open gesture below 80% snaps back without triggering action         | IncomingVideoCallTests |
| TS-004-13   | Permission denied — camera/mic dialog appears when answering a video call    | IncomingVideoCallTests |
| TS-004-14   | Video call screen visible above lock screen after answering from lock screen | IncomingVideoCallTests |

### US-005 — Decline / Missed Call

| Test ID     | Description                                                            | Class                    |
|-------------|---------------------------------------------------------------------------|--------------------------|
| TS-005-01   | Decline incoming call — notification dismissed, ActivityCallRequest removed | DeclineMissedCallTests |
| TS-005-02   | Missed call notification shown with caller name                        | DeclineMissedCallTests   |
| TS-005-04   | Ringtone stops on decline                                                | DeclineMissedCallTests   |
| TS-005-06   | Tapping missed call notification opens the app                          | DeclineMissedCallTests   |

### US-006 — Door Zone Unlock (In-Call)

| Test ID           | Description                                                                        | Class                |
|--------------------|---------------------------------------------------------------------------------------|-----------------------|
| TS-006-01 → 02     | Full slide unlocks door, calls triggerZone API, shows Access Granted on door panel   | DoorZoneUnlockTests   |
| TS-006-05          | Unlock does not end or interrupt the active video call                              | DoorZoneUnlockTests   |

### US-007 — Door Unlock Shortcut (Home Screen)

| Test ID     | Description                                                                | Class                    |
|-------------|--------------------------------------------------------------------------------|--------------------------|
| TS-007-01   | Slide shortcut dispatches door unlock API call                                | DoorUnlockShortcutTests |
| TS-007-02   | Success overlay shows correct door name after slide unlock                    | DoorUnlockShortcutTests |
| TS-007-03   | Success overlay auto-dismisses within ~3 seconds                              | DoorUnlockShortcutTests |
| TS-007-05   | Lock screen shows unlock overlay without requiring keyguard dismiss           | DoorUnlockShortcutTests |
| TS-007-08   | API failure (airplane mode) shows error overlay on the shortcut screen        | DoorUnlockShortcutTests |
| TS-007-09   | Unauthenticated user is redirected to login screen when shortcut is tapped    | DoorUnlockShortcutTests |

### US-008 — Token Refresh

Run standalone via `mvn test -Dplatform=refreshtoken` — see `testng-refreshtoken.xml`.

| Test ID       | Description                                                     | Layer / Class            |
|---------------|---------------------------------------------------------------------|---------------------------|
| TS-008-01     | 401 response triggers token refresh and retries original request | API — TokenRefreshApiTests |
| TS-008-02     | Expired refresh token clears session and redirects to login      | Android UI — TokenRefreshTests |
| TS-008-04     | Background refresh failure leads to sign-out on next launch      | Android UI — TokenRefreshTests |
| TS-008-06     | Refreshed access_token is different from the previous one        | API — TokenRefreshApiTests |

**Not automatable via Appium/UI (documented in `TokenRefreshTests.java`, not implemented):**
- TS-008-03 — Background worker stores refreshed tokens — needs internal SharedPreferences/Room
  inspection; recommend an Android Instrumentation Test with WorkManagerTestInitHelper + Mockito
- TS-008-05 — Concurrent 401s produce only one refresh request — needs OkHttp interceptor
  inspection; recommend a unit test with OkHttp MockWebServer

### US-009 — Sign Out

| Test ID     | Description                                                        | Class          |
|-------------|-----------------------------------------------------------------------|----------------|
| TS-009-01   | Sign out dialog verified, login screen appears after confirming    | SignOutTests   |
| TS-009-02   | App relaunched after sign out lands on login screen, not home      | SignOutTests   |
| TS-009-03   | Back navigation after sign out stays on login screen                | SignOutTests   |
| TS-009-05   | Sign out while offline still clears session and navigates to login | SignOutTests   |

**Not automatable via Appium/UI (documented in `SignOutTests.java`, not implemented):**
- TS-009-04 — unregisterDevice API call cannot be intercepted via Appium/UiAutomator2; verify at
  the backend/API level (FCM token deregistration)
- TS-009-06 — WebView cookie store cannot be read via Appium on a real device; verify with an
  instrumented test (Espresso + CookieManager)

### US-012 — Web Content Navigation (Hotwire/Turbo)

`hotwireView` / `webContentLoadedIndicator` in `WebContentPage.java` are confirmed via live
Appium Inspector XML (`hotwire_view` → `hotwire_webView_container`). ⚠️ `offlineErrorHeading`
and `bottomSheetContainer` are still unconfirmed placeholders.

| Test ID     | Description                                                        | Class                       |
|-------------|-----------------------------------------------------------------------|-------------------------------|
| TS-012-01   | Web content loads after authentication with valid token            | WebContentNavigationTests   |
| TS-012-03   | Server-side auth redirect triggers native login flow (proxied via local session clear — see class doc) | WebContentNavigationTests |
| TS-012-06   | Offline error screen shown without network                          | WebContentNavigationTests   |
| TS-012-07   | Cached content shown when offline if available                      | WebContentNavigationTests   |

**Skipped at runtime:**
- TS-012-05 — Path config modal rule presents screen as bottom sheet. Manual exploration of
  the live app found no screen that presents as a bottom sheet/modal overlay — every screen
  navigates as a normal full-page transition. Flag with the dev team to confirm whether this
  behavior exists in the current build before investigating further; if confirmed absent, mark
  this test case N/A in the tracker rather than "Pending." `pathConfigModalRulePresentsAsBottomSheet()`
  throws `SkipException` with details.

**Not automatable via Appium/UI (documented in `WebContentNavigationTests.java`, not implemented):**
- TS-012-02 — Session cookie set before first WebView request — no UI signal distinguishes
  "cookie set before" vs "after"; verify with an Instrumentation Test against CookieManager
- TS-012-04 — JavaScript bridge message handled by NativeBridge — no guaranteed observable UI
  side effect; verify with a unit test calling the `@JavascriptInterface` method directly

### NFT — Non-Functional Tests (Global Regression Scenarios)

Apply across all user stories rather than to a single US.

| Test ID | Description                                                          | Class                 |
|---------|--------------------------------------------------------------------------|------------------------|
| NFT-01  | App does not crash on cold start (no stored session)                | SmokeTest (already covered — see Smoke section above) |
| NFT-02  | App does not crash when all permissions are denied                  | NonFunctionalTests     |
| NFT-04  | App recovers after its process is stopped during an active call (PROXY — force-stop via `terminateApp()`, not a true `SIGKILL`; that needs `--allow-insecure=adb_shell` on the Appium server) | NonFunctionalTests |
| NFT-08  | Release build shows no DEBUG-level entries in Logcat                | NonFunctionalTests     |

**Not automatable via Appium/UI (not implemented — infra/tooling concerns, not test code):**
- NFT-03 — No memory leaks in video call activities — needs a memory profiler (Android Studio
  Profiler/LeakCanary) attached to the process; no UI signal for a leak
- NFT-05 — Sentry error not triggered for expected/handled errors — needs Sentry dashboard/API
  access; nothing visible in the app's UI
- NFT-06 — App supports Android API 29-35 without UI regressions — not a single test case;
  it's "run the existing suite across a device/emulator matrix," a CI concern
- NFT-07 — Proguard/R8 build does not break runtime behavior — same as NFT-06; "run the smoke
  suite against a release/minified build artifact," a CI build-variant concern

---

## Test Coverage — Vivo Control iOS (Phase 1)

Locators verified from live device XML (Appium Inspector on iPhone XR, iOS 18.6). Suite: `testng-ios.xml`
(`mvn test -Dplatform=ios`). iOS test IDs are numbered per the iOS test tracker and do not correspond
1:1 with the Android TS-00x numbering above for the same US.

### US-001 — Phone Number Login with OTP

| Test ID     | Description                                                          | Class                        |
|-------------|---------------------------------------------------------------------|-------------------------------|
| TS-001-01   | Valid phone + staging OTP -> home screen (E2E)                      | PhoneNumberLoginWithOtpTests |
| TS-001-02   | Wrong OTP -> inline error message, OTP screen stays visible          | PhoneNumberLoginWithOtpTests |
| TS-001-03   | Empty OTP -> Verify button disabled, no API call possible            | PhoneNumberLoginWithOtpTests |
| TS-001-04   | Unregistered phone -> OTP entered -> "Invalid phone number or code" | PhoneNumberLoginWithOtpTests |
| TS-001-05   | Country code picker -> selecting country updates dial prefix         | PhoneNumberLoginWithOtpTests |
| TS-001-06   | Tokens stored in iOS Keychain after login (persist across terminate) | PhoneNumberLoginWithOtpTests |
| TS-001-07   | Kill app after login, relaunch -> lands on home (token survives)     | PhoneNumberLoginWithOtpTests |
| TS-001-08   | OTP input accepts only digits (non-digits filtered by model layer)   | PhoneNumberLoginWithOtpTests |
| TS-001-09   | OTP auto-advance: each digit moves focus to next field                | PhoneNumberLoginWithOtpTests |

### US-002 — Email Sign-In via WorkOS (OAuth)

WorkOS OAuth is broken end-to-end in the current build, so only the UI reachable before the
OAuth hand-off is automated.

| Test ID     | Description                                                          | Class                  |
|-------------|-----------------------------------------------------------------------|--------------------------|
| TS-002-01   | Tap "Sign in with email" -> Safari opens WorkOS URL with correct params (via Google account chooser branding) | EmailSignInWorkOSTests |
| TS-002-03   | Cancel Safari during OAuth -> returns to login screen with no stored tokens | EmailSignInWorkOSTests |

**Not automatable (OAuth flow broken, documented in `EmailSignInWorkOSTests.java`):**
- TS-002-02 — complete OAuth flow (sign-in succeeds, tokens stored) — WorkOS OAuth does not
  currently complete
- TS-002-04 — deep link code exchange — same blocker

### US-004 — Logout

Suite: `testng-signout.xml` (`mvn test -Dplatform=signout`) — runs the API check plus the iOS UI checks.

| Test ID     | Description                                                          | Class                       |
|-------------|-----------------------------------------------------------------------|-------------------------------|
| TS-004-01   | Trigger logout -> Keychain cleared, WebView cookies cleared, navigates to login | SignOutTests (iOS) |
| TS-004-02   | After logout, relaunch app -> login screen shown                     | SignOutTests (iOS)          |
| TS-004-03   | After logout, attempt API call with old token -> 401 response        | SignOutApiTests / SignOutTests (iOS delegates to the API test) |

**Not automatable (documented in `SignOutTests.java`):**
- TS-004-04 — device unregistered from backend on logout — no known endpoint to verify
  device-registry state (same gap as Android's TS-009-04)

### US-005 — Door Zone Unlock (In-Call)

| Test ID     | Description                                                          | Class                 |
|-------------|-----------------------------------------------------------------------|-------------------------|
| TS-005-01   | Full slide unlocks door, "Access Granted!" confirmed on the door panel | DoorZoneUnlockTests (iOS) |
| TS-005-02   | Single slide removes the lock control, preventing a repeat unlock attempt (dedup) | DoorZoneUnlockTests (iOS) |
| TS-005-06   | Network unavailable during call -> graceful error, no crash (requires `ios.wda.url` to be a USB/iproxy tunnel, self-skips otherwise) | DoorZoneUnlockTests (iOS) |

**Not automatable (documented in `DoorZoneUnlockTests.java`):**
- TS-005-03 / TS-005-04 — server returns FILTERED / 5xx — no known backend test hook
- TS-005-05 — expired token auto-refresh — only buildable as a pure API contract test

### US-009 — Incoming VoIP Call

| Test ID     | Description                                                          | Class                    |
|-------------|-----------------------------------------------------------------------|----------------------------|
| TS-009-01   | VoIP push received -> CallKit full-screen UI shown with caller name | IncomingVoipCallTests   |
| TS-009-02   | Accept call -> VideoCallViewController shown, Twilio connects        | IncomingVoipCallTests   |
| TS-009-03   | Decline call -> miss event API called, no video screen shown         | IncomingVoipCallTests   |
| TS-009-05   | VoIP push while app is killed -> app relaunches, CallKit shown       | IncomingVoipCallTests   |

**Not automatable (documented in `IncomingVoipCallTests.java`):**
- TS-009-04 — answered on another device -> auto-dismissed — needs a second device
- TS-009-06 — malformed payload -> not presented, error logged — no known backend hook
- TS-009-07 — token validation succeeds before presentation — no observable outcome distinct from the happy path
- TS-009-08 — push token registered on first launch — no client-observable network signal

### US-010 — Video Call Controls

| Test ID     | Description                                                          | Class                     |
|-------------|-----------------------------------------------------------------------|------------------------------|
| TS-010-01   | Camera toggle disables local video (placeholder shown), toggles back | VideoCallControlsTests    |
| TS-010-02   | Mute toggle mutes (button state changes), tap again unmutes          | VideoCallControlsTests    |
| TS-010-03   | End call dismisses the active call screen (runs last — terminates the shared call) | VideoCallControlsTests |
| TS-010-04   | Call timer starts near 00:00 and increments over time                | VideoCallControlsTests    |
| TS-010-05   | Speaker toggle routes audio without a connected Bluetooth device     | VideoCallControlsTests    |
| TS-010-06   | Speaker toggle reliably routes to the internal speaker (case 1)      | VideoCallControlsTests    |
| TS-010-07   | Speaker toggle reliably routes to the internal speaker (case 2)      | VideoCallControlsTests    |
| TS-010-08   | Connection-state label: "Connecting" -> "Ringing" -> running timer   | VideoCallControlsTests    |

### US-011 — Push Notification and Device Registration

| Test ID          | Description                                                          | Class                                      |
|-------------------|-----------------------------------------------------------------------|-----------------------------------------------|
| TS-011-03 (PROXY)   | Unanswered VoIP call -> missed-call notification shown in Notification Center | PushNotificationAndDeviceRegistrationTests |
| TS-011-04           | VoIP push received -> no standard alert/banner shown, CallKit used instead | PushNotificationAndDeviceRegistrationTests |
| TS-011-05 (PARTIAL) | Notifications permission denied -> app doesn't crash                | PushNotificationAndDeviceRegistrationTests |
| TS-011-06 (PROXY)   | Logout -> device stops receiving VoIP push                          | PushNotificationAndDeviceRegistrationTests |

**Not automatable (documented in `PushNotificationAndDeviceRegistrationTests.java`):**
- TS-011-01 — register-device API called with push+VoIP tokens on first login — not client-observable
- TS-011-02 — APNs token rotates -> update-device API called — same observability gap, plus no way
  to force an APNs token rotation on demand

### US-012 — Authenticated WebView Loading

| Test ID           | Description                                                          | Class                              |
|--------------------|-----------------------------------------------------------------------|---------------------------------------|
| TS-012-01 (PARTIAL) | WebView loads authenticated home content after login                | AuthenticatedWebViewLoadingTests   |
| TS-012-02           | Navigate to Digital Passes -> tap back -> previous page shown        | AuthenticatedWebViewLoadingTests   |
| TS-012-05           | WebView loads without network -> error shown, not a crash (requires `ios.wda.url` to be a USB/iproxy tunnel, self-skips otherwise) | AuthenticatedWebViewLoadingTests |

**Not automatable (documented in `AuthenticatedWebViewLoadingTests.java`):**
- TS-012-03 — Spanish device language sends `Accept-Language: es` header — header itself isn't
  observable client-side
- TS-012-04 — expired auth cookie silently refreshed and reinjected — no observable UI signal

### US-013 — Native Bridge Components

| Test ID     | Description                                                          | Class                          |
|-------------|-----------------------------------------------------------------------|-----------------------------------|
| TS-013-01   | Web requests camera permission -> iOS dialog shown, result returned to JS | NativeBridgeComponentsTests |
| TS-013-02   | Web requests share -> native share sheet opens with correct content   | NativeBridgeComponentsTests    |

**Not automatable (documented in `NativeBridgeComponentsTests.java`):**
- TS-013-03 — App Store rating prompt — cannot be triggered outside App Store/TestFlight
- TS-013-04 — push token delivered to JS callback — no native hook to observe
- TS-013-05 — barcode scanner — confirmed with the user (2026-08-07) this feature doesn't exist in the app

### US-015 — Network Error Handling

| Test ID                | Description                                                          | Layer / Class                |
|--------------------------|-----------------------------------------------------------------------|---------------------------------|
| TS-015-02 (API contract) | Invalid access token -> 401; refresh with an invalid refresh_token also fails | NetworkErrorHandlingTests |
| TS-015-03                | Device offline -> "No Internet Connection" alert shown, action blocked | NetworkErrorHandlingTests   |
| TS-015-04                | Network recovers -> blocked content loads successfully on retry       | NetworkErrorHandlingTests    |
| TS-015-05 (API contract) | Malformed request triggers a safe 5xx, no leaked stack trace          | NetworkErrorHandlingTests    |

TS-015-03/04 share the WDA-tunnel requirement above (Wi-Fi is disabled mid-test) and self-skip
unless `ios.wda.url` is a USB/iproxy tunnel.

**Not automatable:**
- TS-015-01 — request timeout — no reliable way to force a real network timeout on demand

---

*Framework built for Vivo Control · QA Automation Engineer: Hardik Goswami*
