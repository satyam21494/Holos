"""Energy-based voice-activity turn detector: ends the caller's turn after real trailing silence.

Replaces the fixed-frame-count `MockTurnDetector` on live paths. A turn ends when the caller has
spoken for at least `min_speech_ms` and then stayed quiet for `end_silence_ms`; a turn that runs past
`max_turn_ms` is closed anyway so a noisy line cannot hold the call open forever.

Speech is decided against an adaptive noise floor (slow tracking of the quietest recent frames), so a
steady hum on a phone line does not read as speech. This is deliberately not a neural VAD and not a
semantic "has the thought finished" model: it cannot tell a mid-sentence pause from a finished
sentence beyond the silence window, and it cannot tell speech from loud non-speech noise. The class
satisfies the `TurnDetector` protocol, so a Silero or semantic detector can replace it without
touching the callers.
"""

from __future__ import annotations

import array
import math
import os
import sys
from dataclasses import dataclass


@dataclass(frozen=True)
class VadConfig:
    sample_rate: int = 16000
    #: Frames quieter than this RMS (int16 scale) are never speech, whatever the noise floor says.
    min_rms: float = 300.0
    #: Speech must exceed the tracked noise floor by this factor.
    floor_ratio: float = 3.0
    min_speech_ms: int = 200
    end_silence_ms: int = 700
    max_turn_ms: int = 30000

    @staticmethod
    def from_env(sample_rate: int = 16000, env: dict[str, str] | None = None) -> "VadConfig":
        env = os.environ if env is None else env
        defaults = VadConfig(sample_rate=sample_rate)

        def number(name: str, default, cast):
            raw = env.get(name)
            if raw is None or raw == "":
                return default
            try:
                value = cast(raw)
            except ValueError:
                raise ValueError(f"{name} must be a number, got {raw!r}") from None
            if value <= 0:
                raise ValueError(f"{name} must be positive, got {raw!r}")
            return value

        return VadConfig(
            sample_rate=sample_rate,
            min_rms=number("HOLOS_VAD_MIN_RMS", defaults.min_rms, float),
            floor_ratio=number("HOLOS_VAD_FLOOR_RATIO", defaults.floor_ratio, float),
            min_speech_ms=number("HOLOS_VAD_MIN_SPEECH_MS", defaults.min_speech_ms, int),
            end_silence_ms=number("HOLOS_VAD_END_SILENCE_MS", defaults.end_silence_ms, int),
            max_turn_ms=number("HOLOS_VAD_MAX_TURN_MS", defaults.max_turn_ms, int),
        )


def frame_rms(pcm16: bytes) -> float:
    if len(pcm16) < 2:
        return 0.0
    samples = array.array("h")
    samples.frombytes(pcm16[: len(pcm16) - (len(pcm16) % 2)])
    if sys.byteorder == "big":
        samples.byteswap()
    return math.sqrt(sum(s * s for s in samples) / len(samples))


class EnergyVadTurnDetector:
    def __init__(self, config: VadConfig | None = None) -> None:
        self.config = config or VadConfig()
        self._noise_floor = 0.0
        self.reset()

    def reset(self) -> None:
        """Starts a new turn. The learned noise floor is kept: the line did not change."""
        self._hint_scale = 1.0
        self._speech_run_ms = 0.0
        self._speech_ms = 0.0
        self._silence_ms = 0.0
        self._turn_ms = 0.0
        self._speaking = False

    @property
    def speech_run_ms(self) -> float:
        """Length of the current unbroken run of speech frames; 0 while the line is quiet."""
        return self._speech_run_ms

    def set_transcript_hint(self, text: str | None) -> None:
        """Lets the latest partial transcript stretch or shrink the silence window.

        A heuristic stand-in for a semantic end-of-turn model, not one: a transcript that ends a
        sentence (. ? !) ends the turn sooner; one that trails off mid-thought (a comma, "and",
        "but", "um", an unfinished number) waits longer. The factor only scales the configured
        window, bounded, so a wrong guess costs at most a faster or slower hand-off.
        """
        self._hint_scale = _hint_scale(text)

    @property
    def effective_end_silence_ms(self) -> float:
        return self.config.end_silence_ms * self._hint_scale

    @property
    def speaking(self) -> bool:
        """True while the most recent frame was speech; usable for barge-in decisions."""
        return self._speaking

    def on_frame(self, pcm16: bytes, sequence: int) -> None:
        duration_ms = (len(pcm16) // 2) * 1000.0 / self.config.sample_rate
        rms = frame_rms(pcm16)
        threshold = max(self.config.min_rms, self._noise_floor * self.config.floor_ratio)
        is_speech = rms >= threshold
        if not is_speech:
            # Track the floor only on non-speech frames so the caller's own voice never raises it.
            self._noise_floor = rms if self._noise_floor == 0.0 else 0.95 * self._noise_floor + 0.05 * rms
        self._turn_ms += duration_ms
        self._speaking = is_speech
        self._speech_run_ms = self._speech_run_ms + duration_ms if is_speech else 0.0
        if is_speech:
            self._speech_ms += duration_ms
            self._silence_ms = 0.0
        elif self._speech_ms > 0.0:
            self._silence_ms += duration_ms

    def caller_finished(self) -> bool:
        spoke = self._speech_ms >= self.config.min_speech_ms
        if spoke and self._silence_ms >= self.effective_end_silence_ms:
            return True
        return spoke and self._turn_ms >= self.config.max_turn_ms


_CONTINUATION_WORDS = frozenset({
    "and", "but", "or", "so", "because", "um", "uh", "umm", "like", "then", "if", "when", "with", "to", "the", "a", "my",
})


def _hint_scale(text: str | None) -> float:
    if not text:
        return 1.0
    stripped = text.strip()
    if not stripped:
        return 1.0
    last = stripped[-1]
    if last in ".?!":
        return 0.6
    last_word = stripped.rstrip(" ,;:-…").split(" ")[-1].lower().strip(".,;:!?")
    if last in ",;:-…" or last_word in _CONTINUATION_WORDS:
        return 1.6
    if last.isdigit():
        return 1.5  # probably reading out a number; more digits are likely coming
    return 1.0
