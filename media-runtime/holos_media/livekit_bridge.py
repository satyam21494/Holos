"""Bridges a LiveKit room's real audio to this app's own real orchestration engine.

Where `holos_media.livekit_agent` is a *connectivity proof* — it runs the entire mock
STT/turn-detection/TTS loop locally with no decision-making at all, deliberately not wired to the
Java control plane (see that module's own docstring) — this module is the real bridge: it still
only ever converts audio to text and text to audio, the exact boundary `MediaRuntimeServicer`
already enforces for every other call type (see docs/holos-rebuild-plan.md §7), but the "what to
say" decision is made by calling back into the Java control plane's own existing text-in/text-out
seat, `POST /api/v1/ai/sessions/{sessionId}/turns` — the same one Stage 7's chat channel already
uses — never decided here.

This exists because LiveKit's Java SDK is control-plane only (rooms, tokens, webhooks), not an
audio-capable RTC client — Java cannot capture a LiveKit caller's audio itself the way it reads a
Twilio/Exotel WebSocket, so the media runtime becomes the room participant on Java's behalf. See
`proto/media.proto`'s `JoinLiveKitRoom` javadoc for the full reasoning.

`livekit`/`httpx` are imported lazily by callers (see `MediaRuntimeServicer`'s own lazy
construction), not at this module's own top level in a way that would matter — this module itself
is only ever imported when a `JoinLiveKitRoom`/`LeaveLiveKitRoom` call actually arrives, so a base
install without the `telephony` extra never pays this import cost.
"""

from __future__ import annotations

import asyncio
import concurrent.futures
import logging
import os
import threading

import httpx
from livekit import api, rtc

from holos_media.providers.factory import create_stt_provider, create_tts_provider, create_turn_detector
from holos_media.providers.turn_detection.barge_in import BargeInGate

logger = logging.getLogger(__name__)

# Matches holos_media.livekit_agent's own convention (see that module for why).
SAMPLE_RATE = 16000
NUM_CHANNELS = 1

# Matches infra/livekit/config.yaml's committed dev-only key (see that file's own comment for why
# it must be 32+ characters and why it is still safe to commit).
_DEV_API_SECRET = "3f9c2a7e5b1d4f6890c3a2e7b5d1f4a6c9e2b7d5f1a4c6e9b2d7f5a1c4e6b9d2"


def _pcm16_to_frame(chunk: bytes) -> rtc.AudioFrame:
    samples_per_channel = len(chunk) // 2  # 2 bytes per int16 sample
    frame = rtc.AudioFrame.create(SAMPLE_RATE, NUM_CHANNELS, samples_per_channel)
    memoryview(frame.data).cast("B")[:] = chunk
    return frame


async def _wait_for_remote_audio_track(room: rtc.Room) -> rtc.RemoteAudioTrack:
    while True:
        for participant in room.remote_participants.values():
            for publication in participant.track_publications.values():
                if publication.kind == rtc.TrackKind.KIND_AUDIO and publication.subscribed:
                    return publication.track
        logger.info("waiting for a remote participant's audio track in room %s", room.name)
        await asyncio.sleep(0.5)


