import asyncio

import pytest

from holos_media.lab import Segment, silence, tone
from holos_media.livekit_bridge import RoomBridgeSession
from holos_media.providers.turn_detection.barge_in import BargeInGate
from holos_media.providers.turn_detection.vad import EnergyVadTurnDetector, VadConfig

FRAME_MS = 20


def feed(detector, audio: bytes) -> None:
    step = 16000 * FRAME_MS // 1000 * 2
    for seq, start in enumerate(range(0, len(audio) - step + 1, step)):
        detector.on_frame(audio[start:start + step], seq)


def test_gate_interrupts_only_after_a_sustained_run_of_speech_while_the_agent_is_audible():
    detector = EnergyVadTurnDetector(VadConfig())
    feed(detector, silence(1000))
    gate = BargeInGate(250)
    feed(detector, tone(100, 4000))
    assert not gate.should_interrupt(detector, agent_audible=True)  # a cough-length burst
    feed(detector, tone(200, 4000))
    assert gate.should_interrupt(detector, agent_audible=True)
    assert not gate.should_interrupt(detector, agent_audible=False)  # nothing to interrupt


def test_a_pause_resets_the_run_so_two_short_bursts_do_not_add_up():
    detector = EnergyVadTurnDetector(VadConfig())
    feed(detector, silence(1000))
    feed(detector, tone(160, 4000))
    feed(detector, silence(60))
    feed(detector, tone(160, 4000))
    assert not BargeInGate(250).should_interrupt(detector, True)


def test_gate_configuration_is_validated():
    assert BargeInGate.from_env({"HOLOS_BARGE_IN_MS": "400"}).min_speech_ms == 400
    for bad in ("soon", "-1", "0"):
        with pytest.raises(ValueError):
            BargeInGate.from_env({"HOLOS_BARGE_IN_MS": bad})


def test_a_finished_sentence_ends_the_turn_sooner_and_a_trailing_thought_waits_longer():
    base = EnergyVadTurnDetector(VadConfig(end_silence_ms=700))
    done, trailing = EnergyVadTurnDetector(VadConfig(end_silence_ms=700)), EnergyVadTurnDetector(VadConfig(end_silence_ms=700))
    done.set_transcript_hint("I would like to block my card.")
    trailing.set_transcript_hint("I would like to block my card and")
    assert done.effective_end_silence_ms < base.effective_end_silence_ms < trailing.effective_end_silence_ms
    speech, quiet = tone(800, 4000), silence(1500)
    for det, expect_ended_at_500ms in ((done, True), (trailing, False)):
        feed(det, silence(300)); feed(det, speech); feed(det, quiet[: 16000 * 500 // 1000 * 2])
        assert det.caller_finished() is expect_ended_at_500ms


def test_the_hint_is_cleared_for_the_next_turn():
    detector = EnergyVadTurnDetector(VadConfig())
    detector.set_transcript_hint("done.")
    detector.reset()
    assert detector.effective_end_silence_ms == detector.config.end_silence_ms


class FakeSource:
    def __init__(self) -> None:
        self.frames = 0
        self.cleared = 0

    async def capture_frame(self, frame) -> None:
        self.frames += 1
        await asyncio.sleep(0.01)

    def clear_queue(self) -> None:
        self.cleared += 1


@pytest.mark.asyncio
async def test_interrupting_stops_a_reply_mid_playback_and_clears_queued_audio(monkeypatch):
    session = RoomBridgeSession("room-x", "http://java")
    monkeypatch.setattr("holos_media.livekit_bridge._pcm16_to_frame", lambda chunk: chunk)

    async def decide(_client, _text):
        return "a long answer"

    session._decide = decide  # noqa: SLF001
    session.tts.synthesize = lambda text: [b"\x00\x00" * 160 for _ in range(200)]  # noqa: SLF001
    source = FakeSource()
    session._reply_task = asyncio.create_task(session._reply(None, source, "hi"))  # noqa: SLF001
    await asyncio.sleep(0.1)
    assert session._audible and source.frames > 0  # noqa: SLF001
    played = source.frames
    await session._interrupt(source)  # noqa: SLF001
    await asyncio.sleep(0.1)
    assert not session._audible  # noqa: SLF001
    assert source.cleared == 1
    assert source.frames <= played + 1  # nothing keeps playing after the interrupt
    assert source.frames < 200
