#!/usr/bin/env python3
"""Synthesise the screencast narration from screencast/script.json.

Each line of the script is spoken by the open Kokoro text-to-speech model (a synthetic voice) and saved
as screencast/narration/<id>.flac; durations.tsv lists how long each line lasts, which the two demo
scripts use to wait for a line to finish before they move on.

Needs:  pip install kokoro-onnx  and the two model files named in the script, downloaded from
https://github.com/thewh1teagle/kokoro-onnx/releases (kokoro-v1.0.onnx, voices-v1.0.bin), plus ffmpeg.

Usage:  python3 scripts/make_narration.py screencast/script.json model-directory screencast/narration
"""

from __future__ import annotations

import json
import subprocess
import sys
import wave
from pathlib import Path

import numpy as np
from kokoro_onnx import Kokoro

FADE_SECONDS = 0.015
PEAK = 0.80
QUIET = 0.004  # about -48 dB: below this a sample counts as silence
TAIL_SECONDS = 0.08  # silence kept after the last audible sample


def without_trailing_silence(clip: np.ndarray, rate: int) -> np.ndarray:
    audible = np.nonzero(np.abs(clip) > QUIET)[0]
    if len(audible) == 0:
        return clip
    return clip[: min(len(clip), int(audible[-1]) + int(rate * TAIL_SECONDS))]


def main() -> int:
    script = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
    models = Path(sys.argv[2])
    output = Path(sys.argv[3])
    output.mkdir(parents=True, exist_ok=True)
    settings = script["narration"]
    kokoro = Kokoro(str(models / settings["model"]), str(models / settings["voices"]))

    clips = {}
    rate = 0
    for line in script["lines"]:
        samples, rate = kokoro.create(
            line["voice"], voice=settings["voice"], speed=settings["speed"], lang=settings["language"])
        clips[line["id"]] = np.asarray(samples, dtype=np.float32)

    # One gain for all lines, so that they stay as loud relative to each other as the model made them.
    gain = PEAK / max(float(np.abs(clip).max()) for clip in clips.values())
    fade = int(rate * FADE_SECONDS)
    rows = []
    for line in script["lines"]:
        clip = without_trailing_silence(clips[line["id"]] * gain, rate)
        clip[:fade] *= np.linspace(0.0, 1.0, fade, dtype=np.float32)
        clip[-fade:] *= np.linspace(1.0, 0.0, fade, dtype=np.float32)
        wav = output / f"{line['id']}.wav"
        with wave.open(str(wav), "wb") as handle:
            handle.setnchannels(1)
            handle.setsampwidth(2)
            handle.setframerate(rate)
            handle.writeframes((np.clip(clip, -1.0, 1.0) * 32767).astype("<i2").tobytes())
        subprocess.run(["ffmpeg", "-y", "-nostdin", "-loglevel", "error", "-i", str(wav),
                        str(wav.with_suffix(".flac"))], check=True)
        wav.unlink()
        seconds = len(clip) / rate
        words = len(line["voice"].split())
        rows.append((line["id"], seconds))
        print(f"{line['id']:8s} {seconds:6.2f} s  {words:3d} words  {words / seconds:.2f} words/s")

    (output / "durations.tsv").write_text("".join(f"{line_id}\t{seconds:.2f}\n" for line_id, seconds in rows))
    print(f"total speech: {sum(seconds for _, seconds in rows):.1f} s in {len(rows)} lines")
    return 0


if __name__ == "__main__":
    sys.exit(main())