class RoomBridgeSession:
    """One LiveKit room's audio bridge: caller audio -> STT/turn-detection -> Java's own `/turns`
    endpoint for the actual decision -> TTS -> published back into the room.

    Pure-enough logic split from the LiveKit I/O only where it matters for testability: `_on_frame`
    is unit-testable without a running room, the same "test the loop, not the transport" split
    `MediaRuntimeServicer`/`livekit_agent.MockLoopSession` already use.
    """

    def __init__(
        self,
        room_name: str,
        java_base_url: str,
        service_api_key: str = "",
        stt_provider: str = "mock",
        tts_provider: str = "mock",
    ) -> None:
        self.room_name = room_name
        self.java_base_url = java_base_url.rstrip("/")
        # The ServiceApiKeyAuthenticationFilter mechanism every other machine-to-machine caller in
        # this codebase already uses — see proto/media.proto's JoinLiveKitRoomRequest.service_api_key
        # javadoc for why this is the right one to reuse rather than inventing a second. Empty when
        # agent.security.enabled is false or no service key is configured; the header is simply
        # omitted in that case, matching the filter's own "off unless configured" default.
        self.service_api_key = service_api_key
        self.stt = create_stt_provider(stt_provider, sample_rate=SAMPLE_RATE)
        self.turn_detector = create_turn_detector(stt_provider, sample_rate=SAMPLE_RATE)
        self.tts = create_tts_provider(tts_provider, sample_rate=SAMPLE_RATE)
        self.room = rtc.Room()
        self.barge_in = BargeInGate.from_env()
        self._reply_task: asyncio.Task | None = None
        self._audible = False

    def _on_frame(self, pcm16: bytes, sequence: int) -> str | None:
        """Feeds one inbound frame. Returns the caller's final transcript once their turn ends and
        one is available; `None` otherwise.

        Blocking for a real (non-mock) STT provider — `poll_final` makes a real network call once
        enough audio has accumulated (see e.g. `SarvamSttProvider`'s own docstring) — so `run()`
        always calls this via `asyncio.to_thread`, never directly on the shared bridge event loop.
        Cheap and effectively synchronous for the mock, so the thread-pool hop costs nothing that
        matters there.
        """
        self.stt.feed(pcm16, sequence)
        self.turn_detector.on_frame(pcm16, sequence)
        partial = self.stt.poll_partial()
        if partial and hasattr(self.turn_detector, "set_transcript_hint"):
            self.turn_detector.set_transcript_hint(partial)
        if not self.turn_detector.caller_finished():
            return None
        final = self.stt.poll_final()
        self.turn_detector.reset()
        if final is None:
            return None
        text, _confidence = final
        return text

    async def _decide(self, http_client: httpx.AsyncClient, caller_text: str) -> str | None:
        """The one call in this module that reaches a decision — and it does not make one itself,
        it asks Java for one, exactly like `MediaRuntimeServicer` never calls an LLM either."""
        url = f"{self.java_base_url}/api/v1/ai/sessions/{self.room_name}/turns"
        headers = {"X-Service-Api-Key": self.service_api_key} if self.service_api_key else {}
        try:
            response = await http_client.post(url, json={"text": caller_text}, headers=headers)
            response.raise_for_status()
            return response.json().get("text")
        except httpx.HTTPError as exc:
            logger.error("Failed to get a turn decision from Java for room %s: %s", self.room_name, exc)
            return None

    async def run(self) -> None:
        token = (
            api.AccessToken(
                os.environ.get("LIVEKIT_API_KEY", "devkey"),
                os.environ.get("LIVEKIT_API_SECRET", _DEV_API_SECRET),
            )
            .with_identity("holos-livekit-agent")
            .with_name("Holos Agent")
            .with_grants(api.VideoGrants(room_join=True, room=self.room_name, agent=True))
            .to_jwt()
        )
        url = os.environ.get("LIVEKIT_URL", "ws://localhost:7880")
        await self.room.connect(url, token, options=rtc.RoomOptions(auto_subscribe=True))
        logger.info("bridge joined LiveKit room %s as %s", self.room_name, self.room.local_participant.identity)

        source = rtc.AudioSource(SAMPLE_RATE, NUM_CHANNELS)
        reply_track = rtc.LocalAudioTrack.create_audio_track("holos-agent-voice", source)
        publish_options = rtc.TrackPublishOptions()
        publish_options.source = rtc.TrackSource.SOURCE_MICROPHONE
        await self.room.local_participant.publish_track(reply_track, publish_options)

        track = await _wait_for_remote_audio_track(self.room)
        stream = rtc.AudioStream.from_track(track=track, sample_rate=SAMPLE_RATE, num_channels=NUM_CHANNELS)

        try:
            async with httpx.AsyncClient(timeout=10.0) as http_client:
                sequence = 0
                async for event in stream:
                    sequence += 1
                    # asyncio.to_thread, not a direct call: a real STT provider's poll_final blocks
                    # on a network request, and this loop shares one event loop across every room
                    # LiveKitBridgeManager is bridging — blocking it here would stall all of them.
                    final_text = await asyncio.to_thread(self._on_frame, bytes(event.frame.data), sequence)
                    # Inbound audio keeps being read while the agent speaks (the reply runs in its own
                    # task), which is what makes it possible to notice the caller talking over it.
                    if self.barge_in.should_interrupt(self.turn_detector, self._audible):
                        logger.info("caller barged in on room %s; stopping playback", self.room_name)
                        await self._interrupt(source)
                    if final_text is None:
                        continue
                    logger.info("caller turn finished in room %s, asking Java for a reply", self.room_name)
                    await self._interrupt(source)
                    self._reply_task = asyncio.create_task(self._reply(http_client, source, final_text))
        finally:
            await stream.aclose()

    async def _reply(self, http_client, source, caller_text: str) -> None:
        reply_text = await self._decide(http_client, caller_text)
        if not reply_text:
            return
        # Same reasoning as the inbound loop: a real TTS provider's synthesize() blocks on a network request.
        chunks = await asyncio.to_thread(lambda: list(self.tts.synthesize(reply_text)))
        self._audible = True
        try:
            for chunk in chunks:
                await source.capture_frame(_pcm16_to_frame(chunk))
        finally:
            self._audible = False

    async def _interrupt(self, source) -> None:
        """Cancels any reply in flight and drops audio already queued to the caller."""
        task, self._reply_task = self._reply_task, None
        if task is not None and not task.done():
            task.cancel()
            try:
                await task
            except asyncio.CancelledError:
                pass
        self._audible = False
        clear = getattr(source, "clear_queue", None)
        if clear is not None:
            clear()

    async def close(self) -> None:
        self.stt.close()
        self.tts.close()
        try:
            await self.room.disconnect()
        except Exception:
            logger.warning("Error disconnecting from LiveKit room %s", self.room_name, exc_info=True)


