"""ElevenLabs text-to-speech — the Global-market TTS provider. Confirmed directly against
ElevenLabs' own API docs: `POST https://api.elevenlabs.io/v1/text-to-speech/{voice_id}`, header
`xi-api-key`, JSON body `{text, model_id}`, query parameter `output_format=pcm_16000` (confirmed
valid — ElevenLabs documents `pcm_16000` explicitly as a raw-PCM output option), response is the
raw binary audio bytes directly (not JSON/base64) -- already PCM16 @ 16kHz mono, no unwrapping
needed, unlike Sarvam's WAV-wrapped response.

`voice_id` has no safe default -- ElevenLabs voice ids are workspace-specific (there is no
universal "default" id that works for every account), so this fails loudly rather than guessing one
that might not exist on a real account.
"""

from __future__ import annotations

import logging
import os
from collections.abc import Iterator

import httpx

logger = logging.getLogger(__name__)

_BASE_URL = "https://api.elevenlabs.io"


class ElevenLabsTtsProvider:
    def __init__(
        self,
        sample_rate: int = 16000,
        api_key: str | None = None,
        voice_id: str | None = None,
        model_id: str | None = None,
        base_url: str = _BASE_URL,
        http_client: httpx.Client | None = None,
    ) -> None:
        if sample_rate != 16000:
            raise ValueError(
                f"ElevenLabsTtsProvider only supports sample_rate=16000 (pcm_16000), got {sample_rate}")
        self._api_key = api_key if api_key is not None else os.environ.get("ELEVENLABS_API_KEY", "")
        self._voice_id = voice_id or os.environ.get("ELEVENLABS_VOICE_ID", "")
        if not self._voice_id:
            raise ValueError(
                "ElevenLabsTtsProvider requires a voice id -- set ELEVENLABS_VOICE_ID "
                "(ElevenLabs voice ids are workspace-specific, there is no universal default)")
        self._model_id = model_id or os.environ.get("ELEVENLABS_MODEL_ID", "eleven_multilingual_v2")
        self._base_url = base_url.rstrip("/")
        self._http_client = http_client or httpx.Client(timeout=20.0)
        self._owns_http_client = http_client is None

    def synthesize(self, text: str) -> Iterator[bytes]:
        try:
            response = self._http_client.post(
                f"{self._base_url}/v1/text-to-speech/{self._voice_id}",
                params={"output_format": "pcm_16000"},
                headers={
                    "xi-api-key": self._api_key,
                    "Content-Type": "application/json",
                },
                json={"text": text, "model_id": self._model_id},
            )
            response.raise_for_status()
        except httpx.HTTPError as exc:
            logger.error("ElevenLabs text-to-speech request failed: %s", exc)
            return

        # Already raw PCM16 @ 16kHz mono (pcm_16000), no container to unwrap -- one whole-utterance
        # chunk, same "not incrementally streamed" simplification stt/sarvam.py's own docstring
        # already names for the REST (non-streaming) endpoints in this package.
        yield response.content

    def close(self) -> None:
        if self._owns_http_client:
            self._http_client.close()
