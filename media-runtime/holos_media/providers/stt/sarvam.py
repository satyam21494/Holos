"""Sarvam AI speech-to-text (Saaras) — the India-market STT provider (see
docs/holos-rebuild-plan.md's Stage 6 entry on market-routed STT/TTS selection).

Confirmed directly against Sarvam's own API docs (docs.sarvam.ai/api-reference/speech-to-text/
transcribe): `POST https://api.sarvam.ai/speech-to-text`, multipart/form-data with a `file` field,
header `api-subscription-key`, JSON response `{transcript, language_code, ...}`.

This is a REST (whole-file) endpoint, not Sarvam's own streaming WebSocket API — a deliberate
simplification, not an oversight: `SttProvider.poll_final`/`poll_partial` are non-blocking by
contract, so this accumulates fed frames and only calls the real API once enough audio has built up
(`FRAMES_UNTIL_FINAL`, the same "fires once, resets after" shape `MockSttProvider` establishes,
except a real provider resets after each final rather than firing only once ever — matching what
`SttProvider`'s own docstring says a real provider "will need to behave"). `poll_partial` always
returns `None`: this REST endpoint has no partial-result concept, unlike Sarvam's streaming API,
which was not built here (see this module's own docstring for why: unconfirmed exact WebSocket
message shape, and no real Sarvam account exists in this environment to verify one against).
"""

from __future__ import annotations

import logging
import os

import httpx

from holos_media.providers._wav import pcm16_to_wav_bytes

logger = logging.getLogger(__name__)

_BASE_URL = "https://api.sarvam.ai"


class SarvamSttProvider:
    def __init__(
        self,
        sample_rate: int = 16000,
        api_key: str | None = None,
        language_code: str | None = None,
        model: str | None = None,
        base_url: str = _BASE_URL,
        http_client: httpx.Client | None = None,
        frames_until_final: int | None = None,
    ) -> None:
        self._sample_rate = sample_rate
        self._api_key = api_key if api_key is not None else os.environ.get("SARVAM_API_KEY", "")
        # "unknown" is Sarvam's own documented auto-detect value — the right default for a
        # multi-language India-market tenant rather than assuming one language up front.
        self._language_code = language_code or os.environ.get("SARVAM_STT_LANGUAGE_CODE", "unknown")
        self._model = model or os.environ.get("SARVAM_STT_MODEL", "saaras:v3")
        self._base_url = base_url.rstrip("/")
        self._http_client = http_client or httpx.Client(timeout=20.0)
        self._owns_http_client = http_client is None
        self._frames_until_final = frames_until_final or int(
            os.environ.get("SARVAM_STT_FRAMES_UNTIL_FINAL", "50"))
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
                f"{self._base_url}/speech-to-text",
                headers={"api-subscription-key": self._api_key},
                data={"model": self._model, "language_code": self._language_code},
                files={"file": ("audio.wav", wav_bytes, "audio/wav")},
            )
            response.raise_for_status()
        except httpx.HTTPError as exc:
            logger.error("Sarvam speech-to-text request failed: %s", exc)
            return None

        transcript = response.json().get("transcript", "")
        if not transcript:
            return None
        # Sarvam's REST response carries language_probability, not a transcript confidence score --
        # 1.0 is a neutral placeholder, not a real confidence value, same honest gap the mock's own
        # fixed 1.0 already has.
        return transcript, 1.0

    def close(self) -> None:
        if self._owns_http_client:
            self._http_client.close()
