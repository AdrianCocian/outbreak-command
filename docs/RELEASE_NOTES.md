Outbreak Command is an avian-influenza outbreak-response simulator for Android and desktop, built with Kotlin Multiplatform and Compose Multiplatform. See the [README](https://github.com/AdrianCocian/outbreak-command#readme) for what it does and how to play.

## Which file do I need?

| You have | Download | How to start it |
|---|---|---|
| An Android phone or tablet (Android 7.0 or newer) | `OutbreakCommand-…-android.apk` | Open the file on the device and allow the installation. It is a debug build signed with a test key, so Android asks for confirmation. |
| Windows 10 or 11 | `OutbreakCommand-…-windows-x64.zip` | Unzip it and run `OutbreakCommand.exe` in the unzipped folder. Java is included. |
| Windows, with Java 17 or newer installed | `OutbreakCommand-windows-x64-….jar` | `java -jar` followed by the file name. |
| Linux (x64), with Java 17 or newer | `OutbreakCommand-linux-x64-….jar` | `java -jar` followed by the file name. |
| macOS (Apple silicon), with Java 17 or newer | `OutbreakCommand-macos-arm64-….jar` | `java -jar` followed by the file name. |

The program files are built by the `Release` workflow of this repository from the tagged source.

## Changes

1.0.1: the debrief text uses the singular where it should ("over 1 week", not "over 1 weeks"). The simulation and its numbers are unchanged.

## Screencast

`outbreak-command-screencast.mp4` is a 4-minute narrated screencast. It was recorded by the `Screencast` workflow on the `screencast` branch, which plays this release's APK on an Android 15 emulator and the same app on desktop in a virtual display. The narration is a synthetic voice (Kokoro text-to-speech).
