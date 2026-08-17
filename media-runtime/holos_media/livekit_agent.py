"""A LiveKit room participant proving LiveKit connectivity end to end.

This is a connectivity proof for the Stage 6 "SIP trunking via LiveKit Agents" item, not the final
architecture. It reuses this service's own existing mock STT/turn-detection/TTS providers — the same
classes `MediaRuntimeServicer` already drives for the Twilio-sourced gRPC path — to prove that a
Python process can join a LiveKit room, read a remote participant's real audio, and publish audio
back, all with the exact plumbing a real STT/TTS provider would need.

Deliberately NOT using the high-level `livekit-agents` AgentSession/worker-dispatch framework: that
framework assumes an LLM lives in the agent process, and in this codebase every decision — what to
say, whether to say it, what to do next — belongs to the Java control plane (see
docs/holos-rebuild-plan.md §7). The low-level `livekit.rtc` room/track API used here is the right
altitude for a component whose only job is audio in, audio out.

Deliberately NOT wired to the Java control plane yet. A real SIP call needs Java to learn the call
exists before any decision-making can happen — today Java only ever reaches out to this service via
gRPC (`MediaRuntimeServicer.StartSession`), so a LiveKit-native SIP call inverts that: something has
to notify Java a new call has arrived. That bridge is separate, later work, named here rather than
guessed at.
"""

from __future__ import annotations

import asyncio
import logging
import os

from livekit import api, rtc

from holos_media.providers.stt.mock import MockSttProvider
from holos_media.providers.tts.mock import MockTtsProvider
from holos_media.providers.turn_detection.mock import MockTurnDetector

logger = logging.getLogger(__name__)

# Matches the PCM16 mono convention MockTtsProvider/MockSttProvider already assume (see
# providers/tts/mock.py's own "10ms of silence at 16kHz mono" comment). AudioStream.from_track
# resamples the room's native WebRTC audio (typically 48kHz) down to this rate.
SAMPLE_RATE = 16000
NUM_CHANNELS = 1


class MockLoopSession:
    """Drives one caller's audio through the existing mock STT -> turn-detection -> TTS loop.

    Pure logic with no LiveKit dependency, so it is unit-testable without a running server — the
    same "test the loop, not the transport" split `MediaRuntimeServicer` already uses.
    """

    def __init__(self) -> None:
        self.stt = MockSttProvider()
        self.turn_detector = MockTurnDetector()
        self.tts = MockTtsProvider()

    def on_frame(self, pcm16: bytes, sequence: int) -> list[bytes] | None:
        """Feeds one inbound frame. Returns synthesized reply chunks once the caller's turn ends
        and a final transcript is available; `None` otherwise."""
        self.stt.feed(pcm16, sequence)
        self.turn_detector.on_frame(pcm16, sequence)
        if not self.turn_detector.caller_finished():
            return None

        final = self.stt.poll_final()
        self.turn_detector.reset()
        if final is None:
            return None

        text, _confidence = final
        return list(self.tts.synthesize(text))


def _pcm16_to_frame(chunk: bytes) -> rtc.AudioFrame:
    samples_per_channel = len(chunk) // 2  # 2 bytes per int16 sample
    frame = rtc.AudioFrame.create(SAMPLE_RATE, NUM_CHANNELS, samples_per_channel)
    # frame.data is an int16-shaped buffer (itemsize 2), not raw bytes (itemsize 1) — casting to
    # 'B' reinterprets it as flat bytes so the raw PCM16 chunk can be copied in directly without
    # unpacking it into individual samples first.
    memoryview(frame.data).cast("B")[:] = chunk
    return frame


async def _wait_for_remote_audio_track(room: rtc.Room) -> rtc.RemoteAudioTrack:
    while True:
        for participant in room.remote_participants.values():
            for publication in participant.track_publications.values():
                if publication.kind == rtc.TrackKind.KIND_AUDIO and publication.subscribed:
                    return publication.track
        logger.info("waiting for a remote participant's audio track")
        await asyncio.sleep(0.5)


async def run_agent(url: str, api_key: str, api_secret: str, room_name: str) -> None:
    """Joins `room_name`, waits for the first remote participant's audio track, and runs the mock
    STT/turn-detection/TTS loop against it for as long as the room stays connected."""
    token = (
        api.AccessToken(api_key, api_secret)
        .with_identity("holos-livekit-agent")
        .with_name("Holos Agent")
        .with_grants(api.VideoGrants(room_join=True, room=room_name, agent=True))
        .to_jwt()
    )

    room = rtc.Room()
    await room.connect(url, token, options=rtc.RoomOptions(auto_subscribe=True))
    logger.info("connected to room %s as %s", room.name, room.local_participant.identity)

    source = rtc.AudioSource(SAMPLE_RATE, NUM_CHANNELS)
    reply_track = rtc.LocalAudioTrack.create_audio_track("holos-agent-voice", source)
    publish_options = rtc.TrackPublishOptions()
    publish_options.source = rtc.TrackSource.SOURCE_MICROPHONE
    await room.local_participant.publish_track(reply_track, publish_options)
    logger.info("published reply track")

    track = await _wait_for_remote_audio_track(room)
    stream = rtc.AudioStream.from_track(track=track, sample_rate=SAMPLE_RATE, num_channels=NUM_CHANNELS)
    logger.info("subscribed to remote audio track %s", track.sid)

    session = MockLoopSession()
    sequence = 0
    try:
        async for event in stream:
            sequence += 1
            reply_chunks = session.on_frame(bytes(event.frame.data), sequence)
            if not reply_chunks:
                continue
            logger.info("caller turn finished, publishing %d reply chunk(s)", len(reply_chunks))
            for chunk in reply_chunks:
                await source.capture_frame(_pcm16_to_frame(chunk))
    finally:
        await stream.aclose()
        await room.disconnect()


_DEV_API_SECRET = "3f9c2a7e5b1d4f6890c3a2e7b5d1f4a6c9e2b7d5f1a4c6e9b2d7f5a1c4e6b9d2"


def main() -> None:
    logging.basicConfig(level=logging.INFO)
    asyncio.run(run_agent(
        url=os.environ.get("LIVEKIT_URL", "ws://localhost:7880"),
        api_key=os.environ.get("LIVEKIT_API_KEY", "devkey"),
        # Matches infra/livekit/config.yaml's committed dev-only key — see that file's own comment
        # for why it must be 32+ characters and why it is still safe to commit.
        api_secret=os.environ.get("LIVEKIT_API_SECRET", _DEV_API_SECRET),
        room_name=os.environ.get("LIVEKIT_ROOM", "holos-dev-room"),
    ))


if __name__ == "__main__":
    main()
