"""Decides when the caller has started talking over the agent, so playback should stop.

Kept separate from end-of-turn detection: ending a turn waits for silence, interrupting needs the
opposite, a short unbroken run of speech while the agent is audible. A run shorter than `min_speech_ms`
(a cough, a click, a stray syllable) does not interrupt.

Limit: this judges the caller's inbound audio only. If the carrier leg echoes the agent's own voice back
without echo cancellation, the echo reads as speech and interrupts the agent; keep `min_speech_ms`
generous (or fix echo upstream) on such lines.
"""

from __future__ import annotations

import os


class BargeInGate:
    def __init__(self, min_speech_ms: float = 250.0) -> None:
        if min_speech_ms <= 0:
            raise ValueError("min_speech_ms must be positive")
        self.min_speech_ms = min_speech_ms

    @staticmethod
    def from_env(env: dict[str, str] | None = None) -> "BargeInGate":
        env = os.environ if env is None else env
        raw = env.get("HOLOS_BARGE_IN_MS")
        if raw in (None, ""):
            return BargeInGate()
        try:
            return BargeInGate(float(raw))
        except ValueError:
            raise ValueError(f"HOLOS_BARGE_IN_MS must be a positive number, got {raw!r}") from None

    def should_interrupt(self, detector, agent_audible: bool) -> bool:
        run = getattr(detector, "speech_run_ms", 0.0)
        return agent_audible and run >= self.min_speech_ms
