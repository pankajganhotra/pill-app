# Pill (in.co.thevibecoder.pill)
Notification pill under the camera. NotificationListenerService + TYPE_APPLICATION_OVERLAY only; no AccessibilityService; parsing on-device.

## Billing
Products (one-time, INAPP): `pro_lifetime` (Rs 199, unlocks all), `pack_1`, `pack_2` (Rs 99 each). Entitlement = Pro OR pack owned (`Entitlement.kt`). Restore = `queryPurchasesAsync` on every start + button. Cache for offline in `Store`. No server, no accounts.

## Build
CI runs `./gradlew testDebugUnitTest assembleDebug bundleRelease` in `android/`. Release: run the Release workflow or push a `v*` tag; it signs the AAB and, once the Play app exists and the repo variable `PLAY_UPLOAD` is `true`, uploads it.
