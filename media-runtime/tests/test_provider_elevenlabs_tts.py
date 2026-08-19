"""Against a mocked HTTP transport, not a real ElevenLabs account -- same "test the wire contract"
discipline as the other provider tests."""

from __future__ import annotations

import json

import httpx
import pytest

from holos_media.providers.tts.elevenlabs import ElevenLabsTtsProvider


def _client(handler) -> httpx.Client:
    return httpx.Client(transport=httpx.MockTransport(handler))


def test_synthesize_posts_to_the_voice_specific_path_with_pcm_16000_output_format():
    received = {}

    def handler(request: httpx.Request) -> httpx.Response:
        received["headers"] = request.headers
        received["url"] = str(request.url)
        received["body"] = json.loads(request.read())
        return httpx.Response(200, content=b"\x01\x00\x02\x00")

    provider = ElevenLabsTtsProvider(
        api_key="key123", voice_id="voice-abc", model_id="eleven_multilingual_v2",
        http_client=_client(handler))

    chunks = list(provider.synthesize("Your OTP is 123456"))

    assert chunks == [b"\x01\x00\x02\x00"]
    url = httpx.URL(received["url"])
    assert url.path == "/v1/text-to-speech/voice-abc"
    assert url.params["output_format"] == "pcm_16000"
    assert received["headers"]["xi-api-key"] == "key123"
    assert received["body"] == {"text": "Your OTP is 123456", "model_id": "eleven_multilingual_v2"}


def test_synthesize_yields_nothing_and_does_not_raise_on_an_http_error():
    provider = ElevenLabsTtsProvider(
        api_key="key123", voice_id="voice-abc", http_client=_client(lambda r: httpx.Response(401)))

    assert list(provider.synthesize("hello")) == []


def test_constructor_requires_a_voice_id():
    with pytest.raises(ValueError, match="voice id"):
        ElevenLabsTtsProvider(api_key="key123", voice_id="")


def test_constructor_rejects_a_non_16000_sample_rate():
    with pytest.raises(ValueError, match="sample_rate"):
        ElevenLabsTtsProvider(api_key="key123", voice_id="voice-abc", sample_rate=24000)
