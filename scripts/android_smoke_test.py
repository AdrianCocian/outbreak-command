#!/usr/bin/env python3
"""Play a few weeks of Outbreak Command on a running Android emulator and save screenshots.

Used by the CI job "Android emulator". It installs the debug APK, starts the app and drives the
real UI through the accessibility tree (uiautomator), exactly as a player would tap it.
The script exits with a non-zero status if the app crashes or an expected text never appears.

Usage:  python3 scripts/android_smoke_test.py [path-to-apk] [output-directory]
"""

from __future__ import annotations

import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

PACKAGE = "com.dragule.outbreakcommand"
APP_NAME = "Outbreak Command"
ACTIVITY = f"{PACKAGE}/.MainActivity"
BOUNDS = re.compile(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]")
# Title of Android's "app isn't responding" dialog, in its different spellings across versions.
NOT_RESPONDING = re.compile(r"(isn't|isn’t|is not) responding")
# Home-screen apps of the emulator images used in CI. The app is started directly, so the home screen is
# not needed, and on a slow emulator it is the app that most often stops responding.
LAUNCHERS = ("com.google.android.apps.nexuslauncher", "com.android.launcher3")


def adb(*args: str, binary: bool = False) -> bytes | str:
    result = subprocess.run(["adb", *args], check=True, capture_output=True)
    return result.stdout if binary else result.stdout.decode("utf-8", errors="replace")


def ui_nodes() -> list[ET.Element]:
    """Returns the nodes of the current screen; retries while the UI is still settling."""
    last_error = ""
    for _ in range(10):
        try:
            report = adb("shell", "uiautomator", "dump", "/sdcard/window_dump.xml")
            if "dumped to" not in report:
                raise RuntimeError(report.strip())
            xml = adb("exec-out", "cat", "/sdcard/window_dump.xml", binary=True)
            return list(ET.fromstring(xml).iter("node"))
        except (subprocess.CalledProcessError, ET.ParseError, RuntimeError) as error:
            last_error = str(error)
            time.sleep(1.0)
    raise RuntimeError(f"could not read the UI hierarchy: {last_error}")


def centre(node: ET.Element) -> tuple[int, int]:
    left, top, right, bottom = map(int, BOUNDS.match(node.get("bounds", "")).groups())
    return (left + right) // 2, (top + bottom) // 2


def screen_size() -> tuple[int, int]:
    width, height = re.search(r"(\d+)x(\d+)", adb("shell", "wm", "size")).groups()
    return int(width), int(height)


def swipe(direction: str) -> None:
    """Scrolls the content up or down by about half a screen."""
    width, height = screen_size()
    x = width // 2
    if direction == "up":
        start, end = int(height * 0.70), int(height * 0.30)
    else:
        start, end = int(height * 0.35), int(height * 0.75)
    adb("shell", "input", "swipe", str(x), str(start), str(x), str(end), "400")
    time.sleep(1.0)


def dismiss_other_apps_not_responding(nodes: list[ET.Element]) -> bool:
    """Closes another app, such as the system launcher, when a slow emulator shows a "not responding"
    dialog for it. Returns True if it did. A dialog about this app is a failure, not noise."""
    titles = [node.get("text", "") for node in nodes if NOT_RESPONDING.search(node.get("text", ""))]
    if not titles:
        return False
    if any(APP_NAME in title for title in titles):
        raise RuntimeError(f"the app is not responding: {titles}")
    labels = ("Close app", "OK", "Wait")
    button = next((node for label in labels for node in nodes if node.get("text", "") == label), None)
    if button is None:
        return False
    print(f"answering {button.get('text')!r} to a dialog of another app: {titles[0]}")
    tap(button)
    return True


def disable_launchers() -> None:
    """Turns off the home-screen app, which the test does not use, so that it cannot stop responding."""
    for package in LAUNCHERS:
        result = subprocess.run(["adb", "shell", "pm", "disable-user", "--user", "0", package],
                                capture_output=True, text=True)
        print(f"{package}: {(result.stdout + result.stderr).strip() or 'not installed'}")


def screen_nodes() -> list[ET.Element]:
    """The nodes of the current screen, once any "not responding" dialog of another app is gone."""
    nodes = ui_nodes()
    for _ in range(3):
        if not dismiss_other_apps_not_responding(nodes):
            break
        nodes = ui_nodes()
    return nodes


def find(text: str, exact: bool = True) -> ET.Element | None:
    for node in screen_nodes():
        label = node.get("text", "")
        if (label == text) if exact else (text in label):
            return node
    return None


def wait_for(text: str, exact: bool = True, seconds: float = 30.0) -> ET.Element:
    deadline = time.time() + seconds
    while time.time() < deadline:
        node = find(text, exact)
        if node is not None:
            return node
        time.sleep(1.0)
    visible = sorted({node.get("text", "") for node in ui_nodes() if node.get("text")})
    raise RuntimeError(f"text {text!r} never appeared; texts on screen: {visible}")


def scroll_to(text: str, exact: bool = True) -> ET.Element:
    """Scrolls down until a node with [text] is on screen."""
    for _ in range(12):
        node = find(text, exact)
        if node is not None:
            return node
        swipe("up")
    raise RuntimeError(f"could not scroll to {text!r}")


def tap(node: ET.Element) -> None:
    x, y = centre(node)
    adb("shell", "input", "tap", str(x), str(y))
    time.sleep(1.5)


def assert_alive() -> None:
    try:
        adb("shell", "pidof", PACKAGE)
    except subprocess.CalledProcessError:
        crash = adb("logcat", "-d", "-b", "crash")
        raise RuntimeError(f"the app is not running any more\n{crash[-6000:]}") from None


def screenshot(directory: Path, name: str) -> None:
    assert_alive()
    (directory / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p", binary=True))
    print(f"saved {name}.png")


def main() -> int:
    apk = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("composeApp/build/outputs/apk/debug/composeApp-debug.apk")
    output = Path(sys.argv[2]) if len(sys.argv) > 2 else Path("composeApp/build/android-screens")
    output.mkdir(parents=True, exist_ok=True)

    disable_launchers()
    adb("install", "-r", str(apk))
    adb("logcat", "-c")
    adb("shell", "am", "start", "-W", "-n", ACTIVITY)

    wait_for("How to play")
    screenshot(output, "android-1-help")

    tap(wait_for("Start the outbreak"))
    wait_for("Week 0 of 20")
    screenshot(output, "android-2-game-start")

    for week in (1, 2, 3):
        tap(scroll_to("Advance one week"))
        assert_alive()
        swipe("down")
        swipe("down")
        wait_for(f"Week {week} of 20")
    screenshot(output, "android-3-game-week3")

    switches = [node for node in screen_nodes() if node.get("checkable") == "true"]
    if not switches:
        raise RuntimeError("the risk-map switch is not on screen")
    tap(switches[0])
    wait_for("have R > 1", exact=False)
    screenshot(output, "android-4-risk-map")

    tap(scroll_to("Stop here and see the debrief"))
    wait_for("Debrief - outbreak seed", exact=False)
    screenshot(output, "android-5-debrief")
    scroll_to("Strategies compared on this outbreak")
    screenshot(output, "android-6-debrief-table")

    crash = adb("logcat", "-d", "-b", "crash")
    if PACKAGE in crash:
        raise RuntimeError(f"the app logged a crash\n{crash[-6000:]}")
    print("Android smoke test passed")
    return 0


if __name__ == "__main__":
    sys.exit(main())
