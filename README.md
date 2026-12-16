# GestureX

GestureX is an original Android gesture shortcut utility. It turns a small, user-enabled camera-cutout/edge touch zone into a configurable shortcut controller.

## Current MVP
- Kotlin, Jetpack Compose and Material 3
- Preferences DataStore for local settings
- AccessibilityService with a small TYPE_ACCESSIBILITY_OVERLAY touch zone
- Single tap, double tap, long press and directional fling detection
- Local mappings for camera, Android Settings, calculator and a basic palette feedback action
- Welcome screen, dashboard, mapping screen and diagnostics screen
- No analytics, ads, network permission, microphone, camera capture or remote data transfer

## Build
Open in Android Studio with JDK 17 and Android SDK Platform 36 installed. GitHub Actions installs Gradle 9.9.3, generates the wrapper, runs unit tests and lint, then uploads a debug APK artifact.

For a local command-line build:
    gradle wrapper --gradle-version 9.9.3
    ./gradlew assembleDebug testDebugUnitTest lintDebug

## First run
1. Install and open GestureX.
2. Open Android Accessibility settings from the dashboard.
3. Enable GestureX gesture controller. Android shows its own confirmation.
4. Return to GestureX and turn on the shortcut zone.
5. Test the configured tap gestures in the top-center zone.

## Platform notes
Android has no universal public API that reliably identifies every OEM punch-hole camera's exact center. This MVP uses a top-center default zone; cutout-aware placement and manual X/Y/size controls are planned. Global Back, Home, Recents, notification shade, lock-screen, screenshot, DND and recording actions are restricted or version-dependent and are not claimed as implemented. Swipe gestures are detected but not configurable yet. Test on physical devices before release.

## Privacy
This MVP requests no Internet, camera, microphone, contacts or phone permissions. The Accessibility service declares canRetrieveWindowContent=false. Settings are stored locally with DataStore.

See PRIVACY.md, PERMISSIONS.md and KNOWN_LIMITATIONS.md.
