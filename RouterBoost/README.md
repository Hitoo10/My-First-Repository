# RouterBoost

Android Wi-Fi diagnostics and connection troubleshooting app (Kotlin, Android Studio / Gradle).

## Implemented features
- Displays the connected Wi-Fi SSID (when Android permissions and location settings allow), BSSID, frequency, link speed, RSSI, local IP and gateway.
- Tests gateway reachability and HTTPS internet connectivity.
- Measures actual download throughput using Cloudflare's public speed-test endpoint.
- Provides cautious diagnostics based on measured results.
- Opens Android's native Wi-Fi settings so the user can make supported changes such as selecting a stronger/less congested access point or reconnecting.

## Important technical limits
RouterBoost runs without privileged/root access and does not control the access point. An Android app cannot universally increase the ISP plan speed, remove a hotel bandwidth cap, change router QoS, or allocate bandwidth to other devices. Wi-Fi link speed is not internet throughput. A download test measures the current path and can vary with server load and network conditions.

Real router-side management (QoS, per-device limits, channel/band changes) requires the router model and an authorized management interface/API or admin credentials. It cannot be implemented generically for every hotel router. The app must never attempt to bypass network-owner restrictions.

## Build
Open this folder in Android Studio, allow Gradle sync, then Build > Build APK(s).

- JDK 17
- Android Gradle Plugin 8.7.3
- Gradle 8.9
- compileSdk 35, minSdk 26

The app requests location permission because Android may redact Wi-Fi identifiers without it. No account or backend is required.
