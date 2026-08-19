"""Default TTS provider: yields a small number of fixed, silent PCM16 chunks. No network call."""

from __future__ import annotations

from collections.abc import Iterator

_SILENT_CHUNK = b"\x00\x00" * 160  # 10ms of silence at 16kHz mono
_CHUNKS_PER_UTTERANCE = 3


class MockTtsProvider:
    def synthesize(self, text: str) -> Iterator[bytes]:
        for _ in range(_CHUNKS_PER_UTTERANCE):
            yield _SILENT_CHUNK

    def close(self) -> None:
        pass
