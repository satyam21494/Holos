"""Fixed-frame-count turn detector: deterministic, no model, safe with nothing configured."""

from __future__ import annotations

_FRAMES_PER_TURN = 5


class MockTurnDetector:
    def __init__(self) -> None:
        self._frame_count = 0

    def on_frame(self, pcm16: bytes, sequence: int) -> None:
        self._frame_count += 1

    def caller_finished(self) -> bool:
        return self._frame_count >= _FRAMES_PER_TURN

    def reset(self) -> None:
        self._frame_count = 0
