"""Against a mocked HTTP transport, not a real Sarvam account -- the same "test the wire contract"
discipline the rest of this codebase's HTTP clients already follow. Confirms the request shape
(header, multipart field names, form fields) and response parsing, not Sarvam's actual service.
"""

from __future__ import annotations

import httpx

from holos_media.providers.stt.sarvam import SarvamSttProvider

_FRAME = b"\x00\x00" * 160  # 10ms of silence at 16kHz mono, matches the rest of this package


def _client(handler) -> httpx.Client:
    return httpx.Client(transport=httpx.MockTransport(handler))


def test_poll_final_returns_none_until_enough_audio_has_been_fed():
    provider = SarvamSttProvider(
        api_key="key123", http_client=_client(lambda r: httpx.Response(200, json={"transcript": "hi"})),
        frames_until_final=5)

    for sequence in range(4):
        provider.feed(_FRAME, sequence)
        assert provider.poll_final() is None


def test_poll_final_posts_a_wav_file_with_the_configured_auth_header_and_returns_the_transcript():
    received = {}

    def handler(request: httpx.Request) -> httpx.Response:
        received["headers"] = request.headers
        received["url"] = str(request.url)
        received["body"] = request.read()
        return httpx.Response(200, json={"request_id": "r1", "transcript": "what is my balance"})

    provider = SarvamSttProvider(
        api_key="key123", language_code="hi-IN", model="saaras:v3",
        http_client=_client(handler), frames_until_final=3)
    for sequence in range(3):
        provider.feed(_FRAME, sequence)

    final = provider.poll_final()

    assert final == ("what is my balance", 1.0)
    assert received["url"] == "https://api.sarvam.ai/speech-to-text"
    assert received["headers"]["api-subscription-key"] == "key123"
    assert b'name="file"' in received["body"]
    assert b'name="language_code"' in received["body"] and b"hi-IN" in received["body"]


def test_poll_final_resets_and_can_finalize_a_second_turn():
    call_count = {"n": 0}

    def handler(request: httpx.Request) -> httpx.Response:
        call_count["n"] += 1
        return httpx.Response(200, json={"transcript": f"turn {call_count['n']}"})

    provider = SarvamSttProvider(api_key="key123", http_client=_client(handler), frames_until_final=2)

    for sequence in range(2):
        provider.feed(_FRAME, sequence)
    first = provider.poll_final()

    for sequence in range(2):
        provider.feed(_FRAME, sequence)
    second = provider.poll_final()

    assert first == ("turn 1", 1.0)
    assert second == ("turn 2", 1.0)


def test_poll_final_returns_none_on_an_empty_transcript():
    provider = SarvamSttProvider(
        api_key="key123", http_client=_client(lambda r: httpx.Response(200, json={"transcript": ""})),
        frames_until_final=1)
    provider.feed(_FRAME, 0)

    assert provider.poll_final() is None


def test_poll_final_returns_none_and_does_not_raise_on_an_http_error():
    provider = SarvamSttProvider(
        api_key="key123", http_client=_client(lambda r: httpx.Response(401)), frames_until_final=1)
    provider.feed(_FRAME, 0)

    assert provider.poll_final() is None


def test_poll_partial_always_returns_none():
    provider = SarvamSttProvider(api_key="key123", http_client=_client(lambda r: httpx.Response(200)))

    assert provider.poll_partial() is None
