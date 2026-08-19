"""Against a mocked HTTP transport, not a real Sarvam account -- same "test the wire contract"
discipline as the STT provider tests."""

from __future__ import annotations

import base64
import json

import httpx

from holos_media.providers._wav import pcm16_to_wav_bytes
from holos_media.providers.tts.sarvam import SarvamTtsProvider


def _client(handler) -> httpx.Client:
    return httpx.Client(transport=httpx.MockTransport(handler))


def test_synthesize_posts_the_expected_json_body_and_auth_header():
    received = {}
    wav_bytes = pcm16_to_wav_bytes(b"\x01\x00\x02\x00", sample_rate=16000)

    def handler(request: httpx.Request) -> httpx.Response:
        received["headers"] = request.headers
        received["url"] = str(request.url)
        received["body"] = json.loads(request.read())
        return httpx.Response(200, json={"audios": [base64.b64encode(wav_bytes).decode()]})

    provider = SarvamTtsProvider(
        api_key="key123", language_code="hi-IN", speaker="shubh", model="bulbul:v3",
        http_client=_client(handler))

    chunks = list(provider.synthesize("Your OTP is 123456"))

    assert chunks == [b"\x01\x00\x02\x00"]
    assert received["url"] == "https://api.sarvam.ai/text-to-speech"
    assert received["headers"]["api-subscription-key"] == "key123"
    assert received["body"] == {
        "text": "Your OTP is 123456",
        "language_code": "hi-IN",
        "speaker": "shubh",
        "model": "bulbul:v3",
        "output_audio_codec": "wav",
        "speech_sample_rate": 16000,
    }


def test_synthesize_yields_nothing_and_does_not_raise_on_an_http_error():
    provider = SarvamTtsProvider(api_key="key123", http_client=_client(lambda r: httpx.Response(401)))

    assert list(provider.synthesize("hello")) == []


def test_synthesize_yields_nothing_when_no_audios_are_returned():
    provider = SarvamTtsProvider(
        api_key="key123", http_client=_client(lambda r: httpx.Response(200, json={"audios": []})))

    assert list(provider.synthesize("hello")) == []
