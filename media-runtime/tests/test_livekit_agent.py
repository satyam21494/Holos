"""Exercises MockLoopSession directly, not through a live LiveKit room — this is the same "test the
loop, not the transport" split test_session.py uses for the gRPC servicer, applied here since a real
LiveKit connection needs a running server this test suite does not stand up.
"""

from __future__ import annotations

from holos_media.livekit_agent import MockLoopSession
from holos_media.providers.stt.mock import MockSttProvider
from holos_media.providers.turn_detection import mock as turn_detection_mock

_TURN_LENGTH = turn_detection_mock._FRAMES_PER_TURN  # noqa: SLF001 - intentional, keeps the test honest
_FRAME = b"\x00\x00"


def test_no_reply_before_the_caller_s_turn_ends():
    session = MockLoopSession()

    for sequence in range(_TURN_LENGTH - 1):
        assert session.on_frame(_FRAME, sequence) is None


def test_reply_chunks_arrive_exactly_when_the_turn_ends():
    session = MockLoopSession()

    for sequence in range(_TURN_LENGTH - 1):
        session.on_frame(_FRAME, sequence)

    reply = session.on_frame(_FRAME, _TURN_LENGTH - 1)

    assert reply is not None
    assert len(reply) > 0
    assert all(isinstance(chunk, bytes) for chunk in reply)


def test_turn_detector_resets_so_a_second_turn_can_complete_too():
    session = MockLoopSession()

    for sequence in range(_TURN_LENGTH):
        session.on_frame(_FRAME, sequence)
    assert session.turn_detector._frame_count == 0  # noqa: SLF001 - confirms reset happened

    # The mock STT already emitted its one-shot final transcript during the first turn (see
    # MockSttProvider: FRAMES_UNTIL_FINAL fires once, ever), so a second turn's frames advance the
    # turn detector correctly but the mock has nothing further to report - this asserts that
    # honestly rather than asserting a second reply the mock provider was never going to produce.
    for sequence in range(_TURN_LENGTH):
        second_reply = session.on_frame(_FRAME, _TURN_LENGTH + sequence)
    assert second_reply is None


def test_mock_stt_only_ever_reports_one_final_transcript():
    # Documents an existing constraint of MockSttProvider (not something this module changes):
    # useful to know when reading the "no second reply" assertion above.
    stt = MockSttProvider()
    for sequence in range(MockSttProvider.FRAMES_UNTIL_FINAL):
        stt.feed(_FRAME, sequence)
    assert stt.poll_final() is not None
    stt.feed(_FRAME, MockSttProvider.FRAMES_UNTIL_FINAL)
    assert stt.poll_final() is None
