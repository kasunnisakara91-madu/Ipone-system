# BEST iOS — Android Home Launcher

**BEST iOS** is a complete, production-ready Android Home Launcher inspired by the **iOS 18 and iOS 26 Liquid Glass** aesthetic. Built natively in **Kotlin** and **Jetpack Compose**, it functions as a real Android `CATEGORY_HOME` launcher with live app discovery, `AppWidgetHost` support, Control Center system panels, App Library categorization, custom cropped wallpapers, and automated **GitHub Actions** APK builds.

> *Original UI & visual assets built independently for Android. Not affiliated with or endorsed by Apple Inc.*

---

## Key Features

### Home Screen & Dock
- **Multi-page Horizontal Pager** with page indicator dots and iOS-style Spotlight Search pill.
- **Liquid Glass Frosted Dock** supporting 3–5 pinned applications.
- **App Folders**: drag and drop icons in Edit Mode (or use the long-press menu) to merge apps into folders, rename folders inline, and remove apps cleanly.
- **Live Date & Clock Header** on the primary Home page.
- **Long-Press Context Menu**: Customize Home Screen, add to folders, move across pages, hide from library, open Android App Info, or uninstall non-system apps.
- **Persistent Layout**: saved locally using **Room** (`LauncherDatabase`) and synced automatically when apps are installed or uninstalled.

### App Library (App Drawer)
- **Automatic Categorization** via `ApplicationInfo.category` (Android 8.0+) with smart fallbacks.
- **Dual Views**: iOS-style Category Clusters & A–Z Alphabetical List.
- **Recent Apps Shelf** and **Instant Search**.
- **Hide Apps** from Home & Library, and unhide anytime from Settings.

### Control Center
- **Real Hardware Controls**: Flashlight (`CameraManager.setTorchMode`), Media Volume slider (`AudioManager`), Window Brightness slider, and live Battery status (`BatteryManager`).
- **System Panels**: direct shortcuts to Android Wi-Fi / Internet Panel, Bluetooth Settings, Airplane Mode Settings, Display & Rotation Settings, and Android Settings.

### Android Widget System (`AppWidgetHost`)
- Browse all installed Android widget providers.
- Bind (`ACTION_APPWIDGET_BIND`) and configure (`ACTION_APPWIDGET_CONFIGURE`) real system/app widgets.
- Resize widget height spans and persist placed widgets across launcher restarts.

### Wallpaper Studio
- **8 Built-in Wallpapers**: 4 original generated Liquid Glass artworks + 4 Dark/Light gradient themes.
- **Gallery Import & Crop**: uses the zero-permission **Android Photo Picker** (`PickVisualMedia`) with zoom/pan cropping and optional system wallpaper application (`WallpaperManager`).

### Customization, Gestures & Privacy
- **DataStore Persistence**: icon size, grid columns (4 or 5), dock icon count (3–5), app label visibility, animation speed, and Light / Dark / System theme.
- **Configurable Gestures**: Swipe Up, Swipe Down, Double Tap, Long Press, and top-right swipe down for Control Center.
- **Optional Notification Badges**: privacy-preserving `NotificationListenerService` that counts active notifications per package in memory without storing or transmitting notification content.
- **100% Local Privacy**: no login, no accounts, no analytics, and no internet tracking.

---

## Screenshots

| Home Screen (Liquid Glass) | App Library | Control Center | Wallpaper Studio |
| :---: | :---: | :---: | :---: |
| *Add screenshot* | *Add screenshot* | *Add screenshot* | *Add screenshot* |

---

## Android Compatibility

- **Minimum SDK**: Android 7.0+ (API 24) with full Android 8.0 (API 26) adaptive icons, app categories, and `NotificationListenerService` support.
- **Target / Compile SDK**: Android 16 (API 36).
- **Responsive**: adapts automatically to compact phones, large phones, foldables, and tablets.

---

## Project Structure

