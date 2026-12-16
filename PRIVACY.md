# GestureX Privacy Notice (Draft)

Last updated: December 16, 2026

GestureX is designed to process shortcut settings and touch gestures locally on the Android device.

## Data handled
- GestureX stores the overlay preference and gesture-to-action selections in Android Preferences DataStore.
- The Accessibility service receives touch events only within its small shortcut-zone overlay.
- The service is configured with canRetrieveWindowContent=false and does not read other apps' view hierarchies.
- This MVP does not collect analytics, advertising identifiers, contacts, messages, screenshots, recordings or scanned codes.

## Sharing and network access
This MVP requests no Internet permission and has no remote backend. Settings are not uploaded.

## Permissions
The Accessibility service is optional and must be enabled by the user in Android Settings. It is used to display and handle the small gesture zone above other apps. Disabling the service or switching off the overlay stops this functionality.

## Retention and deletion
Settings remain on the device until the user clears app storage or uninstalls GestureX. No server-side user data is held by this MVP.

## Contact
Before publishing, replace this section with a monitored support email and the publisher's legal contact details. Review this notice against the final feature set and Play Console Data safety declarations before release.
