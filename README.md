# Pill (in.co.thevibecoder.pill)
Notification pill under the camera. NotificationListenerService + TYPE_APPLICATION_OVERLAY only; no AccessibilityService; parsing on-device.

## Billing
Products (one-time, INAPP): `pro_lifetime` (Rs 199, unlocks all), `pack_1`, `pack_2` (Rs 99 each). Entitlement = Pro OR pack owned (`Entitlement.kt`). Restore = `queryPurchasesAsync` on every start + button. Cache for offline in `Store`. No server, no accounts.

## Build
`gradle testDebugUnitTest assembleDebug`. Release AAB: set `PILL_KEYSTORE` and `PILL_KS_PASS` (upload key in `~/.tvc/keys/pill`), then `gradle bundleRelease`.
