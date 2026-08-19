"""Against a mocked HTTP transport, not a real Deepgram account -- same "test the wire contract"
discipline as test_provider_sarvam_stt.py."""

from __future__ import annotations

import httpx

from holos_media.providers.stt.deepgram import DeepgramSttProvider

_FRAME = b"\x00\x00" * 160


def _client(handler) -> httpx.Client:
    return httpx.Client(transport=httpx.MockTransport(handler))


def _listen_response(transcript: str, confidence: float = 0.98) -> httpx.Response:
    return httpx.Response(200, json={
        "results": {"channels": [{"alternatives": [{"transcript": transcript, "confidence": confidence}]}]}
    })


def test_poll_final_returns_none_until_enough_audio_has_been_fed():
    provider = DeepgramSttProvider(
        api_key="key123", http_client=_client(lambda r: _listen_response("hi")), frames_until_final=5)

    for sequence in range(4):
        provider.feed(_FRAME, sequence)
        assert provider.poll_final() is None


def test_poll_final_posts_a_wav_body_with_token_auth_and_returns_the_transcript_and_confidence():
    received = {}

    def handler(request: httpx.Request) -> httpx.Response:
        received["headers"] = request.headers
        received["url"] = str(request.url)
        received["body"] = request.read()
        return _listen_response("what is my balance", confidence=0.91)

    provider = DeepgramSttProvider(
        api_key="key123", language="en", model="nova-3", http_client=_client(handler), frames_until_final=3)
    for sequence in range(3):
        provider.feed(_FRAME, sequence)

    final = provider.poll_final()

    assert final == ("what is my balance", 0.91)
    assert str(httpx.URL(received["url"]).copy_with(query=None)) == "https://api.deepgram.com/v1/listen"
    assert received["headers"]["authorization"] == "Token key123"
    assert received["headers"]["content-type"] == "audio/wav"
    assert received["body"][:4] == b"RIFF"


def test_poll_final_returns_none_on_an_empty_transcript():
    provider = DeepgramSttProvider(
        api_key="key123", http_client=_client(lambda r: _listen_response("")), frames_until_final=1)
    provider.feed(_FRAME, 0)

    assert provider.poll_final() is None


def test_poll_final_returns_none_and_does_not_raise_on_an_http_error():
    provider = DeepgramSttProvider(
        api_key="key123", http_client=_client(lambda r: httpx.Response(401)), frames_until_final=1)
    provider.feed(_FRAME, 0)

    assert provider.poll_final() is None


def test_poll_final_returns_none_on_a_malformed_response_body():
    provider = DeepgramSttProvider(
        api_key="key123", http_client=_client(lambda r: httpx.Response(200, json={})), frames_until_final=1)
    provider.feed(_FRAME, 0)

    assert provider.poll_final() is None


def test_poll_partial_always_returns_none():
    provider = DeepgramSttProvider(api_key="key123", http_client=_client(lambda r: httpx.Response(200)))

    assert provider.poll_partial() is None
