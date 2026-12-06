#!/usr/bin/env python3
"""Assemble the Outbreak Command screencast: two recordings, captions, cards and the narration.

Input directory (the artifacts of the screencast workflow):
  android.mp4, android-captions.json          from scripts/android_demo.py
  desktop.mp4, desktop-captions.tsv,
  desktop-recording-start.txt                 from DesktopDemo and the workflow's ffmpeg
The captions and the narration come from screencast/script.json and screencast/narration/ in the
repository (see scripts/make_narration.py).

Output: outbreak-command-screencast.mp4 (1920x1080, 30 fps, H.264 with AAC sound), one still frame
per narration line for checking it, and timeline.tsv with the moment each line starts.

Usage:  python3 scripts/make_screencast.py input-directory output-directory
"""

from __future__ import annotations

import json
import os
import subprocess
import sys
import wave
from array import array
from pathlib import Path

REPOSITORY = Path(__file__).resolve().parent.parent
SCRIPT = REPOSITORY / "screencast" / "script.json"
NARRATION = REPOSITORY / "screencast" / "narration"

WIDTH, HEIGHT, FPS = 1920, 1080, 30
BACKGROUND = "0xEDEFEC"
FRAME = "0x202124"
TEAL = "0x0E5C5A"
WHITE, LIGHT, DARK = "0xFFFFFF", "0xCDE7E3", "0x262626"
FONT = "DejaVu Sans"
ENCODE = ["-c:v", "libx264", "-preset", "veryfast", "-crf", "20", "-pix_fmt", "yuv420p", "-r", str(FPS)]
LEAD = 0.3  # the narration of a line starts this long after its caption appears
FADE = 0.35  # each part fades in from and out to the background colour
RATE = 24000  # sample rate of the narration track
LONGEST = 300.0  # the contest suggests three to five minutes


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
    for start, end, style_name, text in events:
        lines.append(f"Dialogue: 0,{ass_time(start)},{ass_time(end)},{style_name},,0,0,0,,{text}")
    path.write_text("\n".join(lines) + "\n", encoding="utf-8")


def style(size: int, colour: str, alignment: int, margin_l: int, margin_r: int, margin_v: int,
          bold: bool = False) -> str:
    return (f"{FONT},{size},{ass_colour(colour)},&H000000FF,&H00FFFFFF,&H00000000,{-1 if bold else 0},0,0,0,"
            f"100,100,0,0,1,0,0,{alignment},{margin_l},{margin_r},{margin_v},1")


def run(*args: str) -> None:
    print("ffmpeg", " ".join(args[:6]), "...")
    subprocess.run(["ffmpeg", "-y", "-nostdin", "-loglevel", "error", *args], check=True)


def duration(path: Path) -> float:
    out = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(path)],
                         check=True, capture_output=True, text=True).stdout
    return float(out.strip())


def fades(seconds: float) -> str:
    return (f"fade=t=in:st=0:d={FADE}:c={BACKGROUND},"
            f"fade=t=out:st={seconds - FADE:.2f}:d={FADE}:c={BACKGROUND}")


def caption_events(lines: list[tuple[float, str]], captions: dict[str, str], start: float, end: float) -> list:
    """Each caption stays on screen until the next line starts; times are relative to [start]."""
    events = []
    for index, (moment, line_id) in enumerate(lines):
        until = lines[index + 1][0] if index + 1 < len(lines) else end
        events.append((moment - start, until - start, "Caption", captions[line_id]))
    return events


def card(name: str, seconds: float, events: list, styles: dict[str, str], boxes: list[str] = ()) -> Path:
    """A full-screen teal card with text, and optionally boxes drawn under the text."""
    ass = Path(f"{name}.ass")
    write_ass(ass, styles, events)
    out = Path(f"{name}.mp4")
    filters = [f"drawbox={box}" for box in boxes] + [f"subtitles={ass.name}", fades(seconds)]
    run("-f", "lavfi", "-i", f"color=c={TEAL}:s={WIDTH}x{HEIGHT}:r={FPS}:d={seconds:.2f}",
        "-vf", ",".join(filters), *ENCODE, out.name)
    return out


def text_at(x: int, y: int, style_name: str, text: str, seconds: float, anchor: int = 7) -> tuple:
    return (0.0, seconds, style_name, f"{{\\an{anchor}\\pos({x},{y})}}{text}")


