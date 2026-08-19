"""Sarvam AI text-to-speech (Bulbul) — the India-market TTS provider. See `stt/sarvam.py`'s own
docstring for the shared reasoning (confirmed REST shape, why not the streaming API).

Confirmed directly against Sarvam's own API docs: `POST https://api.sarvam.ai/text-to-speech`,
header `api-subscription-key`, JSON body `{text, language_code, speaker, model, output_audio_codec,
speech_sample_rate}`, JSON response `{audios: [<base64 WAV string>]}`. Requests `output_audio_codec:
"wav"` specifically (confirmed valid — Sarvam's own response is described as WAV-encoded audio) so
the result can be unwrapped to raw PCM16 with the standard library rather than depending on an
unconfirmed raw/linear-PCM codec enum value.
"""

from __future__ import annotations

import base64
import logging
import os
from collections.abc import Iterator

import httpx

from holos_media.providers._wav import wav_bytes_to_pcm16

logger = logging.getLogger(__name__)

_BASE_URL = "https://api.sarvam.ai"


class SarvamTtsProvider:
    def __init__(
        self,
        sample_rate: int = 16000,
        api_key: str | None = None,
        language_code: str | None = None,
        speaker: str | None = None,
        model: str | None = None,
        base_url: str = _BASE_URL,
        http_client: httpx.Client | None = None,
    ) -> None:
        self._sample_rate = sample_rate
        self._api_key = api_key if api_key is not None else os.environ.get("SARVAM_API_KEY", "")
        self._language_code = language_code or os.environ.get("SARVAM_TTS_LANGUAGE_CODE", "hi-IN")
        self._speaker = speaker or os.environ.get("SARVAM_TTS_SPEAKER", "shubh")
        self._model = model or os.environ.get("SARVAM_TTS_MODEL", "bulbul:v3")
        self._base_url = base_url.rstrip("/")
        self._http_client = http_client or httpx.Client(timeout=20.0)
        self._owns_http_client = http_client is None

    def synthesize(self, text: str) -> Iterator[bytes]:
        try:
            response = self._http_client.post(
                f"{self._base_url}/text-to-speech",
                headers={
                    "api-subscription-key": self._api_key,
                    "Content-Type": "application/json",
                },
                json={
                    "text": text,
                    "language_code": self._language_code,
                    "speaker": self._speaker,
                    "model": self._model,
                    "output_audio_codec": "wav",
                    "speech_sample_rate": self._sample_rate,
                },
            )
            response.raise_for_status()
        except httpx.HTTPError as exc:
            logger.error("Sarvam text-to-speech request failed: %s", exc)
            return

        # One whole-utterance chunk per returned audio, not small streaming chunks the way the mock
        # yields several -- this REST endpoint returns the complete synthesized audio in one
        # response, not incrementally.
        audios = response.json().get("audios", [])
        for audio_base64 in audios:
            wav_bytes = base64.b64decode(audio_base64)
            yield wav_bytes_to_pcm16(wav_bytes)

    def close(self) -> None:
        if self._owns_http_client:
            self._http_client.close()
