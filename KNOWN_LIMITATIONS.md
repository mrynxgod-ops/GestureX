# Known limitations

1. The overlay uses a top-center default position. OEM-specific cutout detection and manual X/Y/size controls are not implemented yet.
2. The overlay can intercept touches only inside its own small rectangular bounds. It may overlap status-bar gestures on some devices; test before daily use.
3. Single tap, double tap and long press can be assigned to the included basic actions. Swipe directions are detected but not configurable.
4. The action palette currently provides lightweight confirmation; a full palette UI is planned.
5. Foreground-app blacklist, pause-on-call, pause-on-keyboard, profiles, orientation-aware positioning and battery diagnostics are not implemented.
6. Accessibility overlay behavior varies across OEM skins and Android releases.
7. Android restricts or varies global navigation, screenshots, DND, lock-screen and recording actions. Future versions will use supported public APIs and explicit user consent only.
8. CI generates the Gradle wrapper before building. For local CLI use, generate it with Gradle 9.9.3 as described in README.
