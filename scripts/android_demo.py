#!/usr/bin/env python3
"""Record a guided demo of Outbreak Command on a running Android emulator, for the screencast.

Installs the APK, turns on the touch indicators, records the screen with screenrecord while it plays
the game through the real UI (uiautomator, as android_smoke_test.py does), and writes the recording
and the moment each narration line starts to the output directory.

The demo keeps pace with the narration: before a new line starts, it waits until the previous one
has been spoken (durations.tsv, written by make_narration.py).

Usage:  python3 scripts/android_demo.py path-to-apk output-directory path-to-durations.tsv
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
TIME_LIMIT = 180  # seconds; the longest recording screenrecord allows
LEAD = 0.3  # the narration of a line starts this long after its caption appears
GAP = 0.5  # silence between two lines


class Recorder:
    def __init__(self, durations: dict[str, float]) -> None:
        self.durations = durations
        self.process: subprocess.Popen | None = None
        self.started = 0.0
        self.busy_until = 0.0
        self.lines: list[dict] = []

    def start(self) -> None:
        for size in SIZES:
            ui.adb("shell", "rm", "-f", RECORDING)
            self.process = subprocess.Popen(
                ["adb", "shell", "screenrecord", "--size", size, "--bit-rate", "8000000",
                 "--time-limit", str(TIME_LIMIT), RECORDING])
            self.started = time.time()
            time.sleep(2.0)
            if self.process.poll() is None:
                print(f"recording at {size}")
                return
            print(f"screenrecord could not record at {size}")
        raise RuntimeError("screenrecord could not start")

    def say(self, line_id: str) -> None:
        """Starts a narration line, once the previous one has been spoken."""
        self.finish()
        now = time.time()
        self.lines.append({"t": round(now - self.started, 2), "id": line_id})
        self.busy_until = now + LEAD + self.durations[line_id] + GAP
        print(f"line {line_id} at {now - self.started:.1f} s")

    def finish(self, extra: float = 0.0) -> None:
        """Waits until the current line has been spoken, plus [extra] seconds."""
        delay = self.busy_until + extra - time.time()
        if delay > 0:
            time.sleep(delay)

    def stop(self, output: Path) -> None:
        elapsed = time.time() - self.started
        subprocess.run(["adb", "shell", "pkill", "-INT", "screenrecord"], check=False)
        if self.process is not None:
            self.process.wait(timeout=60)
        time.sleep(2.0)
        subprocess.run(["adb", "pull", RECORDING, str(output / "android.mp4")], check=True)
        (output / "android-captions.json").write_text(json.dumps(self.lines, indent=1))
        if elapsed > TIME_LIMIT - 2:
            raise RuntimeError(f"the demo took {elapsed:.0f} s, longer than screenrecord can record")
        print(f"recorded {elapsed:.0f} s")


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


def read_durations(path: Path) -> dict[str, float]:
    rows = (line.split("\t") for line in path.read_text().splitlines() if line.strip())
    return {line_id: float(seconds) for line_id, seconds in rows}


def main() -> int:
    apk = Path(sys.argv[1])
    output = Path(sys.argv[2])
    durations = read_durations(Path(sys.argv[3]))
    output.mkdir(parents=True, exist_ok=True)

    ui.disable_launchers()
    ui.adb("install", "-r", str(apk))
    ui.adb("shell", "settings", "put", "system", "show_touches", "1")
    ui.adb("logcat", "-c")
    ui.adb("shell", "am", "start", "-W", "-n", ui.ACTIVITY)
    ui.wait_for("How to play")
    hold(2.0)

    recorder = Recorder(durations)
    recorder.start()

    # The briefing, on the "How to play" screen.
    recorder.say("a1")
    recorder.finish()

    # Week 0: the map.
    tap_text("Start the outbreak")
    ui.wait_for("Week 0 of 20")
    recorder.say("a2")
    recorder.finish()

    # The week's decisions.
    recorder.say("a3")
    slow_swipe(1000)
    ui.scroll_to("Advance one week")
    recorder.finish()

    # Three weeks with the defaults.
    recorder.say("a4")
    for week in (1, 2, 3):
        advance(week)
        hold(1.0)
    recorder.finish()

    # Back to the map and the week's numbers.
    scroll_up_to("Week 3 of 20")
    slow_swipe(-1100)
    recorder.say("a5")
    recorder.finish(extra=1.0)

    # A 3 km ring, limited by the weekly capacity.
    recorder.say("a6")
    tap_text("3 km")
    hold(1.0)
    for week in (4, 5):
        advance(week)
        hold(1.0)
    scroll_up_to("Week 5 of 20")
    slow_swipe(-1100)
    recorder.finish(extra=2.0)

    # The debrief: what was hidden.
    tap_text("Stop here and see the debrief")
    ui.wait_for("Debrief - outbreak seed", exact=False)
    recorder.say("a7")
    recorder.finish(extra=1.0)

    # The comparison of strategies.
    scroll_to_top_of_screen("Strategies compared on this outbreak")
    recorder.say("a8")
    recorder.finish(extra=3.0)

    recorder.stop(output)
    crash = ui.adb("logcat", "-d", "-b", "crash")
    if ui.PACKAGE in crash:
        raise RuntimeError(f"the app logged a crash\n{crash[-6000:]}")
    print("Android demo recorded")
    return 0


if __name__ == "__main__":
    sys.exit(main())
