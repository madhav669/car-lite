# Car Lite — Ultra-Lightweight Automotive Launcher

**Car Lite** is a ~34 KB, zero-dependency Android car launcher built in pure Java and XML for low-RAM aftermarket Android head units. Designed around Google's **Coolwalk / Android Automotive HMI** dark-mode principles, it keeps RAM overhead minimal while giving you a modern split-screen dashboard, live Bluetooth audio controls, customizable app tiles, and a floating mini-player over offline navigation.

## Screenshots

| Coolwalk Split Dashboard (1024×600) | Maps + Floating Mini-Player |
|---|---|
| ![Car Lite Dashboard](docs/screenshots/home-dashboard.png) | ![Maps + Music Mini-Player](docs/screenshots/maps-mini-player.png) |

## Download

Grab the ready-to-install **`CarLite.apk`** (~34 KB) from the **[Releases page](https://github.com/madhav669/car-lite/releases/latest)** — no Android SDK required.

---

## Key Features

- **True-Black Coolwalk Dark UI:** `#000000` background with tonal `#12151C` / `#171B24` cards to eliminate nighttime cabin glare and blend into the head unit bezel.
- **Live Bluetooth Now Playing Card:** Reads active `MediaSession` metadata (`A2dpMediaBrowserService`) via `NotificationListenerService` to display track title, artist, elapsed/total time, progress bar, and colorful **Prev / Play-Pause / Next** controls.
- **Bluetooth Auto-Switch / Auto-Play (`BtConnectReceiver`):** Automatically opens Jancar's `BTMusicActivity` and sends `KEYCODE_MEDIA_PLAY` when Bluetooth A2DP connects—fixing the common Jancar/AC8227L issue where BT audio stays muted until `BT Music` is opened manually.
- **6 Customizable Tiles:** **Long-press any tile** to assign any installed app or specific activity (`SharedPreferences` persisted across reboots).
- **Maps + Music Parallel Mode (`MiniPlayerService`):** Launches a draggable floating mini-player overlay (`TYPE_APPLICATION_OVERLAY`) on top of **OsmAnd~** (or any navigation app) for side-by-side map + media control.
- **GPS Cold-Start Warm-Up:** Triggers `force_xtra_injection`, `force_time_injection`, and a 2-minute 1s `LocationManager` warm-up on boot so `mnld` locks satellites faster.
- **Tiny Footprint:** ~34 KB APK, zero third-party libraries, zero Gradle/Kotlin runtime overhead.

---

## Supported Devices & Screens

### Tested & Pre-Configured Hardware
- **SoC / Platform:** MediaTek / AutoChips **`ac8227l`** (`MT8227L`, 32-bit `armeabi-v7a`)
- **Firmware / Board Family:** **`JCAC10003-OA1`** (`8227L_demo`, Jancar / AutoChips `com.jancar.*` & `com.autochips.*` stack)
- **OS:** Android **8.1 Oreo** (SDK 27, often displayed/spoofed as Android 10.0 in head unit settings)
- **Screen:** **1024×600** landscape (`160 dpi`)

### General Compatibility
While the default tile mappings target Jancar `ac8227l` (`JCAC10003`) apps (`com.jancar.bluetooth`, `com.jancar.music`, `com.jancar.audiosettings`, `com.jancar.settings`, `com.jancar.radio`), **Car Lite works on any landscape Android 7.0+ (API 24+) car head unit or dashboard tablet** (e.g., `1024×600`, `1280×720`):
- All 6 main tiles can be reassigned to your unit's own apps by **long-pressing any tile**.
- **All Apps** launches exact `ComponentName` activities (supporting head units that expose multiple launcher activities inside one package, such as `MainActivity` + `BTMusicActivity`).

---

## Default Companion Apps Wired

| Tile / Button | Target Package | Purpose |
|---|---|---|
| **Android Auto** | `com.andrerinas.headunitrevived` (fallback: `gb.xxy.hr`, `gb.xxy.trial`) | Wired & Wireless Android Auto |
| **Offline Maps** | `net.osmand.plus` (fallback: `net.osmand`, `app.organicmaps.web`) | 100% offline turn-by-turn navigation |
| **Bluetooth** | `com.jancar.bluetooth` | Hands-free dialer & contacts |
| **BT Music** | `com.jancar.music/.activity.BTMusicActivity` | Bluetooth A2DP audio player |
| **Audio / EQ** | `com.jancar.audiosettings` | 15-band DSP equalizer |
| **Car Settings** | `com.jancar.settings` | Vehicle / factory settings |
| **AirPlay** *(top bar)* | `io.github.jqssun.airplay` | iPhone AirPlay screen & audio mirroring |
| **Radio** *(top bar)* | `com.jancar.radio` | FM/AM tuner |

---

## Build & Install (No Gradle Required)

Requires **Java JDK 11+** and **Android SDK Build-Tools** (`aapt2`, `d8`, `zipalign`, `apksigner`):

```sh
BT="$HOME/Library/Android/sdk/build-tools/36.0.0"
PLAT="$HOME/Library/Android/sdk/platforms/android-35/android.jar"
mkdir -p build/gen build/classes build/res

"$BT/aapt2" compile --dir res -o build/res/compiled.zip
"$BT/aapt2" link -I "$PLAT" --manifest AndroidManifest.xml --java build/gen -o build/unsigned.apk build/res/compiled.zip

javac --release 11 -cp "$PLAT" -d build/classes build/gen/com/car/lite/R.java src/com/car/lite/*.java
"$BT/d8" --lib "$PLAT" --min-api 24 --output build build/classes/com/car/lite/*.class

(cd build && zip -j unsigned.apk classes.dex)
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk

keytool -genkey -v -keystore debug.keystore -storepass android \
  -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Android Debug,O=Android,C=US"

"$BT/apksigner" sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android \
  --out build/CarLite.apk build/aligned.apk
```

### Install & Grant Permissions via ADB
```sh
adb install -r build/CarLite.apk
adb shell appops set com.car.lite SYSTEM_ALERT_WINDOW allow
adb shell cmd notification allow_listener com.car.lite/.MediaListenerService
adb shell pm grant com.car.lite android.permission.ACCESS_FINE_LOCATION
adb shell pm grant com.car.lite android.permission.ACCESS_COARSE_LOCATION
adb shell cmd package set-home-activity com.car.lite/.MainActivity
adb shell am start -n com.car.lite/.MainActivity
```

---

## License

MIT
