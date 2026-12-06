#!/usr/bin/env python3
"""Assemble the Outbreak Command screencast from the two recordings and their captions.

Input directory (the artifacts of the screencast workflow):
  android.mp4, android-captions.json          from scripts/android_demo.py
  desktop.mp4, desktop-captions.tsv,
  desktop-recording-start.txt                 from DesktopDemo and the workflow's ffmpeg

Output: outbreak-command-screencast.mp4 (1920x1080, 30 fps, H.264) and a few still frames
for checking it, in the output directory.

Usage:  python3 scripts/make_screencast.py input-directory output-directory
"""

from __future__ import annotations

import json
import os
import subprocess
import sys
from pathlib import Path

WIDTH, HEIGHT, FPS = 1920, 1080, 30
BACKGROUND = "0xEDEFEC"
FRAME = "0x202124"
TEAL = "0x0E5C5A"
FONT = "DejaVu Sans"
ENCODE = ["-c:v", "libx264", "-preset", "veryfast", "-crf", "20", "-pix_fmt", "yuv420p", "-r", str(FPS)]


def ass_colour(rgb: str) -> str:
    """ASS colours are &HAABBGGRR."""
    rgb = rgb.removeprefix("0x")
    return f"&H00{rgb[4:6]}{rgb[2:4]}{rgb[0:2]}".upper()


def ass_time(seconds: float) -> str:
    seconds = max(0.0, seconds)
    hours, rest = divmod(seconds, 3600)
    minutes, rest = divmod(rest, 60)
    return f"{int(hours)}:{int(minutes):02d}:{rest:05.2f}"


def write_ass(path: Path, styles: dict[str, str], events: list[tuple[float, float, str, str]]) -> None:
    lines = [
        "[Script Info]", "ScriptType: v4.00+", f"PlayResX: {WIDTH}", f"PlayResY: {HEIGHT}",
        "WrapStyle: 0", "ScaledBorderAndShadow: yes", "",
        "[V4+ Styles]",
        "Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, "
        "Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, "
        "Shadow, Alignment, MarginL, MarginR, MarginV, Encoding",
    ]
    lines += [f"Style: {name},{definition}" for name, definition in styles.items()]
    lines += ["", "[Events]", "Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text"]
    for start, end, style, text in events:
        lines.append(f"Dialogue: 0,{ass_time(start)},{ass_time(end)},{style},,0,0,0,,{text}")
    path.write_text("\n".join(lines) + "\n", encoding="utf-8")


def style(size: int, colour: str, alignment: int, margin_l: int, margin_r: int, margin_v: int, bold: bool = False) -> str:
    return (f"{FONT},{size},{ass_colour(colour)},&H000000FF,&H00FFFFFF,&H00000000,{-1 if bold else 0},0,0,0,"
            f"100,100,0,0,1,0,0,{alignment},{margin_l},{margin_r},{margin_v},1")


def run(*args: str) -> None:
    print("ffmpeg", " ".join(args[:6]), "...")
    subprocess.run(["ffmpeg", "-y", "-nostdin", "-loglevel", "error", *args], check=True)


def duration(path: Path) -> float:
    out = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(path)],
                         check=True, capture_output=True, text=True).stdout
    return float(out.strip())


def timeline(captions: list[tuple[float, str]], start: float, end: float, style_name: str) -> list:
    """Each caption stays on screen until the next one; times are relative to [start]."""
    events = []
    for index, (moment, text) in enumerate(captions):
        until = captions[index + 1][0] if index + 1 < len(captions) else end
        events.append((moment - start, until - start, style_name, text))
    return events


def card(work: Path, name: str, seconds: float, events: list, styles: dict[str, str]) -> Path:
    ass = work / f"{name}.ass"
    write_ass(ass, styles, events)
    out = work / f"{name}.mp4"
    run("-f", "lavfi", "-i", f"color=c={TEAL}:s={WIDTH}x{HEIGHT}:r={FPS}:d={seconds}",
        "-vf", f"subtitles={ass.name}", *ENCODE, out.name)
    return out


