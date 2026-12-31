![Tidelit. Set a timer. Mix your own quiet.](docs/images/banner.jpg)

[![Download APK](https://img.shields.io/badge/Download-APK-14695c)](https://github.com/intensivefootcream/tidelit/releases/latest)
[![Android 10+](https://img.shields.io/badge/Android-10%2B-123d37)](#install)
[![Size](https://img.shields.io/badge/APK-9.55_MB-14695c)](https://github.com/intensivefootcream/tidelit/releases/latest)
[![Offline playback](https://img.shields.io/badge/Playback-offline-123d37)](#privacy)

**Choose a place, set a timer and watch a tiny sailboat carry you through a focus session.**

A loop can draw your attention back to the exact moment the rain starts over. A loud hiss can bury the birds you wanted to hear. Tidelit gives each layer its own volume and blends the end of each recording into its beginning. [How audio crossfades work](https://manual.audacityteam.org/man/creating_a_crossfade.html).

## Find your place

| Soundscape | What you hear |
| --- | --- |
| Golden hour | Waves, a breeze and distant birds |
| Rain shelter | Rain on the lake, a fire and low thunder |
| Polar night | Brown noise with wind and crickets |
| Open fields | A stream with birds and wind |
| Afterglow | Soft waves, crickets and pink noise |
| Snowbound | A crackling fire, wind and brown noise |

| With a simple loop player | With Tidelit |
| --- | --- |
| A fixed recording | Mix eight credited recordings and choose one of five noise colours |
| Hard restart at the end of the file | Choose 2, 5, 8 or 12 seconds of overlap, capped at one third of the recording |
| A separate timer | A boat tracks the current interval. The mix softens during breaks and fades at the end. |

```mermaid
flowchart TD
    A[Choose a scene] --> B[Adjust the mix]
    B --> C[Start focus]
    C --> D{Interval complete?}
    D -->|More rounds| E[Quieter break]
    E --> C
    D -->|Last round| F[Fade and stop]
```

## Layouts

| Tablet | Phone |
| --- | --- |
| ![Golden hour](docs/images/tablet.jpg) | ![Polar night](docs/images/phone.jpg) |
| Side-by-side controls | Compact layout in AMOLED |

Android layout renders from Robolectric. Physical devices and window decorations may differ.

## Install

1. Download **Tidelit.apk** from [Releases](https://github.com/intensivefootcream/tidelit/releases/latest).
2. Open it on Android 10 or later. If prompted, allow installation from the app that opened this file. You can revoke that permission after installation.
3. Pick **Start focus**. Allow notifications if you want session controls in the notification shade. No account is needed.

## Use

- Tap the timer name to select Pomodoro (4 × 25 min with 5 min breaks), Deep work (2 × 50 min with a 10 min break), Countdown, Open ended or Custom. Open mode counts up and the boat makes a crossing each hour.
- Switch scenes during a session. Tap a sound icon to mute or restore it. Noise colours run from brown to violet. Picking a colour turns noise on. **Save mix** stores the scene and levels on this device.
- **Add your music** opens Android’s audio picker. Choose a local file you own. Saved mixes use the currently selected file at the saved level. The file loops independently without the field recording crossfade.
- Expand the landscape for a quiet view. Settings offers System, Light, Dark and AMOLED, motion and recording overlap.
- Long-press the app icon for **Play or pause** or add the Tidelit tile via Quick Settings. Compatible launchers can invoke `tidelit://toggle` via ACTION_VIEW or `studio.tidelit.TOGGLE` with the package `studio.tidelit`. This public action only toggles playback.
- **Space** plays or pauses, **1–6** switch scenes, **T** opens timers, **F** toggles the focus view, **M** switches compact panels, **S** opens settings, **H** opens help and **Esc** returns.

## Privacy

| Access | Purpose | Required? |
| --- | --- | --- |
| Foreground service and media playback | Keep a user-started session running when the app is hidden | Yes, Android grants these at install |
| Notifications | Display playback controls | Optional on Android 13+ |
| Internet | Check the public GitHub release endpoint manually or, if enabled, once daily when opened | Declared at install. No network needed for playback |
| One audio document | Play your chosen file using Android's picker | Optional. No broad storage permission |

No tracking, ads, account or analytics. Preferences and saved mixes stay on the device. GitHub receives ordinary connection information when checking releases. Installation always needs your approval. The update check is off by default.

## Troubleshooting

<details><summary>Playback paused when I left the app</summary>

Audio focus loss and headphone disconnection pause playback. If Samsung stops the process, check battery restrictions for Tidelit. Resume the last saved timer from the app. A new play starts the recordings and local file from the beginning.
</details>

<details><summary>I can hear a repeated sound</summary>

Try a longer recording crossfade under Settings. Distinct calls or thunder may still be recognisable. Mute the source to isolate it. Short files limit the maximum overlap.
</details>

<details><summary>My music file is unavailable</summary>

Choose the file again if it was moved or its access was revoked. Use a local file supported by the device.
</details>

## Build

Use JDK 21, Gradle 8.14.3, Android SDK 35 and Build Tools 35.0.0. Run `gradle :app:testDebugUnitTest :app:assembleDebug` from the repository root. Tests use JUnit and Robolectric. CI saves the layout renders.

For your own release set TIDELIT_STORE to your PKCS12 path and TIDELIT_PASS to its password, with alias tidelit. Run `gradle :app:assembleRelease`. An independent key cannot update a build signed with the original key. For automated tag builds configure TIDELIT_P12 (base64 keystore) and TIDELIT_PASS as private Actions secrets and set the repository variable TIDELIT_SIGNING to enabled before pushing a version tag. Never commit signing material.

| File under app/src/main/java/studio/tidelit | Responsibility |
| --- | --- |
| Core.kt | Clock, equal-power joins, noise filters and sample mixing |
| Audio.kt | Android decoding and AudioTrack output |
| Playback.kt | Session service, audio focus, tile and shortcuts |
| Studio.kt | App state, preferences and optional update check |
| MainActivity.kt, Visuals.kt, Panels.kt | Compose layouts, artwork, motion, keyboard controls and settings |

## Compatibility

Android 10+ (API 29), targeting Android 15 (API 35). Designed for resizable windows and DeX. No physical Samsung or headphone tests yet. The release APK passed apksigner verification and package inspection. GitHub Actions passed the debug build and unit tests, including phone, tablet and window renders on API 35.

## Licence

[MIT](LICENSE) © intensivefootcream. Audio has [separate credits and licences](RECORDINGS.md).

<img src="docs/images/icon-128.png" alt="Tidelit sailboat" width="48">
