"""Exercises livekit_bridge.py's own logic directly, not through a real LiveKit room or a real
Java process — the same "test the loop, not the transport" split test_livekit_agent.py already
uses for MockLoopSession, applied to RoomBridgeSession's pure pieces and to LiveKitBridgeManager's
task-scheduling/cancellation lifecycle via an injectable fake session factory.
"""

from __future__ import annotations

import asyncio
import time

import httpx
import pytest

from holos_media.livekit_bridge import LiveKitBridgeManager, RoomBridgeSession
from holos_media.providers.turn_detection import mock as turn_detection_mock

_TURN_LENGTH = turn_detection_mock._FRAMES_PER_TURN  # noqa: SLF001 - intentional, keeps the test honest
_FRAME = b"\x00\x00"


def _session() -> RoomBridgeSession:
    # rtc.Room() binds to the current thread's event loop at construction; a preceding async test can
    # leave this thread with none, so give the synchronous tests their own.
    asyncio.set_event_loop(asyncio.new_event_loop())
    return RoomBridgeSession("sip-room-1", "http://holos-java:8080")


def test_on_frame_returns_no_transcript_before_the_caller_s_turn_ends():
    session = _session()

    for sequence in range(_TURN_LENGTH - 1):
        assert session._on_frame(_FRAME, sequence) is None  # noqa: SLF001


def test_on_frame_returns_the_final_transcript_exactly_when_the_turn_ends():
    session = _session()

    for sequence in range(_TURN_LENGTH - 1):
        session._on_frame(_FRAME, sequence)  # noqa: SLF001

    transcript = session._on_frame(_FRAME, _TURN_LENGTH - 1)  # noqa: SLF001

    assert transcript == "mock final transcript"


@pytest.mark.asyncio
async def test_decide_posts_the_caller_text_to_javas_turns_endpoint_and_returns_the_reply_text():
    session = _session()
    received = {}

    def handler(request: httpx.Request) -> httpx.Response:
        received["url"] = str(request.url)
        received["body"] = request.read()
        return httpx.Response(200, json={"text": "Sure, here's your balance"})

    async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
        reply = await session._decide(client, "what is my balance")  # noqa: SLF001

    assert reply == "Sure, here's your balance"
    assert received["url"] == "http://holos-java:8080/api/v1/ai/sessions/sip-room-1/turns"
    assert b'"what is my balance"' in received["body"]


@pytest.mark.asyncio
async def test_decide_sends_the_service_api_key_header_when_configured():
    session = RoomBridgeSession("sip-room-1", "http://holos-java:8080", service_api_key="secret-key-123")
    received = {}

    def handler(request: httpx.Request) -> httpx.Response:
        received["header"] = request.headers.get("X-Service-Api-Key")
        return httpx.Response(200, json={"text": "ok"})

    async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
        await session._decide(client, "hello")  # noqa: SLF001

    assert received["header"] == "secret-key-123"


@pytest.mark.asyncio
async def test_decide_omits_the_service_api_key_header_when_not_configured():
    session = _session()
    received = {}

    def handler(request: httpx.Request) -> httpx.Response:
        received["header"] = request.headers.get("X-Service-Api-Key")
        return httpx.Response(200, json={"text": "ok"})

    async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
        await session._decide(client, "hello")  # noqa: SLF001

    assert received["header"] is None


@pytest.mark.asyncio
async def test_decide_returns_none_and_does_not_raise_when_java_is_unreachable():
    session = _session()

    def handler(request: httpx.Request) -> httpx.Response:
        raise httpx.ConnectError("connection refused", request=request)

    async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
        reply = await session._decide(client, "hello")  # noqa: SLF001

    assert reply is None


@pytest.mark.asyncio
async def test_decide_returns_none_on_a_non_success_status():
    session = _session()

    def handler(request: httpx.Request) -> httpx.Response:
        return httpx.Response(404)

    async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
        reply = await session._decide(client, "hello")  # noqa: SLF001

    assert reply is None


class _FakeSession:
    """Stands in for RoomBridgeSession in LiveKitBridgeManager tests: no real LiveKit connection,
    just enough shape (room_name, an awaitable run(), an awaitable close()) to prove the manager's
    own scheduling/cancellation/cleanup logic, independent of anything network-related."""

    def __init__(
        self,
        room_name: str,
        java_base_url: str,
        service_api_key: str = "",
        stt_provider: str = "mock",
        tts_provider: str = "mock",
    ) -> None:
        self.room_name = room_name
        self.java_base_url = java_base_url
        self.service_api_key = service_api_key
        self.stt_provider = stt_provider
        self.tts_provider = tts_provider
        self.closed = False
        self.ran = asyncio.Event()

    async def run(self) -> None:
        self.ran.set()
        try:
            await asyncio.sleep(3600)  # "connected and running" until cancelled, like a real room
        finally:
            pass

    async def close(self) -> None:
        self.closed = True


def test_join_schedules_the_session_and_leave_cancels_and_cleans_it_up():
    fake_sessions: dict[str, _FakeSession] = {}

    def factory(room_name: str, java_base_url: str, service_api_key: str = "", stt_provider: str = "mock", tts_provider: str = "mock") -> _FakeSession:
        session = _FakeSession(room_name, java_base_url)
        fake_sessions[room_name] = session
        return session

    manager = LiveKitBridgeManager(session_factory=factory)
    try:
        manager.join("sip-room-2", "http://holos-java:8080")
        _wait_until(lambda: "sip-room-2" in fake_sessions and fake_sessions["sip-room-2"].ran.is_set())
        assert "sip-room-2" in manager._sessions  # noqa: SLF001

        manager.leave("sip-room-2")
        _wait_until(lambda: fake_sessions["sip-room-2"].closed)
        _wait_until(lambda: "sip-room-2" not in manager._sessions)  # noqa: SLF001
    finally:
        manager._loop.call_soon_threadsafe(manager._loop.stop)  # noqa: SLF001


def test_joining_the_same_room_twice_is_a_noop_the_second_time():
    join_count = {"n": 0}
    fake_sessions: dict[str, _FakeSession] = {}

    def factory(room_name: str, java_base_url: str, service_api_key: str = "", stt_provider: str = "mock", tts_provider: str = "mock") -> _FakeSession:
        join_count["n"] += 1
        session = _FakeSession(room_name, java_base_url)
        fake_sessions[room_name] = session
        return session

    manager = LiveKitBridgeManager(session_factory=factory)
    try:
        manager.join("sip-room-3", "http://holos-java:8080")
        _wait_until(lambda: "sip-room-3" in fake_sessions and fake_sessions["sip-room-3"].ran.is_set())
        manager.join("sip-room-3", "http://holos-java:8080")
        assert join_count["n"] == 1
    finally:
        manager.leave("sip-room-3")
        _wait_until(lambda: fake_sessions["sip-room-3"].closed)
        manager._loop.call_soon_threadsafe(manager._loop.stop)  # noqa: SLF001


def test_leaving_a_room_never_joined_is_a_noop_not_an_error():
    manager = LiveKitBridgeManager(session_factory=_FakeSession)
    try:
        manager.leave("never-joined-room")
    finally:
        manager._loop.call_soon_threadsafe(manager._loop.stop)  # noqa: SLF001


def _wait_until(predicate, timeout: float = 2.0) -> None:
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        if predicate():
            return
        time.sleep(0.01)
    raise AssertionError("condition not met within timeout")