class LiveKitBridgeManager:
    """Owns one dedicated background asyncio event loop for the process so
    `MediaRuntimeServicer`'s synchronous gRPC handlers (`JoinLiveKitRoom`/`LeaveLiveKitRoom`, which
    run on gRPC's own `ThreadPoolExecutor`) can schedule and cancel this module's async LiveKit room
    work without turning the whole gRPC server async. Rooms are cheap asyncio tasks on this one
    loop, not one thread each.
    """

    def __init__(self, session_factory=RoomBridgeSession) -> None:
        # session_factory is overridable so tests can exercise the join/leave/cleanup lifecycle
        # (task scheduling, cancellation, dict bookkeeping) without a real LiveKit server to connect
        # to — the same "test the loop, not the transport" split used throughout this package.
        self._session_factory = session_factory
        self._loop = asyncio.new_event_loop()
        self._thread = threading.Thread(target=self._loop.run_forever, name="livekit-bridge-loop", daemon=True)
        self._thread.start()
        self._sessions: dict[str, concurrent.futures.Future] = {}
        self._lock = threading.Lock()

    def join(
        self,
        room_name: str,
        java_base_url: str,
        service_api_key: str = "",
        stt_provider: str = "mock",
        tts_provider: str = "mock",
    ) -> None:
        with self._lock:
            if room_name in self._sessions:
                logger.warning("Already bridging LiveKit room %s; ignoring duplicate join", room_name)
                return
            # session_factory (RoomBridgeSession's own __init__) is called from inside
            # _create_and_run, on the bridge loop's own thread, not here on whichever gRPC
            # ThreadPoolExecutor thread called join() — rtc.Room() binds itself to the current
            # thread's running asyncio loop at construction time (via asyncio.get_event_loop()),
            # and a gRPC handler thread has none, so constructing it here would raise
            # "There is no current event loop in thread ...", found only by running this against a
            # real gRPC server, not by writing the code.
            future = asyncio.run_coroutine_threadsafe(
                self._create_and_run(room_name, java_base_url, service_api_key, stt_provider, tts_provider),
                self._loop)
            self._sessions[room_name] = future

    def leave(self, room_name: str) -> None:
        with self._lock:
            future = self._sessions.pop(room_name, None)
        if future is not None:
            future.cancel()

    async def _create_and_run(
        self, room_name: str, java_base_url: str, service_api_key: str, stt_provider: str, tts_provider: str
    ) -> None:
        session = self._session_factory(room_name, java_base_url, service_api_key, stt_provider, tts_provider)
        try:
            await session.run()
        except asyncio.CancelledError:
            pass
        except Exception:
            logger.exception("LiveKit room bridge for %s ended with an error", room_name)
        finally:
            with self._lock:
                self._sessions.pop(room_name, None)
            await session.close()
