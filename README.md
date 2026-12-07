# WebToApp Builder: website → signed Android app (APK + AAB)

A self-hosted, clean-room "Website to App" system with three parts:

| Folder | What it is |
|---|---|
| `server/` | Build server: Node.js 22 + TypeScript + Express 5 + SQLite (built-in `node:sqlite`). REST API `/v1`, a job queue (1 worker by default), icon generation (sharp), per-app keystore (keytool), Gradle `assembleRelease bundleRelease`, apksigner check. |
| `template/` | The WebView Android project (Kotlin, minSdk 24, target 35) that every generated app is built from. Reads `assets/config.json`. |
| `client/` | **WebToApp Builder**, the phone app (Kotlin, Jetpack Compose M3, MVVM, Retrofit/OkHttp, package `com.saime.devs.webtoapp`). |

No ads, no in-app purchases, no credits, no watermark. Every generated app gets **its own signing key**, which you can download.

```
Phone (WebToApp Builder) ──HTTP──▶ Build server (your PC) ──▶ copies template/ ──▶ writes config/icons/name/package
                                         │                                            ──▶ keytool (once per app)
                                         └──◀── APK + AAB + keystore ◀── Gradle assembleRelease bundleRelease
```

---

## 1. Run the server on Windows (native, no Docker)

### Prerequisites

| Need | Version | How to get it |
|---|---|---|
| Node.js | **22.13 or newer** (22 LTS or 24) | `winget install OpenJS.NodeJS.LTS` or https://nodejs.org |
| JDK | **17-22** | Android Studio's bundled JBR works: `C:\Program Files\Android\Android Studio\jbr`. Or `winget install EclipseAdoptium.Temurin.21.JDK` |
| Android SDK | `platforms;android-35`, `build-tools;35.0.0` (any 34+ works), `platform-tools` | Android Studio → Settings → Languages & Frameworks → Android SDK. Default location `%LOCALAPPDATA%\Android\Sdk` |
| RAM | 4 GB free for one worker | Gradle + D8 |
| Internet (first build only) | ~300-500 MB | Gradle 8.9 + Android Gradle Plugin 8.7.3 + AndroidX libraries download once into `%USERPROFILE%\.gradle` |

### Start it

