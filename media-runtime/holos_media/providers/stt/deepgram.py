"""Deepgram speech-to-text — the Global-market STT provider (see
docs/holos-rebuild-plan.md's Stage 6 entry on market-routed STT/TTS selection).

Confirmed directly against Deepgram's own API docs: `POST https://api.deepgram.com/v1/listen`,
header `Authorization: Token <api_key>`, raw audio bytes as the request body (their own docs example
shows `Content-Type: audio/wav` with `--data-binary @file.wav`), JSON response
`{results: {channels: [{alternatives: [{transcript, confidence}]}]}}`.

Same REST-not-streaming simplification as `SarvamSttProvider`, for the same reason: `SttProvider`'s
`poll_final` is non-blocking by contract, so this accumulates fed frames and only calls the real API
once enough audio has built up. Deepgram's own documented shape for uploading *raw, headerless*
linear16 PCM (the exact required Content-Type/query-parameter combination) could not be confirmed
against a live source in this session, so this uses the one upload shape that *is* confirmed --
wrapping the buffered PCM16 in a real WAV container first (`Content-Type: audio/wav`, no `encoding`/
`sample_rate` query params needed, since a WAV header already carries that information).
"""

from __future__ import annotations

import logging
import os

import httpx

from holos_media.providers._wav import pcm16_to_wav_bytes

logger = logging.getLogger(__name__)

_BASE_URL = "https://api.deepgram.com"


class DeepgramSttProvider:
    def __init__(
        self,
        sample_rate: int = 16000,
        api_key: str | None = None,
        language: str | None = None,
        model: str | None = None,
        base_url: str = _BASE_URL,
        http_client: httpx.Client | None = None,
        frames_until_final: int | None = None,
    ) -> None:
        self._sample_rate = sample_rate
        self._api_key = api_key if api_key is not None else os.environ.get("DEEPGRAM_API_KEY", "")
        self._language = language or os.environ.get("DEEPGRAM_LANGUAGE", "en")
        self._model = model or os.environ.get("DEEPGRAM_MODEL", "nova-3")
        self._base_url = base_url.rstrip("/")
        self._http_client = http_client or httpx.Client(timeout=20.0)
        self._owns_http_client = http_client is None
        self._frames_until_final = frames_until_final or int(
            os.environ.get("DEEPGRAM_STT_FRAMES_UNTIL_FINAL", "50"))
        self._buffer = bytearray()
        self._frame_count = 0

    def feed(self, pcm16: bytes, sequence: int) -> None:
        self._buffer.extend(pcm16)
        self._frame_count += 1

    def poll_partial(self) -> str | None:
        return None

    def poll_final(self) -> tuple[str, float] | None:
        if self._frame_count < self._frames_until_final or not self._buffer:
            return None

        wav_bytes = pcm16_to_wav_bytes(bytes(self._buffer), self._sample_rate)
        self._buffer.clear()
        self._frame_count = 0

        try:
            response = self._http_client.post(
                f"{self._base_url}/v1/listen",
                params={"model": self._model, "language": self._language, "smart_format": "true"},
                headers={
                    "Authorization": f"Token {self._api_key}",
                    "Content-Type": "audio/wav",
                },
                content=wav_bytes,
            )
            response.raise_for_status()
        except httpx.HTTPError as exc:
            logger.error("Deepgram speech-to-text request failed: %s", exc)
            return None

        body = response.json()
        try:
            alternative = body["results"]["channels"][0]["alternatives"][0]
        except (KeyError, IndexError):
            return None
        transcript = alternative.get("transcript", "")
        if not transcript:
            return None
        confidence = alternative.get("confidence", 1.0)
        return transcript, confidence

    def close(self) -> None:
        if self._owns_http_client:
            self._http_client.close()
