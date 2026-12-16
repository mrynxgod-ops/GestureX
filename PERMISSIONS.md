# Permission explanations

| Permission or access | Current MVP | Purpose | Data collection |
|---|---|---|---|
| Accessibility Service | Optional, required for overlay | Display a small accessibility overlay and detect touch gestures inside it | No view hierarchy access; canRetrieveWindowContent=false |
| Display over other apps | No separate overlay permission requested | Accessibility overlay window type is used after the user enables the service | No full-screen overlay |
| Camera | Not requested | Future camera or torch features only, after explicit user action | No camera capture in current MVP |
| Microphone | Not requested | Future audio recording only, after explicit user action | No audio recording |
| Notifications | Not requested | Future optional service status notification | None in current MVP |
| Contacts or Phone | Not requested | Future optional contact shortcuts only | None in current MVP |
| Internet | Not requested | No network feature exists in the MVP | No network transfer |
