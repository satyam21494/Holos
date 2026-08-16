"""Speech-to-text provider interface.

Mirrors the shape of every other port in this codebase: a narrow interface, a mock that is safe to
run with nothing configured, and real adapters (Sarvam, self-hosted AI4Bharat IndicConformer,
Deepgram) added later behind the same interface. See docs/technology-stack.md §5.
"""

from __future__ import annotations

from typing import Protocol


class SttProvider(Protocol):
    """Streaming speech-to-text over one call's audio.

    Frames are fed in order via `feed`. `poll_partial` and `poll_final` are non-blocking: a real
    streaming provider (Sarvam, IndicConformer) will return `None` from both until it actually has
    something to report, exactly as it will need to behave once it is wired behind this interface.
    """

    def feed(self, pcm16: bytes, sequence: int) -> None:
        ...

    def poll_partial(self) -> str | None:
        """A non-final transcript fragment, if one is ready. `None` if there is nothing new."""

    def poll_final(self) -> tuple[str, float] | None:
        """A finalised (text, confidence) pair, if one is ready. `None` if there is nothing new."""

    def close(self) -> None:
        ...
