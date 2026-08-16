"""Exercises MediaRuntimeServicer over a real gRPC connection, not by calling the class directly —
so what is actually proved is the wire contract, not just the Python logic behind it.
"""

from __future__ import annotations

from holos_media.proto import media_pb2, media_pb2_grpc


def start_session(channel, call_id="call-1", tenant_id="metro-power"):
    stub = media_pb2_grpc.MediaRuntimeStub(channel)
    response = stub.StartSession(media_pb2.StartSessionRequest(
        call_id=call_id,
        tenant_id=tenant_id,
        stt=media_pb2.ProviderBinding(provider="mock"),
        tts=media_pb2.ProviderBinding(provider="mock"),
    ))
    return stub, response.session_id


def audio_frame_messages(session_id, count):
    for sequence in range(count):
        yield media_pb2.ClientMessage(audio_frame=media_pb2.AudioFrame(
            session_id=session_id, pcm16=b"\x00\x00", sequence=sequence))


def test_start_session_returns_a_usable_session_id(grpc_channel):
    _, session_id = start_session(grpc_channel)

    assert session_id
    assert len(session_id) > 0


def test_streaming_audio_below_the_turn_threshold_yields_no_turn_boundary(grpc_channel):
    stub, session_id = start_session(grpc_channel)

    events = list(stub.StreamAudio(audio_frame_messages(session_id, count=2)))

    assert not any(event.WhichOneof("event") == "turn_boundary" for event in events)


def test_streaming_enough_audio_yields_a_final_transcript_and_a_turn_boundary(grpc_channel):
    # MockSttProvider finalises at 3 frames, MockTurnDetector at 5 — 5 frames exercises both.
    stub, session_id = start_session(grpc_channel)

    events = list(stub.StreamAudio(audio_frame_messages(session_id, count=5)))

    finals = [e.final_transcript for e in events if e.WhichOneof("event") == "final_transcript"]
    turn_boundaries = [e.turn_boundary for e in events if e.WhichOneof("event") == "turn_boundary"]

    assert len(finals) == 1
    assert finals[0].text == "mock final transcript"
    assert finals[0].confidence == 1.0
    assert len(turn_boundaries) == 1
    assert turn_boundaries[0].caller_finished is True


def test_an_unknown_session_id_reports_a_recoverable_error_not_a_crash(grpc_channel):
    stub = media_pb2_grpc.MediaRuntimeStub(grpc_channel)

    events = list(stub.StreamAudio(audio_frame_messages("does-not-exist", count=1)))

    assert len(events) == 1
    assert events[0].WhichOneof("event") == "error"
    assert "does-not-exist" in events[0].error.message


def test_a_synthesize_request_yields_audio_chunks_with_the_last_marked_final(grpc_channel):
    stub, session_id = start_session(grpc_channel)

    messages = [media_pb2.ClientMessage(synthesize=media_pb2.SynthesizeText(
        session_id=session_id, text="thank you, I have submitted your reading"))]
    events = list(stub.StreamAudio(iter(messages)))

    audio_events = [e.audio_out for e in events if e.WhichOneof("event") == "audio_out"]
    assert len(audio_events) == 3
    assert [chunk.is_final_chunk for chunk in audio_events] == [False, False, True]


def test_ending_a_session_makes_its_id_unknown_to_a_later_stream(grpc_channel):
    stub, session_id = start_session(grpc_channel)

    stub.EndSession(media_pb2.EndSessionRequest(session_id=session_id))
    events = list(stub.StreamAudio(audio_frame_messages(session_id, count=1)))

    assert events[0].WhichOneof("event") == "error"
