"""Round-trips holos_media.providers._wav's PCM16<->WAV framing -- used by both Sarvam STT/TTS and
Deepgram STT to talk to REST endpoints that need a real container, not headerless PCM."""

from __future__ import annotations

from holos_media.providers._wav import pcm16_to_wav_bytes, wav_bytes_to_pcm16


def test_pcm16_round_trips_through_a_wav_container():
    pcm16 = b"\x01\x00\x02\x00\x03\x00\x04\x00"

    wav_bytes = pcm16_to_wav_bytes(pcm16, sample_rate=16000)

    assert wav_bytes[:4] == b"RIFF"
    assert wav_bytes_to_pcm16(wav_bytes) == pcm16


def test_an_empty_pcm16_buffer_round_trips_to_an_empty_buffer():
    assert wav_bytes_to_pcm16(pcm16_to_wav_bytes(b"", sample_rate=16000)) == b""