class Track:
    """The narration track: each line's recording placed at the moment its caption appears."""

    def __init__(self, seconds: dict[str, float]) -> None:
        self.seconds = seconds
        self.placed: list[tuple[float, str]] = []

    def place(self, caption_start: float, line_id: str) -> None:
        self.placed.append((caption_start + LEAD, line_id))

    def write(self, path: Path, total: float) -> None:
        samples = array("h", bytes(2 * int(total * RATE)))
        previous_end, previous_id = 0.0, "start"
        for start, line_id in sorted(self.placed):
            if start < previous_end:
                raise RuntimeError(f"line {line_id} starts before {previous_id} has been spoken")
            wav = Path(f"{line_id}.wav")
            run("-i", str(NARRATION / f"{line_id}.flac"), "-ar", str(RATE), "-ac", "1", "-c:a", "pcm_s16le", wav.name)
            with wave.open(str(wav)) as handle:
                clip = array("h")
                clip.frombytes(handle.readframes(handle.getnframes()))
            first = int(start * RATE)
            if first + len(clip) > len(samples):
                raise RuntimeError(f"line {line_id} runs past the end of the video")
            samples[first:first + len(clip)] = clip
            previous_end, previous_id = start + len(clip) / RATE, line_id
        with wave.open(str(path), "wb") as handle:
            handle.setnchannels(1)
            handle.setsampwidth(2)
            handle.setframerate(RATE)
            handle.writeframes(samples.tobytes())


def architecture_card(seconds: float, styles: dict[str, str]) -> Path:
    """Which source set holds what, with the numbers quoted in the README."""
    soft, line = "white@0.10", "white@0.55"
    boxes = [
        f"x=120:y=200:w=1130:h=570:color={soft}:t=fill", f"x=120:y=200:w=1130:h=570:color={line}:t=3",
        f"x=1330:y=200:w=470:h=250:color={soft}:t=fill", f"x=1330:y=200:w=470:h=250:color={line}:t=3",
        f"x=1330:y=520:w=470:h=250:color={soft}:t=fill", f"x=1330:y=520:w=470:h=250:color={line}:t=3",
        f"x=1250:y=323:w=80:h=4:color={line}:t=fill", f"x=1250:y=643:w=80:h=4:color={line}:t=fill",
        f"x=120:y=810:w=1680:h=96:color={soft}:t=fill", f"x=120:y=810:w=1680:h=96:color={line}:t=3",
    ]
    rows = [
        ("model", "farms, county generator, distance matrix"),
        ("sim", "transmission kernel, daily step, culling, risk map, comparison runs"),
        ("game", "game state, held as Compose state"),
        ("ui", "screens, navigation, map and chart drawn on a Compose Canvas"),
    ]
    events = [
        text_at(960, 105, "Heading", "One codebase, two platforms", seconds, anchor=5),
        text_at(150, 218, "Name", "commonMain", seconds),
        text_at(150, 276, "Detail", "shared Kotlin: 98.0% of the application code (1,551 of 1,582 lines)", seconds),
        text_at(1360, 226, "Name", "androidMain", seconds),
        text_at(1360, 300, "Detail", "MainActivity", seconds),
        text_at(1360, 350, "Detail", "16 lines", seconds),
        text_at(1360, 546, "Name", "desktopMain", seconds),
        text_at(1360, 620, "Detail", "main()", seconds),
        text_at(1360, 670, "Detail", "15 lines", seconds),
        text_at(150, 836, "Name", "commonTest", seconds),
        text_at(450, 842, "Detail", "40 shared tests pin the model to the paper and to the documentation", seconds),
        text_at(960, 975, "Detail", "CI builds both targets, runs ktlint, and plays the game on an Android emulator",
                seconds, anchor=5),
    ]
    for index, (name, detail) in enumerate(rows):
        top = 340 + index * 104
        boxes.append(f"x=150:y={top}:w=1070:h=88:color=white@0.12:t=fill")
        events.append(text_at(175, top + 22, "Row", name, seconds))
        events.append(text_at(310, top + 26, "Detail", detail, seconds))
    return card("architecture", seconds, events, styles, boxes)


