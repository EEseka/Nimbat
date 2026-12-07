<h1><img src="art/nimbat_logo_foreground.svg" alt="" width="40" align="top">Nimbat</h1>

Sonar for your devices.

Your phone, laptop and browser sense each other, and your hand, with sound too high for most people to hear. They
measure the distance between them, pass notes, play hide and seek, follow your gestures and your breathing, with no
internet, no Bluetooth and no account. Bats and dolphins find their way like this; Nimbat does it with the speaker and
microphone every device already has.

It is one **Kotlin Multiplatform** codebase with the UI written once in **Compose Multiplatform**, running on **Android,
iOS, desktop (macOS, Windows, Linux) and the web**. All the sound processing is shared Kotlin with no dependencies,
which is why an iPhone, an Android phone, a computer and a browser tab understand each other: they run the same code.

| Platform            | Get it                                                                                                                                                                                                         |
|---------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| [Web](#web)         | [Open Nimbat in your browser](https://nimbat.esekaemmanuel017.workers.dev)                                                                                                                                     |
| [Android](#android) | [nimbat.apk](https://github.com/EEseka/Nimbat/releases/latest/download/nimbat.apk)                                                                                                                             |
| [macOS](#macos)     | [Apple silicon](https://github.com/EEseka/Nimbat/releases/latest/download/nimbat-1.0.0-mac-aarch64.zip) · [Intel](https://github.com/EEseka/Nimbat/releases/latest/download/nimbat-1.0.0-mac-amd64.zip)        |
| [Windows](#windows) | [.zip](https://github.com/EEseka/Nimbat/releases/latest/download/nimbat-1.0.0-windows-amd64.zip)                                                                                                               |
| [Linux](#linux)     | [.deb](https://github.com/EEseka/Nimbat/releases/latest/download/eseka-emmanuel-nimbat_1.0.0_amd64.deb) · [.tar.gz](https://github.com/EEseka/Nimbat/releases/latest/download/nimbat-1.0.0-linux-amd64.tar.gz) |
| [iOS](#ios)         | Build it in Xcode                                                                                                                                                                                              |

Tap a platform for its install steps. The essay for the Kotlin Multiplatform Contest is in [ESSAY.md](ESSAY.md).

[![Android](https://github.com/EEseka/Nimbat/actions/workflows/android.yml/badge.svg)](https://github.com/EEseka/Nimbat/actions/workflows/android.yml)
[![iOS](https://github.com/EEseka/Nimbat/actions/workflows/ios.yml/badge.svg)](https://github.com/EEseka/Nimbat/actions/workflows/ios.yml)
[![Desktop](https://github.com/EEseka/Nimbat/actions/workflows/desktop.yml/badge.svg)](https://github.com/EEseka/Nimbat/actions/workflows/desktop.yml)
[![Web](https://github.com/EEseka/Nimbat/actions/workflows/web.yml/badge.svg)](https://github.com/EEseka/Nimbat/actions/workflows/web.yml)
[![Release](https://github.com/EEseka/Nimbat/actions/workflows/release.yml/badge.svg)](https://github.com/EEseka/Nimbat/actions/workflows/release.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-A42BFF)](LICENSE)

---

## Screencast

[![Watch the Nimbat screencast on YouTube](https://img.youtube.com/vi/H_B3hxi8sio/hqdefault.jpg)](https://youtu.be/H_B3hxi8sio)

Nimbat's features on real devices, in under five minutes: [watch on YouTube](https://youtu.be/H_B3hxi8sio).

## What it does

Every sound is a vibration, and how fast it vibrates is its frequency, which we hear as pitch. It's measured in hertz
(Hz), vibrations per second; 1 kHz is 1,000 of them. People hear from about 20 Hz up to about 20 kHz when young, and the
top of that range drops with age, to around 15 kHz or lower for many adults.

Nimbat makes three kinds of sound: a **tone** holds one steady pitch, **notes** are short beeps at set pitches, and a
**chirp** slides quickly from a lower pitch to a higher one, like a bird's chirp. All of them sit between 17.5 and 19
kHz: high enough that most adults hear nothing, low enough that ordinary speakers and microphones still handle them.

Three tricks sit behind every feature:

- **Timing gives distance.** Sound travels about 343 metres a second, so the time it takes to arrive says how far it went.
- **Pitch shift gives movement.** An echo off something moving toward you comes back slightly higher, and lower when
  it moves away, the way a passing siren drops in pitch.
- **Patterns carry data.** A run of short notes at different pitches spells out bytes, like Morse code you can't hear.

**Just this device**

| Feature    | What it does                                                                                                                      |
|------------|-----------------------------------------------------------------------------------------------------------------------------------|
| **Wave**   | Move your hand toward or away from the device to control it, from the pitch shift of an echo. Three demos: Slides, a deck about Nimbat; Gallery, photos of animals that hear or make sounds beyond our range; and Bat Dash, a cave game where you steer a bat |
| **Guard**  | Notices anyone moving nearby. Alarm rings, and Silent only writes it in the log. On a computer, Curtain covers the screen once you walk away, and the desktop app can lock the computer too. Keeps your last 50 sessions                  |
| **Breathe**| Set the device down with its speaker toward your chest and see your breathing as a line, with breaths per minute. Keeps your last 50 measures. Not a medical device |

**With another device**

| Feature     | What it does                                                                                                                     |
|-------------|----------------------------------------------------------------------------------------------------------------------------------|
| **Join**    | The other device's door in: type the 4-digit code the first device shows, and you land in whatever it started                   |
| **How Far** | The live distance between two devices, good to about 10 cm, with a graph. Works within a few metres                               |
| **Find It** | Hide one device; it plays a tone you can't hear. The other hunts for it by how loud that tone is, from Cold to Very Hot, with optional beeps that speed up as you get warmer, and shows how long the hunt took |
| **Beam**    | Type or paste a note or a link, hold the devices close and tap Send. Either side can send, and the note pops up on the other device with its links ready to tap. Each note shows "Delivered", or "Didn't reach it" with Try Again. Short notes work best: the app shows how long each one takes to send      |

**Also**

| Tab          | What it does                                                                                                                  |
|--------------|-------------------------------------------------------------------------------------------------------------------------------|
| **Lab**      | A live spectrogram, a picture of every sound around you from 0 to 24 kHz with Nimbat's band marked. A Hearing Test that finds the highest pitch you can hear, from 8 to 20 kHz; not a medical test. And 8 short lessons on the physics behind it, from why you can't hear Nimbat to how it sends data |
| **Settings** | Rename the device, run the sound check, and set the room temperature (sound travels faster in warm air), the volume of every Nimbat sound and metric or imperial units. Pick a System, Light or Dark theme, turn on Lights Out for true black, and on phones, switch haptics on or off. Clear All Data starts Nimbat over |

The first launch walks through what Nimbat does, asks for the microphone, runs a sound check (the device plays its own
tone and chirps and listens for them) and names the device, so other devices know who they're talking to.

## Try it in ten minutes

Every feature, quickest first.

**Just this device**

1. Open [the web app](https://nimbat.esekaemmanuel017.workers.dev) or install any build below, allow the microphone and
   let the sound check finish. On a Mac, use Chrome or the Mac app: Safari there can't run Wave, Guard or Breathe.
2. **Lab › Spectrogram.** Tap **Play the Tone** and watch it light up Nimbat's band. Snap your fingers or whistle to see
   where everyday sounds sit.
3. **Lab › Hearing Test.** Find the highest pitch you can hear. If you stop below 17.5 kHz, like most adults, that's why
   you never hear Nimbat.
4. **Wave › Bat Dash.** Hold your hand over the screen. Lift it to fly over rocks, push down to duck under the ones
   hanging from the roof. On a computer, pull your hand back to fly up and push toward the screen to duck.
5. **Guard.** Start the alarm, step away and walk back past it.
6. **Breathe.** Set the device on a desk within arm's reach, speaker toward your chest (or sit facing your computer). Tap
   **Start**, keep still with your hands in your lap and breathe as usual. Your breathing shows as a line, and breaths per
   minute show up after about 20 seconds.

**With another device** (any mix of phones, computers and browser tabs)

7. On the first device, open **How Far**. It shows a 4-digit code.
8. On the second, tap **Join** and type the code. Both screens show the distance. Move one device away and watch it
   change.
9. Go back and try **Beam** and **Find It** the same way: open the feature on one device, Join from the other.

### Tips

- **Speakers matter more than anything.** Take earphones out (Nimbat warns you) and keep the volume up high.
- **Wave:** on a phone, move your whole hand over the screen. A laptop's bigger speakers pick up smaller movements, so a
  finger, a flick of the wrist or something you're holding works too, above the keyboard in front of the screen.
- **Breathe:** it follows your chest, not the air from your mouth. If you move, it loses you until you sit still again.
- **How Far:** point the devices' speakers roughly at each other. A wall right behind one device can add a bounce.
- **Beam:** hold the devices close and keep them there until the note lands.
- **Find It:** works best in a quiet room. Hide the device out of sight but keep its speaker uncovered: behind a chair
  or a curtain works, under a pillow or in a drawer it can't be heard. Walk slowly while you hunt.
- **A note on hearing:** most adults can't hear Nimbat, but some younger listeners can hear 19 kHz, and pets can. If it
  bothers anyone, turn the volume down in Settings.

## Install

Tried on real devices: Android phones, iPhones, an Apple silicon Mac and the web on phones and computers. The Intel
Mac, Windows and Linux builds come from the same code and CI, but haven't been tried on those machines yet.

### Web

Open [nimbat.esekaemmanuel017.workers.dev](https://nimbat.esekaemmanuel017.workers.dev). Nothing to install, though the
installed apps usually run a little smoother.

- Any recent browser works: Chrome or Edge 119, Firefox 120, Safari 18.2 or newer. Kotlin/Wasm needs WasmGC, which
  older versions lack, and Nimbat says so.
- On a Mac, use Chrome or the Mac app. Safari on a Mac can't reliably hear the tone it plays itself, so Wave, Guard and
  Breathe show "Not in Safari on Mac" there. Every other feature works in Safari.

### Android

1. On the phone, download [nimbat.apk](https://github.com/EEseka/Nimbat/releases/latest/download/nimbat.apk).
2. Open it. Android asks once to allow installs from your browser; allow it.

The browser or Google Play Protect may warn about an app from outside the Play Store. Choose to download or install
anyway.

Needs Android 7.0 or newer.

### macOS

The app is self-signed, not notarized by Apple, so the first time macOS needs you to allow it in System Settings.

1. Download the zip for your Mac:
   [Apple silicon](https://github.com/EEseka/Nimbat/releases/latest/download/nimbat-1.0.0-mac-aarch64.zip) or
   [Intel](https://github.com/EEseka/Nimbat/releases/latest/download/nimbat-1.0.0-mac-amd64.zip).
2. Unzip it and drag **Nimbat** into **Applications**.
3. Open it. macOS shows a **“Nimbat” Not Opened** message. Click **Done**.
4. Open **System Settings › Privacy & Security**, scroll to **Security** and click **Open Anyway** next to Nimbat. macOS
   asks for your Mac's login password to confirm.
5. Click **Open**. From then on, Nimbat opens like any other app.

### Windows

1. Download [nimbat-1.0.0-windows-amd64.zip](https://github.com/EEseka/Nimbat/releases/latest/download/nimbat-1.0.0-windows-amd64.zip)
   and unzip it.
2. Open **Nimbat** in the unzipped folder. The app is self-signed, so SmartScreen may warn about an unknown publisher:
   click **More info › Run anyway**.

### Linux

- Debian or Ubuntu: download
  [the .deb](https://github.com/EEseka/Nimbat/releases/latest/download/eseka-emmanuel-nimbat_1.0.0_amd64.deb) and run
  `sudo apt install ./eseka-emmanuel-nimbat_1.0.0_amd64.deb`.
- Anything else: download
  [the tarball](https://github.com/EEseka/Nimbat/releases/latest/download/nimbat-1.0.0-linux-amd64.tar.gz), extract it
  and run `bin/nimbat`.

### iOS

Nimbat isn't on the App Store or TestFlight, so there's nothing to download for iPhone. Instead, you build the app
yourself in Xcode on a Mac and install it on your iPhone.

1. Clone the repository (see [Running from source](#running-from-source)).
2. Open `iosApp/iosApp.xcodeproj` in Xcode.
3. Select the `iosApp` target, open **Signing & Capabilities** and pick your own team (a free Apple account works). If
   Xcode says the bundle identifier is taken, put your team ID after `TEAM_ID=` in
   `iosApp/Configuration/Config.xcconfig`; it's added to the bundle identifier.
4. Connect the iPhone to the Mac, select it in Xcode and press **Run**. The first build compiles the shared Kotlin, so it
   takes a few minutes.
5. If Xcode says Developer Mode is off, turn it on in **Settings › Privacy & Security › Developer Mode** on the iPhone
   (it restarts), then press **Run** again.
6. On the iPhone, trust your developer account in **Settings › General › VPN & Device Management**, then open Nimbat.

With a free Apple account, the app stops opening after 7 days; press **Run** again to renew it.

Use a real iPhone: the simulator borrows the Mac's speakers and microphone, so it doesn't behave like a phone. Needs
iOS 18.2 or newer.

## Running from source

Needs **JDK 21** and **Android Studio**. iOS also needs **macOS** and **Xcode**.

```bash
git clone https://github.com/EEseka/Nimbat.git && cd Nimbat

./gradlew :androidApp:installDebug                  # Android, on a connected phone
./gradlew :desktopApp:run                           # desktop
./gradlew :webApp:wasmJsBrowserDevelopmentRun       # web, opens in the browser
```

For iOS, follow the [iOS steps](#ios) above.

Nimbat makes no network calls, so there are no API keys or secrets to set up before building.

## Built with

| Technology                        | Used for                                                     |
|-----------------------------------|--------------------------------------------------------------|
| **Kotlin** 2.5                    | almost all the code, on all four platforms; Swift starts the iOS app and JavaScript runs the web database worker |
| **Compose Multiplatform** 1.13    | the UI, written once                                         |
| **Calf** 0.14                     | the iOS look on iPhone, with real UIKit bars and alerts; Material 3 on Android, desktop and web |
| **Koin** 4.2                      | dependency injection                                         |
| **Room** 3.0 and **SQLite**       | saved Breathe measures and the Guard log, on the web too (SQLite Wasm in a worker) |
| **DataStore**                     | settings, the Bat Dash best score, the last hearing test, and whether onboarding and the sound check are done |
| **Navigation Compose**            | type-safe navigation                                         |
| **Conveyor**                      | the macOS, Windows and Linux packages                        |
| **GitHub Actions**                | CI, and releases on a version tag                            |
| **Cloudflare Workers**            | hosting the web app                                          |

Also: Material 3 · Material 3 Adaptive · AndroidX Lifecycle · Compose Resources · kotlinx.coroutines ·
kotlinx.serialization · kotlinx-datetime · kotlinx.collections.immutable · Lucide icons · AndroidX SplashScreen · KSP ·
BuildKonfig · JNA · kotlin-test · kotlinx-coroutines-test · Turbine · AssertK

## Architecture

```mermaid
%%{init: {"theme": "base", "themeVariables": {"fontFamily": "-apple-system, BlinkMacSystemFont, Segoe UI, Helvetica, Arial, sans-serif", "fontSize": "15px", "primaryColor": "#EBD5FF", "primaryTextColor": "#1F2937", "primaryBorderColor": "#A42BFF", "lineColor": "#7C8798", "clusterBkg": "#FAF5FF", "clusterBorder": "#A42BFF", "titleColor": "#1F2937"}, "themeCSS": "foreignObject { overflow: visible; }", "flowchart": {"wrappingWidth": 260}}}%%
flowchart TB
    subgraph APPS ["Platform entry points"]
        direction LR
        ANDROID["<b>androidApp</b>"]
        IOS["<b>iosApp</b>"]
        DESKTOP["<b>desktopApp</b>"]
        WEB["<b>webApp</b>"]
    end

    SHARED["<b>shared</b><br/>the one app every platform runs"]

    subgraph FEATURES ["Feature modules"]
        direction TB
        ONB["onboarding"] ~~~ SHELL["main_shell"]
        HOME["home"] ~~~ SET["settings"]
        WAVE["wave"] ~~~ GUARD["guard"]
        BREATHE["breathe"] ~~~ JOIN["join"]
        HOWFAR["how_far"] ~~~ FIND["find_it"]
        BEAM["beam"] ~~~ LAB["lab"]
    end

    TESTING["<b>testing</b><br/>fakes and helpers,<br/>used only by tests"]
    CORE["<b>core</b><br/>everything features share,<br/>platform code via expect/actual"]
    SOUND["<b>sound</b><br/>all signal processing,<br/>pure Kotlin, no dependencies"]

    TESTING -.-> CORE
    TESTING -.-> SOUND
    ANDROID --> SHARED
    IOS --> SHARED
    DESKTOP --> SHARED
    WEB --> SHARED
    SHARED ==> FEATURES
    SHARED ==> CORE
    FEATURES ==> CORE
    FEATURES ==> SOUND
    CORE ==> SOUND

    classDef client fill:#FFE2BF,stroke:#D9822B,color:#1F2937,stroke-width:2px
    classDef app fill:#F8C8CB,stroke:#B85560,color:#1F2937,stroke-width:2px
    classDef unit fill:#EBD5FF,stroke:#A42BFF,color:#1F2937,stroke-width:2px
    classDef common fill:#B9DCF7,stroke:#3F86C2,color:#1F2937,stroke-width:2px
    classDef dsp fill:#C4EFC9,stroke:#3E9A5B,color:#1F2937,stroke-width:2px
    classDef test fill:#EEF0F3,stroke:#7C8798,color:#1F2937,stroke-width:1px,stroke-dasharray: 4 3
    class ANDROID,IOS,DESKTOP,WEB client
    class SHARED app
    class ONB,SHELL,HOME,SET,WAVE,GUARD,BREATHE,JOIN,HOWFAR,FIND,BEAM,LAB unit
    class CORE common
    class SOUND dsp
    class TESTING test
    style APPS fill:#FFF8F0,stroke:#D9822B,color:#1F2937
```

Every screen that holds state follows the same **MVI** shape: an immutable `State`, an `Action` for each thing the
user does, an `Event` for each one-off effect, a `Root` composable that wires the ViewModel and a composable that only
draws. A feature depends on another only to host its screens: `main_shell` hosts the Home, Lab and Settings tabs, and
`home` opens each feature from its card. Logic two features share always lives in `core` or `sound`. The desktop app
also uses `core` and `guard` directly, for the tray and Guard's curtain windows.

### How much is shared

| Where                                                        | Lines of code |
|--------------------------------------------------------------|--------------:|
| Common code (`commonMain` in every module)                   |        25,411 |
| Platform code (`androidMain`, `iosMain`, `jvmMain`, `wasmJsMain`) |   1,949 |
| App entry points (`androidApp`, `iosApp`, `desktopApp`, `webApp`) |     308 |
| **Shared**                                                   | **about 92%** |

Blank lines, comments and tests aren't counted. The tests add another 6,063 lines, including the `testing` module.

Platform code covers only what each system does its own way: playing and recording sound, the microphone
permission, spotting connected earphones, saving data, the device's name, telling a phone from a computer, haptics,
keeping the screen on, locking the computer, matching the system bars to the app's theme, drawing full-screen dialogs
under the bars, and ignoring the keyboard a Mac wrongly reports when the iPhone app runs on it. Everything that decides
what a sound means is common code.

### Modules

```
androidApp      Android entry point: the activity and the application class
iosApp          iOS entry point: the Xcode project and the Swift start-up code
desktopApp      desktop entry point: the window, the tray and Guard's curtain, packaged by Conveyor
webApp          web entry point: the page and its Kotlin/Wasm start
shared          the one app every platform runs: navigation, Koin setup, chosen theme, start screen
sound           all signal processing: FFT, tones and chirps, the modem with Reed–Solomon, pairing and
                note messages, ranging, gestures, movement, breathing, loudness, the spectrogram;
                pure Kotlin, no dependencies
core            everything features share: domain models and interfaces, the sensors, transports and
                storage behind them (DataStore, Room), one audio engine per platform, permissions,
                the design system
testing         fakes for the audio engine, storage and transports, plus test helpers; only used by tests

feature/
  onboarding    three intro pages, microphone permission, sound check, device name
  main_shell    the Home, Lab and Settings tabs
  home          the feature cards
  join          the guest's side: code entry and landing in the host's feature
  wave          Slides, Gallery and Bat Dash, all controlled with hand gestures
  guard         Alarm, Silent and Curtain modes, with a log of every movement it noticed
  breathe       a live breathing line and breaths per minute, with saved measures
  how_far       live distance and graph
  find_it       the warmer or colder hunt
  beam          notes by sound
  lab           spectrogram, Hearing Test, lessons
  settings      renaming the device, sound, appearance and haptics, plus About and Clear All Data
```

### Things worth a closer look

**One sound library, every platform.** The `sound` module is plain common Kotlin with no dependencies, not even
coroutines. Its FFT, modem, error correction, ranging, Doppler and breathing code compiles unchanged for Android, iOS,
the JVM and Wasm. That's what makes the devices compatible: a browser tab decodes an iPhone's notes because both run the
same decoder.

**Four audio engines behind one interface.** `NativeAudioEngine` is an `expect class` with one `actual` per platform:
`AudioRecord` and `AudioTrack` on Android, `AVAudioEngine` on iOS, `javax.sound` on desktop and the Web Audio API with an
`AudioWorklet` on the web. The sensors and transports above it only ask it to play, record or loop, so the code that
turns sound into gestures, distances and messages never knows which platform it runs on.

**Distance without synced clocks.** How Far uses two-way ranging from the BeepBeep paper. Each device records both its
own chirp and the other's, and each measures the time between the two on its own clock. Swapping those two numbers
cancels out every unknown: when each device started recording, how slow its audio stack is, and how far apart the
clocks are. What's left is twice the time sound took to cross the gap, and the speed of sound comes from the room
temperature in Settings.

**Data in a sound you can't hear.** Join, Beam and the feature handshakes send bytes as short notes between 17.5 and
19 kHz, behind a rising chirp that marks the start. Reed–Solomon error correction repairs bytes a noisy room damages,
and Beam waits for a reply to every message, with retries. Each note carries 4 bits in about 43 ms, so it moves about
11 bytes a second before error correction: plenty for a code, a name or a short message.

**Gestures from a single tone.** Wave plays a steady 19 kHz tone and watches its echo. A hand moving toward the device
pushes the echo tens of hertz higher, moving away pulls it lower, so the direction comes straight from which side of the
tone the energy appears. Guard listens the same way, for a whole person instead of a hand.

**Breathing from an echo.** Breathe watches the echo off your chest for tiny changes in its timing and loudness as it
rises and falls. When it can't find a steady rhythm, it says so instead of guessing.

**Native on iPhone and Android, adaptive everywhere.** On Android the controls are Material 3, Android's own design.
On iOS, the top bar, tab bar and dialogs are real UIKit, and the other controls take the iOS look, through Calf. Screens
also pick one of five layouts from the window size (mobile portrait, mobile landscape, tablet portrait, tablet
landscape and desktop) through Material 3 Adaptive, so the same code fits a phone, an iPad and a resized desktop
window.

## Testing

39 of the 42 test files live in `commonTest`, so the same tests run on the **JVM**, the **Android host**, the **iOS
simulator** and in a **browser** through Wasm. All 13 ViewModels have their own tests, and the `sound` module is tested
end to end: its signals are generated, run through the decoders and checked, with noise and echoes added.

The other three run on the JVM, because they read files: they replay about 21 minutes of real rooms, recorded on a
phone and a laptop and saved as CSV files in `sound/src/jvmTest/resources`: breathing, a busy room with voices, a
corridor. Each row is one reading of the tone's echo, so the detectors are checked against real rooms, not only clean
maths.

```bash
./gradlew jvmTest                   # every test on the JVM
./gradlew testAndroidHostTest       # Android host
./gradlew iosSimulatorArm64Test     # iOS simulator (macOS only)
./gradlew wasmJsTest                # in a headless browser
```

## CI and releases

| Workflow      | When it runs and what it does                                                                                  |
|---------------|----------------------------------------------------------------------------------------------------------------|
| `android.yml` | every push, and pull requests into `main`: tests on the Android host, then a debug APK |
| `ios.yml`     | pull requests into `main` (not every push, since a macOS runner is slow): tests on an iOS simulator, then the iOS app build |
| `desktop.yml` | every push, and pull requests into `main`: JVM tests, then the desktop build |
| `web.yml`     | every push, and pull requests into `main`: browser tests, then the web build |
| `release.yml` | a `v*` tag: JVM, Android and browser tests, the web app deployed to Cloudflare, a signed APK and the desktop packages for macOS, Windows and Linux on a GitHub Release |

## Credits

- **BeepBeep**, the two-way ranging behind How Far: Chunyi Peng, Guobin Shen, Yongguang Zhang, Yanlin Li and Kun Tan,
  [BeepBeep: A High Accuracy Acoustic Ranging System using COTS Mobile Devices](https://www.cs.purdue.edu/homes/chunyi/pubs/sensys106-beepbeep.pdf),
  ACM SenSys 2007.
- **Reed–Solomon**: [Reed–Solomon codes for coders](https://en.wikiversity.org/wiki/Reed%E2%80%93Solomon_codes_for_coders),
  Wikiversity, the reference for the error correction in `sound`.
- **Conveyor** by [Hydraulic](https://hydraulic.dev) packages the desktop apps, free for open source.
- **Safari workaround**: the Skiko loader fix in `webApp/webpack` is adapted from
  [White-Wind-LLC/table](https://github.com/White-Wind-LLC/table), Apache License 2.0.
- **Icons**: [Lucide](https://lucide.dev), ISC licence.
- **Fonts**: [Bricolage Grotesque](https://github.com/ateliertriay/bricolage), [Figtree](https://github.com/erikdkennedy/figtree)
  and [JetBrains Mono](https://github.com/JetBrains/JetBrainsMono), SIL Open Font License 1.1.

### Photos in the Wave Gallery

| Photo    | Author                                   | Licence                                                    | Source |
|----------|------------------------------------------|------------------------------------------------------------|--------|
| Bat      | Lennart Lennuk                           | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) | [Myotis daubentonii 2.jpg](https://commons.wikimedia.org/wiki/File:Myotis_daubentonii_2.jpg) |
| Dolphin  | Cloudette-90, cropped                    | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | [Tursiops Truncatus.JPG](https://commons.wikimedia.org/wiki/File:Tursiops_Truncatus.JPG) |
| Moth     | Mathias Krumbholz                        | [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/) | [Moth 01 (MK).jpg](https://commons.wikimedia.org/wiki/File:Moth_01_(MK).jpg) |
| Owl      | Andy Chilton                             | CC0                                                        | [Barn Owl, Manchester area (Unsplash).jpg](https://commons.wikimedia.org/wiki/File:Barn_Owl,_Manchester_area,_UK,_by_Andy_Chilton_2016-07-06_(Unsplash).jpg) |
| Cat      | Chinda Sam                               | CC0                                                        | [Brown-eyed cat (Unsplash).jpg](https://commons.wikimedia.org/wiki/File:Brown-eyed_cat_(Unsplash).jpg) |
| Elephant | Tobin Rogers                             | CC0                                                        | [Addo Elephant National Park (Unsplash).jpg](https://commons.wikimedia.org/wiki/File:Addo_Elephant_National_Park,_South_Africa_(Unsplash).jpg) |
| Dog      | Joe deSousa                              | CC0                                                        | [StockSnap](https://stocksnap.io/photo/dog-beagle-QCVILVK0U4) |

The owl, cat and elephant were shared on Unsplash as CC0 in 2016 and 2017 and are kept under CC0 on Wikimedia Commons.
The cropped dolphin is shared under CC BY-SA 4.0, like the original.

## Licence

The code is under the [MIT License](LICENSE). The photos above keep their own licences.
