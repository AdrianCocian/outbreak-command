# Outbreak Command

[![CI](https://github.com/AdrianCocian/outbreak-command/actions/workflows/ci.yml/badge.svg)](https://github.com/AdrianCocian/outbreak-command/actions/workflows/ci.yml)

**An avian-influenza outbreak-response simulator for Android and desktop, built with Kotlin Multiplatform and Compose Multiplatform. 98% of the application code is shared.**

You are the county veterinarian. Highly pathogenic avian influenza has just been confirmed on a poultry farm in the densest poultry area of your county. Every turn is one week. You decide what to cull — detected farms, pre-emptive rings of 1, 3 or 5 km — within the weekly culling capacity you have. You cannot see which farms are already infected. At the end, the debrief reveals everything and replays five fixed strategies on *exactly the same outbreak* (same seed, same random draws), so you can see what your decisions cost.

The transmission model is the farm-level spatial model that Boender et al. fitted to the 2003 H7N7 epidemic in the Netherlands (*PLoS Computational Biology*, 2007, open access). The risk map in the game is that paper's method — the local reproduction number of every farm — applied to the game's county. What the paper does not provide, such as how late the outbreak is recognised or how many farms a week your teams can cull, is an explicit, labelled assumption.

It is a teaching simulation on an invented map, not a forecasting tool.

<p align="center">
  <img src="docs/screenshots/desktop-game.png" alt="Desktop: week 5 of the default outbreak with a 3 km culling ring; map on the left, weekly decisions on the right" width="820">
</p>
<p align="center">
  <img src="docs/screenshots/android-game.png" alt="Android: week 3, detected farms in red and culled farms in black" width="250">
  <img src="docs/screenshots/android-risk-map.png" alt="Android: the risk map, with the 328 high-risk farms in purple" width="250">
  <img src="docs/screenshots/android-debrief.png" alt="Android: the debrief, with hidden infections revealed" width="250">
</p>
<p align="center">
  <img src="docs/screenshots/desktop-debrief.png" alt="Desktop: the debrief, with the revealed map, the week-by-week chart and the comparison of strategies" width="820">
</p>

The desktop images are rendered off-screen by `ScreenshotGenerator`; the Android images are screenshots taken on the Android 15 emulator in CI while a script plays the game. On both platforms the same seed gives the same outbreak: after three weeks of the default game, Android and desktop both show 23 farms detected and 10 culled.

> Submitted to the Kotlin Multiplatform Contest 2026–27. Created for the contest, during the contest period. The contest essay is in [ESSAY.md](ESSAY.md). Licence: MIT.
>
> Screencast (4 minutes): [watch it on YouTube](https://youtu.be/Jq1OhG2pbPw), or download [outbreak-command-screencast.mp4](https://github.com/AdrianCocian/outbreak-command/releases/download/v1.0.1/outbreak-command-screencast.mp4) (9 MB) from the latest release. It was recorded automatically on an Android 15 emulator and on desktop; the narration is a synthetic voice.

## Download and run

Ready-made files are attached to the [latest release](https://github.com/AdrianCocian/outbreak-command/releases/latest):

| You have | Download | How to start it |
|---|---|---|
| An Android phone or tablet (Android 7.0 or newer) | `OutbreakCommand-…-android.apk` | Open the file on the device and allow the installation. It is a debug build signed with a test key, so Android asks for confirmation. |
| Windows 10 or 11 | `OutbreakCommand-…-windows-x64.zip` | Unzip it and run `OutbreakCommand.exe` in the unzipped folder. Java is included. |
| Windows, Linux (x64) or macOS (Apple silicon) with Java 17 or newer | the `.jar` for your system | `java -jar` followed by the file name. |

## Build from source

Both targets build from the same source tree. You need JDK 17 or newer; the Gradle wrapper downloads everything else. On Windows, type `gradlew.bat` instead of `./gradlew`.

### Desktop (Windows, macOS, Linux)

```bash
./gradlew :composeApp:run
```

To build a runnable jar for your system: `./gradlew :composeApp:packageUberJarForCurrentOS` (output in `composeApp/build/compose/jars/`). To build an app folder with its own Java runtime: `./gradlew :composeApp:createDistributable` (output in `composeApp/build/compose/binaries/main/app/`).

### Android

You need the Android SDK (API 36) as well, most easily through Android Studio, and a device or emulator with Android 7.0 (API 24) or newer.

```bash
./gradlew :composeApp:installDebug
```

Or build the APK only with `./gradlew :composeApp:assembleDebug` (output in `composeApp/build/outputs/apk/debug/`). In Android Studio or IntelliJ IDEA: open the project folder, wait for the Gradle sync, choose the `composeApp` run configuration and press Run.

### Tests and checks

```bash
./gradlew :composeApp:desktopTest     # 40 shared tests: kernel, county, simulator, policy, risk map, debrief text
./gradlew ktlintCheck                 # Kotlin coding conventions (ktlint, IntelliJ IDEA code style)
```

The CI workflow runs both on every push, builds the Android APK and the desktop app on Linux and Windows, renders every screen off-screen, and installs the APK on an Android 15 emulator where a script plays three weeks through the real UI. After a release, the Verify release workflow downloads the published files and starts each one: the APK on Android 7.0 and Android 15 emulators, where the same script plays three weeks; the unzipped Windows app; and the Windows, Linux and macOS jars with Java 17.

## Try the key features in three minutes

1. The app opens on **How to play**. Press **Start the outbreak**.
2. Week 0: the map shows the poultry-dense area (shaded disc), one red farm that has been detected and hundreds of grey ones. Two of the grey farms are already infected; you cannot tell which.
3. Switch on the **risk map**. Purple farms have a local reproduction number above 1: once infected, each is expected to infect more than one other farm. Select a **1 km** ring and most of them stay purple; select **3 km** and none does. Set the ring back to **None** and switch the risk map off.
4. With the defaults (cull detected farms, no ring, 50 farms per week) press **Advance one week** a few times and watch the detections-per-week chart grow.
5. Select the **3 km ring** and advance again. "Culled last week" stops at your capacity: the ring is culled nearest-first and finished in later weeks.
6. Press **Stop here and see the debrief**. The map now reveals latent (amber) and undetected infectious (orange) farms, and the table compares your game with five fixed strategies on the same outbreak, on two measures: farms infected and farms lost.
7. Press **Replay this outbreak**, choose **No limit** and a **5 km ring**: the paper's best case, over in one week at the cost of 289 farms.
8. Try **Late recognition** or **New outbreak** for a different epidemic.

## What is shared, and how

| Layer | Source set | Shared? |
|---|---|---|
| Model: farms, county generator, distance matrix | `commonMain/model` | yes |
| Simulation: kernel, daily step, culling, risk map, comparison runs, debrief text | `commonMain/sim` | yes |
| Game state (Compose `mutableStateOf`) | `commonMain/game` | yes |
| UI: map and chart (Compose `Canvas`), screens, navigation (Material 3) | `commonMain/ui` | yes |
| Tests (`kotlin.test`) | `commonTest` | yes |
| Android `MainActivity` | `androidMain` | 16 lines |
| Desktop `main` | `desktopMain` | 15 lines |

Measured with `python scripts/shared_code_share.py` (non-blank, non-comment Kotlin lines): **98.0% of the application code is in `commonMain`** (1,555 of 1,586 lines).

No `expect`/`actual` declarations were needed. The game needs no GPS, camera, files or network, so the shared Compose `Canvas` draws the map and the chart on every platform, and `kotlin.random.Random(seed)` gives the same sequence everywhere.

Design choices worth noting:

- **Common random numbers.** One uniform draw per (day, farm) is generated from the seed before play starts. Every strategy in the debrief is replayed against the same draws, so differences come from decisions, not luck.
- **Fog of war.** The player sees detected, culled and died-out farms only; latent and infectious farms are drawn as healthy until the debrief. The risk map is computed from what the player can see, so it reveals nothing either.
- **Immutable state.** `EpidemicState` is an immutable snapshot; the simulator returns a new one for each day. The controller holds it as Compose state, so every screen follows.
- **Tests that pin the documentation.** The shared tests pin the kernel to the values in the paper, the timeline (latent for 2 days, detected on day 6), the capacity limits, determinism, and every number quoted for the default outbreak in this README and in `docs/SCIENCE.md`.
- **The UI is exercised in CI.** `ScreenshotGenerator` renders every screen at desktop and phone sizes with `ImageComposeScene`, and `scripts/android_smoke_test.py` drives the installed app on an emulator through the accessibility tree.

## The science in one paragraph

Each day, every uninfected farm receives a force of infection equal to the sum over infectious farms of the kernel h(r) = h0 / (1 + (r/r0)^α), and is infected with probability 1 − exp(−force). Boender et al. (2007) estimated this kernel from the 2003 Dutch epidemic (5,360 farms, 241 infected): about 2.1 × 10⁻³ per day next to an infected farm and 1.6 × 10⁻³ at 1 km, falling to an infection probability of about 4.6 × 10⁻⁴ at 10 km over a 7.5-day infectious period. Farms are assumed infected 6 days before mortality rises, latent for 2 days and infectious until culled (mean 7.47 days). The paper finds a critical farm density of 2.9 farms/km², with about 3.8 in the high-risk area and 0.5 elsewhere, and that in the best case 1 km rings leave most high-risk farms high-risk, 3 km rings leave more than 100, and 5 km rings work but mean culling more than 300 farms per infected farm. The game's county reproduces the two densities (400 farms in a 5.7 km disc, 150 scattered). Details, the list of assumptions and the points where the game's county differs from the Dutch data are in [docs/SCIENCE.md](docs/SCIENCE.md) and on the in-app **Science** screen.

Reference: Boender GJ, Hagenaars TJ, Bouma A, Nodelijk G, Elbers ARW, de Jong MCM, van Boven M. Risk maps for the spread of highly pathogenic avian influenza in poultry. *PLoS Comput Biol* 2007;3(4):e71. https://doi.org/10.1371/journal.pcbi.0030071

## Project layout

```
composeApp/src/commonMain/kotlin/com/dragule/outbreakcommand/
  model/   Farm, FarmStatus, County (generator, distance matrix)
  sim/     Kernel, SimParams, Policy, EpidemicState, RandomField, Simulator, Scenario, RiskMap, Runs, Interpretation
  game/    GameController (Compose state), Difficulty, Debrief
  ui/      App (navigation), GameScreen, DebriefScreen, InfoScreens, CountyCanvas, WeeklyCurve, Texts,
           OutbreakTheme, FarmColors, Dimensions
composeApp/src/commonTest/    KernelTest, CountyTest, SimulatorTest, PolicyTest, RiskMapTest, DefaultOutbreakTest, InterpretationTest
composeApp/src/androidMain/   MainActivity, AndroidManifest, launcher icon
composeApp/src/desktopMain/   Main
composeApp/src/desktopTest/   ScreenshotGenerator
ESSAY.md                      the contest essay
docs/                         SCIENCE.md, RELEASE_NOTES.md, screenshots
scripts/                      shared_code_share.py, android_smoke_test.py
.github/workflows/            ci.yml, release.yml, verify-release.yml
```

## AI assistance

This project was built with heavy AI assistance, and that should be plain. I am a veterinarian and a PhD student in veterinary public health, and my programming is mainly Python, for research. The idea came out of a conversation with Claude (Anthropic) about what someone in my field could build for this contest; of the ideas discussed, I chose the outbreak simulator built on the model of Boender et al. Claude, working in Claude Code, then wrote most of the Kotlin code, the tests and the build and CI configuration; its commits are marked as such in the Git history. The statements taken from Boender et al. (2007) were checked against the open-access full text, and everything that is not from the paper is labelled as an assumption in the app and in `docs/SCIENCE.md`.

## Acknowledgements

Boender and colleagues, for publishing the model, its estimates and the infection data of the 2003 epidemic open access.

## Licence

MIT — see [LICENSE](LICENSE).
