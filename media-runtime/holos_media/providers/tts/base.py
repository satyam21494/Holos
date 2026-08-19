"""Text-to-speech provider interface. Same shape and reasoning as the STT port."""

from __future__ import annotations

from collections.abc import Iterator
from typing import Protocol


class TtsProvider(Protocol):
    def synthesize(self, text: str) -> Iterator[bytes]:
        """Yields PCM16 chunks. The last chunk yielded is the final one for this utterance."""

    def close(self) -> None:
        ...
