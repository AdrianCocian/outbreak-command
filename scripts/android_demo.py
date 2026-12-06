#!/usr/bin/env python3
"""Record a guided demo of Outbreak Command on a running Android emulator, for the screencast.

Installs the APK, turns on the touch indicators and a clean status bar, records the screen with
screenrecord while it plays the game through the real UI (uiautomator, as android_smoke_test.py
does), and writes the recording and the time of every caption to the output directory.

Usage:  python3 scripts/android_demo.py path-to-apk output-directory
"""

from __future__ import annotations

import json
import subprocess
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import android_smoke_test as ui  # noqa: E402  (shared adb and UI helpers)

RECORDING = "/sdcard/outbreak-demo.mp4"
SIZES = ("864x1920", "720x1600")  # 9:20 like the Pixel 6 screen, within the software encoder's limits


class Recorder:
    def __init__(self) -> None:
        self.process: subprocess.Popen | None = None
        self.started = 0.0
        self.captions: list[dict] = []

    def start(self) -> None:
        for size in SIZES:
            ui.adb("shell", "rm", "-f", RECORDING)
            self.process = subprocess.Popen(
                ["adb", "shell", "screenrecord", "--size", size, "--bit-rate", "8000000",
                 "--time-limit", "180", RECORDING])
            self.started = time.time()
            time.sleep(2.0)
            if self.process.poll() is None:
                print(f"recording at {size}")
                return
            print(f"screenrecord could not record at {size}")
        raise RuntimeError("screenrecord could not start")

    def stop(self, output: Path) -> None:
        subprocess.run(["adb", "shell", "pkill", "-INT", "screenrecord"], check=False)
        if self.process is not None:
            self.process.wait(timeout=60)
        time.sleep(2.0)
        subprocess.run(["adb", "pull", RECORDING, str(output / "android.mp4")], check=True)
        (output / "android-captions.json").write_text(json.dumps(self.captions, indent=1))

    def caption(self, text: str) -> None:
        self.captions.append({"t": round(time.time() - self.started, 2), "text": text})
        print(f"caption: {text}")


def hold(seconds: float) -> None:
    time.sleep(seconds)


def slow_swipe(distance: int) -> None:
    """Scrolls the content by about [distance] pixels; positive scrolls down the page."""
    width, height = ui.screen_size()
    x = width // 2
    middle = height // 2
    start, end = middle + distance // 2, middle - distance // 2
    ui.adb("shell", "input", "swipe", str(x), str(start), str(x), str(end), "1100")
    time.sleep(1.2)


def scroll_up_to(text: str) -> None:
    """Scrolls back up, slowly, until a node with [text] is on screen."""
    for _ in range(6):
        if ui.find(text) is not None:
            return
        slow_swipe(-700)
    ui.wait_for(text, seconds=5.0)


def scroll_to_top_of_screen(text: str) -> None:
    """Scrolls down until [text] is on screen, then slowly brings it near the top."""
    _, y = ui.centre(ui.scroll_to(text))
    _, height = ui.screen_size()
    distance = y - height // 6
    if distance > 100:
        slow_swipe(min(distance, height * 3 // 4))


def tap_text(text: str, exact: bool = True) -> None:
    ui.tap(ui.scroll_to(text, exact))


def advance(week: int) -> None:
    tap_text("Advance one week")
    ui.assert_alive()
    print(f"week {week} played")


def clean_status_bar() -> None:
    ui.adb("shell", "settings", "put", "global", "sysui_demo_allowed", "1")
    for extras in (
        ["-e", "command", "enter"],
        ["-e", "command", "clock", "-e", "hhmm", "1200"],
        ["-e", "command", "battery", "-e", "level", "100", "-e", "plugged", "false"],
        ["-e", "command", "network", "-e", "wifi", "show", "-e", "level", "4"],
        ["-e", "command", "notifications", "-e", "visible", "false"],
    ):
        ui.adb("shell", "am", "broadcast", "-a", "com.android.systemui.demo", *extras)


def main() -> int:
    apk = Path(sys.argv[1])
    output = Path(sys.argv[2])
    output.mkdir(parents=True, exist_ok=True)

    ui.disable_launchers()
    ui.adb("install", "-r", str(apk))
    ui.adb("shell", "settings", "put", "system", "show_touches", "1")
    clean_status_bar()
    ui.adb("logcat", "-c")
    ui.adb("shell", "am", "start", "-W", "-n", ui.ACTIVITY)
    ui.wait_for("How to play")
    hold(2.0)

    recorder = Recorder()
    recorder.start()
    recorder.caption("You are the county veterinarian. Highly pathogenic avian influenza has just been "
                     "confirmed on a poultry farm. Every turn is one week.")
    hold(7.0)

    tap_text("Start the outbreak")
    ui.wait_for("Week 0 of 20")
    recorder.caption("Week 0: one farm is confirmed (red). Two others are already infected, but they look "
                     "as healthy as every grey farm.")
    hold(9.0)

    recorder.caption("Each week you decide what to cull, within the number of farms your teams can cull "
                     "per week.")
    slow_swipe(1000)
    ui.scroll_to("Advance one week")
    hold(4.0)

    recorder.caption("Defaults: cull detected farms only, no ring, 50 farms per week. Each tap simulates "
                     "one week of farm-to-farm spread.")
    for week in (1, 2, 3):
        advance(week)
        hold(2.5)

    recorder.caption("After three weeks: 23 farms detected, 10 culled. The same seed gives the same numbers "
                     "on Android and desktop.")
    scroll_up_to("Week 3 of 20")
    slow_swipe(-1100)
    hold(7.0)

    recorder.caption("Now a 3 km pre-emptive ring. Culling stops at the weekly capacity of 50 farms; the "
                     "rest of the ring waits for later weeks.")
    tap_text("3 km")
    hold(1.5)
    for week in (4, 5):
        advance(week)
        hold(2.5)
    scroll_up_to("Week 5 of 20")
    hold(6.0)

    tap_text("Stop here and see the debrief")
    ui.wait_for("Debrief - outbreak seed", exact=False)
    recorder.caption("The debrief reveals what you could not see: latent farms (yellow) and infectious "
                     "farms that were never detected (orange).")
    hold(9.0)

    recorder.caption("Five fixed strategies are replayed on the same outbreak with the same random draws. "
                     "Fewest infections and fewest farms lost are different strategies.")
    scroll_to_top_of_screen("Strategies compared on this outbreak")
    hold(11.0)

    recorder.stop(output)
    crash = ui.adb("logcat", "-d", "-b", "crash")
    if ui.PACKAGE in crash:
        raise RuntimeError(f"the app logged a crash\n{crash[-6000:]}")
    print("Android demo recorded")
    return 0


if __name__ == "__main__":
    sys.exit(main())
