"""Shared PCM16<->WAV framing for the real (non-mock) STT/TTS provider clients.

Every real provider client in this package uploads/downloads audio as a proper WAV container
rather than headerless raw PCM: Sarvam's STT endpoint accepts a file upload (any of several
container formats — WAV is the simplest to construct with nothing beyond the standard library) and
Deepgram's own documented raw-PCM submission shape (exact Content-Type/query-parameter combination)
could not be confirmed against a live source, so both use the one upload shape that *is* confirmed
working from Deepgram's own docs example (`Content-Type: audio/wav`, a real WAV file) instead of
guessing at an unconfirmed alternative. Uses only `wave`/`io` from the standard library — no new
dependency for something this small.
"""

from __future__ import annotations

import io
import wave


def pcm16_to_wav_bytes(pcm16: bytes, sample_rate: int, num_channels: int = 1) -> bytes:
    buffer = io.BytesIO()
    with wave.open(buffer, "wb") as writer:
        writer.setnchannels(num_channels)
        writer.setsampwidth(2)  # PCM16 = 2 bytes/sample
        writer.setframerate(sample_rate)
        writer.writeframes(pcm16)
    return buffer.getvalue()


def wav_bytes_to_pcm16(wav_bytes: bytes) -> bytes:
    with wave.open(io.BytesIO(wav_bytes), "rb") as reader:
        return reader.readframes(reader.getnframes())
