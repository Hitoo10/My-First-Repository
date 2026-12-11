# RouterBoost

Android Wi-Fi diagnostics app (Kotlin, Android Studio / Gradle).

## Features
- Shows Wi-Fi SSID (when Android permissions and location settings allow), BSSID, frequency, link speed, RSSI, local IP and gateway.
- Tests gateway reachability and HTTPS internet connectivity.
- Runs an actual download-throughput test against Cloudflare's public speed test endpoint.
- Gives a cautious diagnosis based on measured results.

## Important limitations
RouterBoost runs on the phone only. It cannot change hotel-router QoS, remove bandwidth caps, bypass captive portals, or guarantee faster internet. Link speed is the Wi-Fi radio association rate, not internet throughput. Results vary with server load and network conditions.

## Build
Open this folder in Android Studio, allow Gradle sync, then Build > Build APK(s).
- JDK 17
- Android Gradle Plugin 8.7.3
- Gradle 8.9
- compileSdk 35, minSdk 26

The app requests location permission because Android may redact the connected SSID/BSSID without it. No account or backend is required.