def main() -> int:
    source = Path(sys.argv[1]).resolve()
    output = Path(sys.argv[2]).resolve()
    output.mkdir(parents=True, exist_ok=True)
    work = output / "work"
    work.mkdir(exist_ok=True)
    os.chdir(work)  # the subtitles filter is given plain file names

    white, light = "0xFFFFFF", "0xCDE7E3"
    card_styles = {
        "Title": style(112, white, 5, 80, 80, 0, bold=True),
        "Line": style(50, white, 5, 80, 80, 0),
        "Small": style(36, light, 5, 80, 80, 0),
        "Link": style(48, white, 5, 80, 80, 0, bold=True),
    }

    def centred(y: int, style_name: str, text: str, seconds: float) -> tuple:
        return (0.0, seconds, style_name, f"{{\\an5\\pos(960,{y})}}{text}")

    title = card(work, "title", 7.0, [
        centred(360, "Title", "Outbreak Command", 7.0),
        centred(500, "Line", "An avian-influenza outbreak-response simulator", 7.0),
        centred(600, "Small", "Kotlin Multiplatform · Compose Multiplatform · Android and desktop from one codebase", 7.0),
        centred(680, "Small", "Model: Boender et al., PLoS Computational Biology 2007", 7.0),
        centred(800, "Small", "Kotlin Multiplatform Contest 2026–27", 7.0),
    ], card_styles)

    # Android: the phone recording on the left, captions on the right.
    android_video = source / "android.mp4"
    android_captions = [(c["t"], c["text"]) for c in json.loads((source / "android-captions.json").read_text())]
    a_start = max(0.0, android_captions[0][0] - 0.8)
    a_end = duration(android_video)
    android_ass = work / "android.ass"
    write_ass(android_ass, {
        "Label": style(30, TEAL, 7, 760, 100, 170, bold=True),
        "Caption": style(50, "0x262626", 4, 760, 110, 0),
    }, [(0.0, a_end - a_start, "Label", "ANDROID  ·  the release APK on an Android 15 emulator")]
        + timeline(android_captions, a_start, a_end, "Caption"))
    android = work / "android-part.mp4"
    run("-ss", f"{a_start:.2f}", "-i", str(android_video),
        "-f", "lavfi", "-i", f"color=c={BACKGROUND}:s={WIDTH}x{HEIGHT}:r={FPS}",
        "-filter_complex",
        f"[0:v]fps={FPS},scale=468:1040:flags=lanczos,pad=484:1056:8:8:color={FRAME}[phone];"
        f"[1:v][phone]overlay=150:12:shortest=1,subtitles={android_ass.name}[v]",
        "-map", "[v]", *ENCODE, android.name)

    # Desktop: the window recording on top, captions underneath.
    desktop_video = source / "desktop.mp4"
    recording_start = int((source / "desktop-recording-start.txt").read_text().strip()) / 1000.0
    desktop_captions = []
    for line in (source / "desktop-captions.tsv").read_text(encoding="utf-8").splitlines():
        if line.strip():
            millis, text = line.split("\t", 1)
            desktop_captions.append((int(millis) / 1000.0 - recording_start, text))
    d_start = max(0.0, desktop_captions[0][0] - 1.0)
    d_end = min(duration(desktop_video), desktop_captions[-1][0] + 16.0)
    desktop_ass = work / "desktop.ass"
    write_ass(desktop_ass, {
        "Label": style(26, TEAL, 1, 40, 40, 44, bold=True),
        "Caption": style(38, "0x262626", 2, 330, 330, 34),
    }, [(0.0, d_end - d_start, "Label", "DESKTOP  ·  JVM")]
        + timeline(desktop_captions, d_start, d_end, "Caption"))
    desktop = work / "desktop-part.mp4"
    run("-ss", f"{d_start:.2f}", "-t", f"{d_end - d_start:.2f}", "-i", str(desktop_video),
        "-f", "lavfi", "-i", f"color=c={BACKGROUND}:s={WIDTH}x{HEIGHT}:r={FPS}",
        "-filter_complex",
        f"[0:v]fps={FPS},scale=1380:912:flags=lanczos,pad=1388:920:4:4:color={FRAME}[window];"
        f"[1:v][window]overlay=266:8:shortest=1,subtitles={desktop_ass.name}[v]",
        "-map", "[v]", *ENCODE, desktop.name)

    closing = card(work, "closing", 13.0, [
        centred(250, "Title", "One codebase, two platforms", 13.0),
        centred(400, "Line", "98% of the application code is in commonMain: 1,551 of 1,582 lines.", 13.0),
        centred(470, "Small", "Model, simulation, game state and the whole Compose UI are shared;", 13.0),
        centred(520, "Small", "the Android and desktop entry points are 16 and 15 lines.", 13.0),
        centred(600, "Small", "40 shared tests pin the model to the paper; CI plays the game on an Android emulator.", 13.0),
        centred(720, "Link", "github.com/AdrianCocian/outbreak-command", 13.0),
        centred(820, "Small", "A teaching simulation on an invented map, not a forecasting tool.", 13.0),
    ], card_styles)

    parts = work / "parts.txt"
    parts.write_text("".join(f"file '{p.name}'\n" for p in (title, android, desktop, closing)))
    final = output / "outbreak-command-screencast.mp4"
    run("-f", "concat", "-safe", "0", "-i", parts.name, *ENCODE, "-movflags", "+faststart", str(final))

    total = duration(final)
    print(f"screencast: {total:.1f} s")
    for index, moment in enumerate(range(3, int(total), 12)):
        run("-ss", str(moment), "-i", str(final), "-frames:v", "1", str(output / f"frame-{index:02d}-{moment:03d}s.png"))
    (output / "summary.txt").write_text(
        f"duration_seconds={total:.1f}\nandroid_seconds={duration(android):.1f}\ndesktop_seconds={duration(desktop):.1f}\n")
    return 0


if __name__ == "__main__":
    sys.exit(main())
