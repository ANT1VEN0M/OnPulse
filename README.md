# OnPulse

**Independent Android VPN client by Bunker.**

OnPulse is a clean-room Android client project. GreatFireVPN APK research is used only as a feature/architecture reference; no decompiled proprietary code, assets, keys, endpoints, or binaries are copied into this repository.

## Current status
- [x] Private repository initialized
- [x] Android/Kotlin/Jetpack Compose scaffold
- [ ] VPN service and permission flow
- [ ] Xray engine integration (license-compatible upstream)
- [ ] Subscription import and server list
- [ ] Connectivity diagnostics
- [ ] CI release APK

## Build
Open with Android Studio or run `gradle assembleDebug`.

Package: `com.bunker.onpulse`
Min Android: 8.0 (API 26)


## Crash diagnostics
- The app captures a bounded, filtered logcat stream for its own process while running.
- After a process crash, the next launch attaches the last captured Go/Xray-related lines to the in-app crash report.
- Android may restrict logcat access; the report records capture errors when access is unavailable.