def main() -> int:
    source = Path(sys.argv[1]).resolve()
    output = Path(sys.argv[2]).resolve()
    output.mkdir(parents=True, exist_ok=True)
    work = output / "work"
    work.mkdir(exist_ok=True)
    os.chdir(work)  # the subtitles filter is given plain file names

    script = json.loads(SCRIPT.read_text(encoding="utf-8"))
    captions = {line["id"]: line["caption"] for line in script["lines"] if "caption" in line}
    rows = (row.split("\t") for row in (NARRATION / "durations.tsv").read_text().splitlines() if row.strip())
    seconds = {line_id: float(value) for line_id, value in rows}
    track = Track(seconds)
    timeline: list[tuple[float, str]] = []  # (start in the finished video, line id)
    clock = 0.0  # where the next part starts in the finished video

    card_styles = {
        "Title": style(112, WHITE, 5, 80, 80, 0, bold=True),
        "Heading": style(76, WHITE, 5, 80, 80, 0, bold=True),
        "Line": style(50, WHITE, 5, 80, 80, 0),
        "Small": style(36, LIGHT, 5, 80, 80, 0),
        "Link": style(48, WHITE, 5, 80, 80, 0, bold=True),
        "Name": style(40, WHITE, 7, 0, 0, 0, bold=True),
        "Row": style(34, WHITE, 7, 0, 0, 0, bold=True),
        "Detail": style(30, LIGHT, 7, 0, 0, 0),
    }

    def spoken_card(line_id: str, tail: float) -> float:
        timeline.append((clock, line_id))
        track.place(clock, line_id)
        return LEAD + seconds[line_id] + tail

    # Title card.
    length = spoken_card("title", tail=1.2)
    title = card("title", length, [
        text_at(960, 360, "Title", "Outbreak Command", length, anchor=5),
        text_at(960, 500, "Line", "An avian-influenza outbreak-response simulator", length, anchor=5),
        text_at(960, 600, "Small", "Kotlin Multiplatform · Compose Multiplatform · Android and desktop from one "
                "codebase", length, anchor=5),
        text_at(960, 680, "Small", "Model: Boender et al., PLoS Computational Biology 2007", length, anchor=5),
        text_at(960, 800, "Small", "Kotlin Multiplatform Contest 2026–27", length, anchor=5),
    ], card_styles)
    clock += length

    # Android: the phone recording on the left, captions on the right.
    android_video = source / "android.mp4"
    android_lines = [(row["t"], row["id"]) for row in json.loads((source / "android-captions.json").read_text())]
    a_start = max(0.0, android_lines[0][0] - 0.8)
    last_moment, last_id = android_lines[-1]
    a_end = last_moment + LEAD + seconds[last_id] + 1.5
    if duration(android_video) < last_moment - 5.0:
        raise RuntimeError("the Android recording stops long before its last narration line starts")
    android_ass = Path("android.ass")
    write_ass(android_ass, {
        "Label": style(30, TEAL, 7, 760, 100, 170, bold=True),
        "Caption": style(50, DARK, 4, 760, 110, 0),
    }, [(0.0, a_end - a_start, "Label", "ANDROID  ·  the release APK on an Android 15 emulator")]
        + caption_events(android_lines, captions, a_start, a_end))
    android = Path("android-part.mp4")
    # screenrecord stores no frames while the screen is still, so its file ends at the last change on
    # screen: the last frame is held (tpad) for as long as the narration needs.
    run("-ss", f"{a_start:.2f}", "-i", str(android_video),
        "-f", "lavfi", "-i", f"color=c={BACKGROUND}:s={WIDTH}x{HEIGHT}:r={FPS}",
        "-filter_complex",
        f"[0:v]fps={FPS},tpad=stop_mode=clone:stop_duration=60,scale=468:1040:flags=lanczos,"
        f"pad=484:1056:8:8:color={FRAME}[phone];"
        f"[1:v][phone]overlay=150:12:shortest=1,subtitles={android_ass.name},{fades(a_end - a_start)}[v]",
        "-map", "[v]", "-t", f"{a_end - a_start:.2f}", *ENCODE, android.name)
    for moment, line_id in android_lines:
        timeline.append((clock + moment - a_start, line_id))
        track.place(clock + moment - a_start, line_id)
    clock += duration(android)

    # Desktop: the window recording on top, captions underneath.
    desktop_video = source / "desktop.mp4"
    recording_start = int((source / "desktop-recording-start.txt").read_text().strip()) / 1000.0
    desktop_lines = []
    for row in (source / "desktop-captions.tsv").read_text(encoding="utf-8").splitlines():
        if row.strip():
            millis, line_id = row.split("\t", 1)
            desktop_lines.append((int(millis) / 1000.0 - recording_start, line_id))
    d_start = max(0.0, desktop_lines[0][0] - 1.0)
    last_moment, last_id = desktop_lines[-1]
    d_end = min(duration(desktop_video), last_moment + LEAD + seconds[last_id] + 2.0)
    if d_end < last_moment + LEAD + seconds[last_id]:
        raise RuntimeError("the desktop recording ends before its last narration line does")
    desktop_ass = Path("desktop.ass")
    write_ass(desktop_ass, {
        "Label": style(26, TEAL, 7, 40, 40, 40, bold=True),
        "Caption": style(36, DARK, 2, 150, 150, 34),
    }, [(0.0, d_end - d_start, "Label", "DESKTOP\\N(JVM)")]
        + caption_events(desktop_lines, captions, d_start, d_end))
    desktop = Path("desktop-part.mp4")
    run("-ss", f"{d_start:.2f}", "-t", f"{d_end - d_start:.2f}", "-i", str(desktop_video),
        "-f", "lavfi", "-i", f"color=c={BACKGROUND}:s={WIDTH}x{HEIGHT}:r={FPS}",
        "-filter_complex",
        f"[0:v]fps={FPS},scale=1380:912:flags=lanczos,pad=1388:920:4:4:color={FRAME}[window];"
        f"[1:v][window]overlay=266:8:shortest=1,subtitles={desktop_ass.name},{fades(d_end - d_start)}[v]",
        "-map", "[v]", *ENCODE, desktop.name)
    for moment, line_id in desktop_lines:
        timeline.append((clock + moment - d_start, line_id))
        track.place(clock + moment - d_start, line_id)
    clock += duration(desktop)

    # How it is built.
    length = spoken_card("arch", tail=1.5)
    architecture = architecture_card(length, card_styles)
    clock += duration(architecture)

    # Closing card.
    length = spoken_card("closing", tail=2.5)
    closing = card("closing", length, [
        text_at(960, 300, "Title", "Outbreak Command", length, anchor=5),
        text_at(960, 450, "Line", "A teaching simulation on an invented map, not a forecasting tool.", length, anchor=5),
        text_at(960, 590, "Link", "github.com/AdrianCocian/outbreak-command", length, anchor=5),
        text_at(960, 720, "Small", "Model: Boender et al., PLoS Computational Biology 2007;3(4):e71", length, anchor=5),
        text_at(960, 840, "Small", "Narration: synthetic voice (Kokoro text-to-speech)", length, anchor=5),
    ], card_styles)

    parts = Path("parts.txt")
    parts.write_text("".join(f"file '{part.name}'\n" for part in (title, android, desktop, architecture, closing)))
    silent = Path("silent.mp4")
    run("-f", "concat", "-safe", "0", "-i", parts.name, *ENCODE, silent.name)
    total = duration(silent)

    narration = Path("narration.wav")
    track.write(narration, total)
    final = output / "outbreak-command-screencast.mp4"
    run("-i", silent.name, "-i", narration.name, "-map", "0:v", "-map", "1:a", "-c:v", "copy",
        "-af", "loudnorm=I=-16:TP=-1.5:LRA=11,aresample=48000", "-c:a", "aac", "-b:a", "160k", "-ac", "2",
        "-movflags", "+faststart", str(final))

    total = duration(final)
    print(f"screencast: {total:.1f} s")
    for index, (start, line_id) in enumerate(timeline):
        moment = start + LEAD + min(3.0, seconds[line_id] * 0.6)
        run("-ss", f"{moment:.2f}", "-i", str(final), "-frames:v", "1", "-vf", "scale=960:-1",
            str(output / f"frame-{index:02d}-{line_id}.png"))
    (output / "timeline.tsv").write_text(
        "".join(f"{start:.2f}\t{line_id}\t{seconds[line_id]:.2f}\n" for start, line_id in timeline))
    (output / "summary.txt").write_text(
        f"duration_seconds={total:.1f}\nandroid_seconds={duration(android):.1f}\n"
        f"desktop_seconds={duration(desktop):.1f}\nspeech_seconds={sum(seconds.values()):.1f}\n")
    if total > LONGEST:
        raise RuntimeError(f"the screencast is {total:.0f} s long; the contest suggests at most five minutes")
    return 0


if __name__ == "__main__":
    sys.exit(main())