1. Unzip `WebToApp-source.zip`, for example to `C:\WebToApp` (short paths avoid Windows' 260-character path limit).
2. Open PowerShell in that folder and run:

   ```powershell
   powershell -ExecutionPolicy Bypass -File .\start-windows.ps1
   ```

   or just double-click `start-windows.cmd`.

   The script:
   - checks Node, then finds a JDK (`-JavaHome`, `%JAVA_HOME%`, Android Studio JBR, Temurin, Microsoft JDK) and the SDK (`-AndroidHome`, `%ANDROID_HOME%`, `%LOCALAPPDATA%\Android\Sdk`);
   - creates `server\.env` with a random `ADMIN_API_KEY` the first time;
   - runs `npm ci` and `npm run build`;
   - starts the server on port 3000 with data in `C:\w2a`, and prints your PC's LAN address(es).

   Options: `-Port 3000 -DataDir C:\w2a -Workers 1 -JavaHome "<path>" -AndroidHome "<path>" -InstallSdkPackages -OpenFirewall -Rebuild`.

3. **Allow the port through Windows Firewall** (once, in an *Administrator* PowerShell) so the phone can reach the PC:

   ```powershell
   New-NetFirewallRule -DisplayName "WebToApp Build Server" -Direction Inbound -Protocol TCP -LocalPort 3000 -Action Allow -Profile Private
   ```

   (or run the script once as Administrator with `-OpenFirewall`). Your Wi-Fi network must be set to **Private** in Windows.

4. Check it: open `http://localhost:3000/health` in a browser on the PC.

### Manual commands (same as the script)

```powershell
cd C:\WebToApp\server
npm ci
npm run build
$env:JAVA_HOME   = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:DATA_DIR    = "C:\w2a"
$env:ADMIN_API_KEY = "put-a-long-random-string-here"
node --disable-warning=ExperimentalWarning dist\index.js
```

### Phone setup

1. Install `WebToAppBuilder-debug.apk` on the phone.
2. On the PC run `ipconfig` and note the **IPv4 Address** of the Wi-Fi adapter (e.g. `192.168.1.10`).
3. In the app: **Settings → Server URL** = `http://192.168.1.10:3000` → **Test connection**. The phone registers itself and gets a private token automatically.
   - Android emulator on the same PC: `http://10.0.2.2:3000` (the default).
4. **New app** → paste URL → name and package are suggested → pick icon/colour/options → **Create & build**.
5. When it says *Ready*: download **APK** (tap **Install**), **AAB** (for Play Console) and the **signing key ZIP** (keep it: Google Play needs the same key for every update).

---

## 2. Run with Docker (Linux server / VPS / Docker Desktop)

```bash
ADMIN_API_KEY=$(openssl rand -hex 32) docker compose up -d --build
docker compose logs -f
```

The image contains Node 22, OpenJDK 17, Android cmdline-tools, `platforms;android-35`, `build-tools;35.0.0`. Volumes: `webtoapp-data` (DB, icons, keystores, outputs) and `gradle-cache` (`/gradle`, reused between builds so only the first build downloads dependencies). Put it behind Caddy/nginx for HTTPS, or set `TLS_CERT`/`TLS_KEY` to PEM files.

## 3. Run natively on Linux/macOS

```bash
cd server && npm ci && npm run build
ANDROID_HOME=$HOME/Android/Sdk JAVA_HOME=/path/to/jdk-21 ADMIN_API_KEY=... npm start
```

---

## 4. Configuration (`server/.env` or environment variables; real env vars win)

| Variable | Default | Meaning |
|---|---|---|
| `PORT` / `HOST` | `3000` / `0.0.0.0` | Listen address |
| `ADMIN_API_KEY` | (empty) | Admin key, sees all apps. Send `Authorization: Bearer <key>` or `X-API-Key: <key>` |
| `REGISTRATION_SECRET` | (empty = open) | If set, phones must send it to get a device token |
| `ANDROID_HOME`, `JAVA_HOME` | from env | SDK and JDK 17-22 used for Gradle/keytool/apksigner |
| `DATA_DIR` | `server/data` | SQLite DB, icons, keystores, build outputs, per-app Gradle workspaces |
| `TEMPLATE_DIR` | `../template` | WebView template project |
| `WORKERS` | `1` | Parallel builds |
| `BUILD_TIMEOUT_MIN` | `30` | Kill a build that runs longer |
| `GRADLE_DAEMON` | `true` | Keep Gradle warm between builds (much faster) |
| `W2A_GRADLE_USER_HOME` | (empty = `~/.gradle`) | Shared Gradle cache folder |
| `GRADLE_EXTRA_ARGS` | (empty) | e.g. `--offline` |
| `TLS_CERT`, `TLS_KEY` | (empty) | PEM paths → server speaks HTTPS directly |
| `PUBLIC_BASE_URL` | (empty) | Base for download links when behind a proxy |
| `MAX_ICON_MB` | `2` | Icon upload limit |

Speed: each app keeps its own workspace in `DATA_DIR/workspaces/<appId>`, the Gradle build cache is on, and the daemon stays warm, so rebuilds take seconds. The very first build on a new machine downloads Gradle and libraries.

---

## 5. REST API (`/v1`)

Auth: `Authorization: Bearer <device token | ADMIN_API_KEY>` (or `X-API-Key`). There are no passwords. Device tokens are random 256-bit values; only their SHA-256 is stored.

| Method & path | Body / result |
|---|---|
| `GET /health` (public) | server status |
| `POST /v1/auth/device` (public) | `{deviceId, label?, registrationSecret?}` → `{token, ownerId}` |
| `POST /v1/apps` | JSON or multipart (`icon` = PNG/JPEG/WebP ≤ 2 MB). Fields: `name`, `websiteUrl`, `packageName?` (auto-suggested), `themeColor`, `splashColor?`, `orientation` (`auto`/`portrait`/`landscape`), `versionName`, `versionCode`, `pullToRefresh`, `loader`, `fullScreenMode`, `navigationButtons`, `externalLinksInBrowser`, `notificationsEnabled` → app (status `DRAFT`) |
| `GET /v1/apps?page=&limit=` | your apps (with `latestBuild`) |
| `GET/PATCH/DELETE /v1/apps/{id}` | read / edit (package name is fixed) / delete (409 while building) |
| `GET /v1/apps/{id}/icon` | 512×512 PNG |
| `POST /v1/apps/{id}/build` | → `202 {id, status: "QUEUED", queuePosition}` (409 if one is running) |
| `GET /v1/apps/{id}/builds` | build history |
| `GET /v1/builds/{id}?tail=80` | `status` ∈ `QUEUED`, `IN_PROGRESS`, `SUCCESS`, `FAILED`, `errorMessage`, `logTail[]`, `apkDownloadUrl`, `aabDownloadUrl`, sizes |
| `GET /v1/builds/{id}/log` | full log (text) |
| `GET /v1/builds/{id}/apk`, `/aab` | signed outputs |
| `GET /v1/apps/{id}/keystore` | ZIP: `release.p12` + `keystore-info.txt` (alias + password) |
| `GET /v1/suggest-package?name=&url=` | `{packageName}` |

Colours: `#RRGGBB` or `#RRGGBBAA`. Booleans accept `true/false/1/0/yes/no/on/off` (multipart sends strings).

### curl walkthrough

```bash
KEY=<ADMIN_API_KEY>
curl -s -X POST http://localhost:3000/v1/apps -H "X-API-Key: $KEY" \
  -F name="Example Domain" -F websiteUrl=https://example.com -F themeColor="#0B57D0" \
  -F navigationButtons=true -F icon=@icon.png
curl -s -X POST http://localhost:3000/v1/apps/<appId>/build -H "X-API-Key: $KEY"
curl -s "http://localhost:3000/v1/builds/<buildId>?tail=20" -H "X-API-Key: $KEY"
curl -OJ http://localhost:3000/v1/builds/<buildId>/apk -H "X-API-Key: $KEY"
curl -OJ http://localhost:3000/v1/builds/<buildId>/aab -H "X-API-Key: $KEY"
curl -OJ http://localhost:3000/v1/apps/<appId>/keystore -H "X-API-Key: $KEY"
```

(On Windows PowerShell use `curl.exe`, not the `curl` alias.)

---

## 6. What a generated app does (template)

- Full-screen WebView with JavaScript, DOM storage, cookies (incl. third-party), zoom, mixed content (compat), HTML5 video full screen.
- **Splash screen** (AndroidX SplashScreen) in the splash colour with the app icon; adaptive launcher icon + round icon from the uploaded image (or a letter icon).
- **Loader** progress bar, **pull-to-refresh**, **full-screen** (immersive), **bottom navigation** (back/forward/reload/home), system **back** goes back in history, "press back again to exit".
- **External links**: other domains open in the browser (toggle); `tel:`, `mailto:`, `whatsapp:`, `intent:`, `market:` … always open the right app; `target=_blank` / `window.open` handled.
- **File upload** (`<input type=file>`, single/multiple) via the system picker; **downloads** through DownloadManager with cookies and user agent.
- **Geolocation**, **camera/microphone** (`getUserMedia`) with runtime permission prompts.
- **Offline page** with Retry when a page can't load; pages already visited are served from cache while offline.
- **Notifications** (toggle): asks for notification permission and maps the web `Notification` API to Android notifications (`new Notification("Hi", {body: "..."})`), limited to the app's own site. Remote push (FCM) isn't included because it needs your own Firebase project.
- Orientation lock (auto/portrait/landscape), status-bar colour from the theme colour, Android 15 edge-to-edge insets handled.

## 7. Tests

```bash
cd server && npm test        # vitest: config validation, escaping, auth scoping, multipart, queue rules (21 tests)
cd client && ./gradlew testDebugUnitTest assembleDebug   # client unit tests + debug APK
```

## 8. Build the client yourself

Open `client/` in Android Studio (or run `gradlew.bat assembleDebug`). Output: `client/app/build/outputs/apk/debug/app-debug.apk`.

## 9. Security notes

- Use it on your own network, or put it behind HTTPS (`TLS_CERT`/`TLS_KEY` or a reverse proxy) and set `REGISTRATION_SECRET` if it's reachable from the internet.
- Keystore passwords are random per app and stored in the server DB so the server can sign updates. Back up `DATA_DIR` (or download each keystore ZIP).
- Signing secrets reach Gradle only through environment variables, not files in the project or command-line arguments.
