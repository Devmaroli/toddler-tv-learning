# Jay's Learning (4K Android TV)

Series 1 (Alphabet and Numbers). A self-contained, single-file HTML learning app built for 4K Android TV (`1920×1080` and `3840×2160`) with full D-pad remote navigation.

## Features
- **Two Separate Tracks:** Numbers (`1–20`) and Alphabet (`A–Z`), never mixed.
- **Slide-Based Boards:** `1–10` / `11–20` for Numbers and `A–M` / `N–Z` for Alphabet.
- **Cards Learning Game:**
  - **Normal** (in-order) and **Two-Step Shuffle** (1st press: Slide 1 only — `1–10` or `A–M (13)`; 2nd press: both slides — `1–20` or `A–Z (26)`).
  - **Visual Guides vs. Plain View** flip button, with 6 harmonized pastel-tint accents in Visual Guides mode.
  - **Say It** Web Speech pronunciation with safe fallback badge.
- **Bright Room & Cozy Evening Themes:** Warm cream default (`#FFF9EE`) plus a D-pad-accessible dark slate toggle (`#161B26` with `#FEF3C7` cards).
- **TV Typography:** Fredoka + Nunito with offline rounded system fallbacks.

## Usage
Open `index.html` directly in any browser or Android TV WebView/browser, or enable GitHub Pages on the `main` branch.

## Android TV APK

The `android-tv/` wrapper packages the same HTML into a full-screen Android TV
app with D-pad navigation, a TV launcher banner, and no network permission.
It requires Android TV 6.0 (API 23) or later. **Say It** uses an installed
offline English text-to-speech voice; the app shows an unavailable message
if the TV lacks one.

To build locally on Linux, install JDK 17 or later, Python 3, `zip`, and Android
SDK platform 35 and build tools 35.0.0. Set `ANDROID_HOME` and
`TV_KEYSTORE` (an absolute path to a private PKCS12 keystore with the alias
`toddler-tv`), and set `TV_KS_PASS` privately in your shell. Run
`./android-tv/build.sh` from the repository root. The signed APK is written to
`android-tv/out/Jays-Learning-TV-1.0.apk`. Keep the signing key private and
reuse it for updates. For sideloading with a connected development device:

```bash
adb install -r android-tv/out/Jays-Learning-TV-1.0.apk
```
