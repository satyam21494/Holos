"""Turn-detection lab: measures how a detector behaves on audio, with ground truth.

`python -m holos_media.lab` runs synthetic scenarios (speech-like bursts, pauses, a cough, a quiet
speaker) and prints, per scenario, whether the turn ended, how long after the caller actually
stopped (endpoint latency), whether it cut the caller off during a mid-sentence pause (false cuts),
and how long after speech began it was noticed (onset latency, the number that matters for barge-in).
`python -m holos_media.lab recording.wav` runs a real mono 16-bit WAV through the detector and
reports where it would have ended turns, so microphone captures can be checked offline.

Synthetic audio is a controlled stand-in for speech energy, not speech: it proves the timing logic,
not accuracy on real voices. Use recordings for that.
"""

from __future__ import annotations

import array
import math
import random
import sys
import wave
from dataclasses import dataclass

from holos_media.providers.turn_detection.vad import EnergyVadTurnDetector, VadConfig

FRAME_MS = 20


def tone(ms: int, amplitude: float, sample_rate: int = 16000, seed: int = 1) -> bytes:
    rng = random.Random(seed)
    out = array.array("h")
    for i in range(sample_rate * ms // 1000):
        value = amplitude * math.sin(2 * math.pi * 180 * i / sample_rate) + rng.uniform(-1, 1) * amplitude * 0.15
        out.append(int(max(-32768, min(32767, value))))
    return out.tobytes()


def silence(ms: int, noise: float = 20.0, sample_rate: int = 16000, seed: int = 2) -> bytes:
    rng = random.Random(seed)
    return array.array("h", (int(rng.uniform(-noise, noise)) for _ in range(sample_rate * ms // 1000))).tobytes()


@dataclass(frozen=True)
class Segment:
    kind: str  # "speech" | "silence"
    ms: int
    amplitude: float = 4000.0


@dataclass
class Report:
    name: str
    turn_ended: bool
    endpoint_latency_ms: float | None
    false_endpoints: int
    onset_latency_ms: float | None


def run_scenario(name: str, segments: list[Segment], config: VadConfig | None = None, noise: float = 20.0) -> Report:
    config = config or VadConfig()
    detector = EnergyVadTurnDetector(config)
    frame_bytes = config.sample_rate * FRAME_MS // 1000 * 2
    audio = b"".join(
        tone(s.ms, s.amplitude, config.sample_rate) if s.kind == "speech" else silence(s.ms, noise, config.sample_rate)
        for s in segments)
    cursor = 0
    first_speech_ms = last_speech_ms = None
    for seg in segments:
        if seg.kind == "speech":
            first_speech_ms = cursor if first_speech_ms is None else first_speech_ms
            last_speech_ms = cursor + seg.ms
        cursor += seg.ms

    endpoint_ms = None
    onset_ms = None
    false_endpoints = 0
    position = 0.0
    for sequence, start in enumerate(range(0, len(audio) - frame_bytes + 1, frame_bytes)):
        detector.on_frame(audio[start:start + frame_bytes], sequence)
        position += FRAME_MS
        if onset_ms is None and detector.speaking and first_speech_ms is not None:
            onset_ms = position - first_speech_ms
        if detector.caller_finished():
            if last_speech_ms is not None and position <= last_speech_ms:
                false_endpoints += 1
            elif last_speech_ms is not None and endpoint_ms is None:
                endpoint_ms = position - last_speech_ms
            detector.reset()
    return Report(name, endpoint_ms is not None, endpoint_ms, false_endpoints, onset_ms)


SCENARIOS = {
    "single utterance": [Segment("silence", 300), Segment("speech", 1500), Segment("silence", 1500)],
    "short pause mid-sentence (400 ms)": [Segment("speech", 800), Segment("silence", 400), Segment("speech", 900), Segment("silence", 1500)],
    "long pause mid-sentence (900 ms)": [Segment("speech", 800), Segment("silence", 900), Segment("speech", 900), Segment("silence", 1500)],
    "cough (80 ms) then silence": [Segment("silence", 300), Segment("speech", 80), Segment("silence", 1500)],
    "quiet speaker": [Segment("silence", 300), Segment("speech", 1200, 900.0), Segment("silence", 1500)],
}


def read_wav(path: str) -> tuple[bytes, int]:
    with wave.open(path, "rb") as wav:
        if wav.getnchannels() != 1 or wav.getsampwidth() != 2:
            raise ValueError("Expected a mono 16-bit WAV file.")
        return wav.readframes(wav.getnframes()), wav.getframerate()


def analyse_wav(path: str, config: VadConfig | None = None) -> list[float]:
    """Returns the times (seconds) at which a recording's turns would have ended."""
    pcm, rate = read_wav(path)
    detector = EnergyVadTurnDetector(config or VadConfig(sample_rate=rate))
    frame_bytes = rate * FRAME_MS // 1000 * 2
    ends: list[float] = []
    for sequence, start in enumerate(range(0, len(pcm) - frame_bytes + 1, frame_bytes)):
        detector.on_frame(pcm[start:start + frame_bytes], sequence)
        if detector.caller_finished():
            ends.append((start + frame_bytes) / 2 / rate)
            detector.reset()
    return ends


def main(argv: list[str]) -> int:
    config = VadConfig.from_env()
    if argv:
        ends = analyse_wav(argv[0], config)
        print(f"{argv[0]}: {len(ends)} turn end(s) at " + ", ".join(f"{t:.2f}s" for t in ends))
        return 0
    print(f"{'scenario':36} {'ended':6} {'endpoint ms':>12} {'false cuts':>11} {'onset ms':>9}")
    for name, segments in SCENARIOS.items():
        r = run_scenario(name, segments, config)
        fmt = lambda v: "-" if v is None else f"{v:.0f}"
        print(f"{r.name:36} {str(r.turn_ended):6} {fmt(r.endpoint_latency_ms):>12} {r.false_endpoints:>11} {fmt(r.onset_latency_ms):>9}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
