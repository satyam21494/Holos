"""Default STT provider: deterministic, no network call, safe with nothing configured.

Reports a fixed final transcript after receiving a small, fixed number of frames, so callers and
tests can rely on its behaviour rather than guessing at timing.
"""

from __future__ import annotations


class MockSttProvider:
    FRAMES_UNTIL_FINAL = 3

    def __init__(self) -> None:
        self._frame_count = 0
        self._final_emitted = False

    def feed(self, pcm16: bytes, sequence: int) -> None:
        self._frame_count += 1

    def poll_partial(self) -> str | None:
        if self._final_emitted or self._frame_count == 0:
            return None
        return "mock partial transcript"

    def poll_final(self) -> tuple[str, float] | None:
        if self._final_emitted or self._frame_count < self.FRAMES_UNTIL_FINAL:
            return None
        self._final_emitted = True
        return "mock final transcript", 1.0

    def close(self) -> None:
        pass