```text
BEST-iOS/
├── .github/
│   └── workflows/
│       ├── build.yml              # CI build: tests, Debug APK, conditional Signed Release APK
│       └── release.yml            # Manual release: Signed APK, SHA-256 checksum, GitHub Release
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt
│       │   │   ├── data/          # Room database, DataStore repository, domain models
│       │   │   ├── manager/       # AppManager, WidgetManager, ControlCenterManager, WallpaperHelper, GestureManager
│       │   │   ├── service/       # BestIosNotificationListenerService
│       │   │   ├── ui/components/ # Liquid Glass surfaces, icon rendering, badges, wallpaper view
│       │   │   ├── ui/screens/    # HomeScreen, AppDrawer, ControlCenter, SearchScreen, WallpaperScreen, SettingsScreen, WidgetPickerSheet
│       │   │   ├── ui/theme/      # Theme, Colors, locally bundled Outfit & Plus Jakarta Sans typography
│       │   │   └── viewmodel/     # LauncherViewModel
│       │   └── res/               # Adaptive icons, generated wallpapers, fonts, strings
│       └── test/                  # Robolectric & unit tests
├── gradle/
│   └── wrapper/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
└── README.md
```

---

## Uploading to GitHub & Building APKs with GitHub Actions

You do **not** need Android Studio installed locally to build APKs.

1. **Create a new repository** on GitHub.
2. **Upload or push** the entire project directory (`BEST-iOS/`) to the `main` branch:
   ```bash
   git init
   git add .
   git commit -m "Initial commit: BEST iOS Android Launcher"
   git branch -M main
   git remote add origin https://github.com/<your-username>/<your-repo>.git
   git push -u origin main
   ```
3. Open the **Actions** tab in your GitHub repository.
4. The **Build BEST iOS APK** workflow (`.github/workflows/build.yml`) starts automatically on every push to `main` and every pull request.

### Downloading Built APK Artifacts
1. Click the completed workflow run under **Actions → Build BEST iOS APK**.
2. Scroll down to **Artifacts**.
3. Download **`best-ios-debug-apk`** (contains `app-debug.apk`), or **`best-ios-release-signed-apk`** if signing secrets are configured.
4. Extract the `.zip` file to obtain the `.apk`.

---

## Release Signing Setup (Optional for CI, Required for Releases)

To enable **signed Release APKs** in `build.yml` and the manual **Release BEST iOS APK** workflow (`release.yml`):

1. **Generate an upload keystore** (using `keytool` from JDK 17):
   ```bash
   keytool -genkeypair -v \
     -keystore best-ios-upload.jks \
     -alias upload \
     -keyalg RSA \
     -keysize 2048 \
     -validity 10000
   ```
2. **Base64-encode the keystore**:
   - **macOS/Linux**: `base64 -w 0 best-ios-upload.jks` (on macOS use `base64 -i best-ios-upload.jks | tr -d '\n'`)
   - **PowerShell**: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("best-ios-upload.jks"))`
3. In your GitHub repository, open **Settings → Secrets and variables → Actions → New repository secret** and add:
   - `KEYSTORE_BASE64`: The single-line Base64 string of your `.jks` file.
   - `KEYSTORE_PASSWORD`: Your keystore password.
   - `KEY_ALIAS`: Your key alias (e.g., `upload`).
   - `KEY_PASSWORD`: Your key password.
4. To publish a versioned release, open **Actions → Release BEST iOS APK → Run workflow**, enter a version such as `1.0.0`, and click **Run workflow**. A GitHub Release with `BEST-iOS-v1.0.0.apk` and its `.sha256` checksum will be created automatically.

---

## Installing the APK & Setting BEST iOS as Default Launcher

1. Transfer the downloaded `.apk` to your Android phone and tap it to install (enable **Install unknown apps** if prompted by Android).
2. Open **BEST iOS**.
3. Tap the **"Set BEST iOS as Default Home"** banner at the top of the Home screen (or go to **Launcher Settings → Default Home Launcher → Set Home**).
4. Choose **BEST iOS** in the Android system **Home app** dialog.
5. *(Optional)* To enable notification count badges, open **Launcher Settings → Notification Badges** and grant **Notification Access**.

---

## Troubleshooting

- **Widgets do not appear after restore**: Android requires user confirmation the first time a launcher binds a widget (`ACTION_APPWIDGET_BIND`). Tap **Retry** if canceled.
- **Flashlight tile shows Unavailable**: Only devices with a camera flash unit expose `FLASH_INFO_AVAILABLE = true`.
- **GitHub Release workflow fails immediately**: Ensure all four secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) are set under **Settings → Secrets and variables → Actions**.
- **Debug APK won't install over an older Release APK**: Android signatures differ between Debug and Release builds. Uninstall the previous build before switching build types.
