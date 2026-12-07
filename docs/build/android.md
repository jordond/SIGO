# Build Android App

## Prerequisites

- Java 17+
- Android SDK (via Android Studio or command line tools)

## Firebase setup

The app uses Firebase for Remote Config and Crashlytics. You need to create your own Firebase
project and download the config file:

1. Go to the [Firebase Console](https://console.firebase.google.com/) and create a new project
2. Add an Android app with package name `now.shouldigooutside` (or your own package name if you've
   changed it)
3. Download `google-services.json` and place it at `apps/android/google-services.json`
4. Enable any Firebase services you need (Remote Config, Crashlytics, etc.)

> **Note:** `google-services.json` is gitignored. Each contributor must create their own Firebase
> project or obtain the file from a project maintainer.

## Configuration

`kit init` creates `.env` from `.env.example`. Fill in your values there, then render
`app-env.properties` (what Gradle reads) from it:

```shell
kit init
kit env sync
```

### API access

The app needs a way to get forecast data. Pick one of these two options:

**Option A: Direct API access** (no backend needed):

```properties
USE_DIRECT_API=true
FORECAST_API_KEY=<your Visual Crossing API key>
```

Get a key from [Visual Crossing](https://www.visualcrossing.com/).

**Option B: Custom backend:**

```properties
USE_DIRECT_API=false
APP_BACKEND_URL=https://api.your-domain.com
```

See [Cloudflare Worker](../api/cloudflare.md) for deploying your own backend.

> **Note:** If `USE_DIRECT_API` is `false` and `APP_BACKEND_URL` is blank and no `FORECAST_API_KEY`
> is set, the Gradle build will fail at configuration time.

---

## Debug APK

No signing config needed. Build with:

```shell
kit app build android     # build only
kit app install android   # build and install on a device or emulator
kit app run android       # build, install and launch
```

The APK is written to:

```
apps/android/build/outputs/apk/debug/android-debug.apk
```

---

## Release APK

Release builds require a signing keystore. If no keystore is configured, the build falls back to
the debug signing key.

`kit release setup android` does steps 1 to 3 for you: it creates the keystore in `~/.keystores/`
and writes the three `ANDROID_KEYSTORE_*` values to `.env`. To do it by hand:

### 1. Create a keystore

```shell
keytool -genkeypair \
  -keystore release.jks \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -alias my-key-alias \
  -storepass <password> \
  -keypass <password>
```

Replace `my-key-alias` and `<password>` with your own values. The store password and key password
**must be the same**. The build uses a single password for both.

You'll be prompted for name, organization, etc.

### 2. Base64 encode the keystore

The build expects the keystore as a base64 string, not a file path.

```shell
base64 -i release.jks | tr -d '\n'
```

Copy the output.

### 3. Add signing values to `.env`

```properties
ANDROID_KEYSTORE_BASE64=<base64 output from step 2>
ANDROID_KEYSTORE_PASSWORD=<password>
ANDROID_KEYSTORE_ALIAS=my-key-alias
```

kit's `dev.jordond.kit.release` Gradle plugin reads these from the environment and signs the release
build. kit loads `.env` into the environment, so run the build through `kit`.

### 4. Build

```shell
kit gradle :apps:android:assembleRelease
```

Output locations:

```
apps/android/build/outputs/apk/release/android-release.apk
```

### Verify the APK is signed

```shell
apksigner verify --print-certs apps/android/build/outputs/apk/release/android-release.apk
```

If you see your certificate details instead of the Android debug cert, signing is configured
correctly.

---

## CI / Environment variables

The signing values are read from the environment, and `APP_BACKEND_URL` falls back to it when
`app-env.properties` does not set it:

```shell
export ANDROID_KEYSTORE_BASE64="..."
export ANDROID_KEYSTORE_PASSWORD="..."
export ANDROID_KEYSTORE_ALIAS="..."
export APP_BACKEND_URL="https://api.your-domain.com"
```

To publish to Google Play, see `kit release android` in [Commands Reference](../scripts.md#releasing).

---

## Full `.env` example

```properties
# API access (pick one)
USE_DIRECT_API=true
FORECAST_API_KEY=abc123
# Or use a backend instead
# USE_DIRECT_API=false
# APP_BACKEND_URL=https://api.your-domain.com
# Release signing
ANDROID_KEYSTORE_BASE64=MIIKUQIBAzCCCh...
ANDROID_KEYSTORE_PASSWORD=my-secure-password
ANDROID_KEYSTORE_ALIAS=my-key-alias
# Optional
ENABLE_INTERNAL_SETTINGS=false
```
