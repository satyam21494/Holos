"""The MediaRuntime gRPC servicer: audio in, text out; text in, audio out.

Deliberately the only place this rule can be broken, so it is stated here as the thing to keep true
rather than assumed: this class never calls an LLM and never invokes a tool. Every decision about
what to say, whether to say it, or what to do next belongs to the Java control plane. See
docs/holos-rebuild-plan.md §7.

Provider construction resolves `StartSessionRequest.stt`/`.tts.provider` via
`holos_media.providers.factory` — real Sarvam/Deepgram adapters exist alongside the mocks; the
per-tenant market routing that decides *which* string the Java side sends
(`MediaRuntimeRealtimeSessionClient`) lives on the Java side, not here.
"""

from __future__ import annotations

import uuid
from dataclasses import dataclass, field

from holos_media.proto import media_pb2, media_pb2_grpc
from holos_media.providers.factory import create_stt_provider, create_tts_provider
from holos_media.providers.turn_detection.mock import MockTurnDetector


@dataclass
class _Session:
    call_id: str
    tenant_id: str
    stt: object
    tts: object
    turn_detector: MockTurnDetector = field(default_factory=MockTurnDetector)


class MediaRuntimeServicer(media_pb2_grpc.MediaRuntimeServicer):
    def __init__(self) -> None:
        self._sessions: dict[str, _Session] = {}
        # Constructed lazily, on the first JoinLiveKitRoom call, not here: holos_media.livekit_bridge
        # imports livekit/httpx, both only in the optional `telephony` extra (see that module's own
        # docstring) — importing it eagerly would make every MediaRuntimeServicer instantiation,
        # including a base install with no LiveKit use at all, depend on those packages.
        self._livekit_bridge_manager = None

    def StartSession(self, request, context):
        session_id = str(uuid.uuid4())
        self._sessions[session_id] = _Session(
            call_id=request.call_id,
            tenant_id=request.tenant_id,
            stt=create_stt_provider(request.stt.provider),
            tts=create_tts_provider(request.tts.provider),
        )
        return media_pb2.StartSessionResponse(session_id=session_id)

    def StreamAudio(self, request_iterator, context):
        for client_message in request_iterator:
            kind = client_message.WhichOneof("payload")
            if kind == "audio_frame":
                yield from self._handle_audio_frame(client_message.audio_frame)
            elif kind == "synthesize":
                yield from self._handle_synthesize(client_message.synthesize)
            # An empty ClientMessage (payload unset) is silently ignored rather than erroring: a
            # client speaking a future, additive version of this contract should degrade, not break.

    def EndSession(self, request, context):
        session = self._sessions.pop(request.session_id, None)
        if session is not None:
            session.stt.close()
            session.tts.close()
        return media_pb2.EndSessionResponse()

    def JoinLiveKitRoom(self, request, context):
        self._bridge_manager().join(
            request.room_name, request.java_base_url, request.service_api_key,
            request.stt_provider, request.tts_provider)
        return media_pb2.JoinLiveKitRoomResponse(joined=True)

    def LeaveLiveKitRoom(self, request, context):
        self._bridge_manager().leave(request.room_name)
        return media_pb2.LeaveLiveKitRoomResponse(left=True)

    def _bridge_manager(self):
        if self._livekit_bridge_manager is None:
            from holos_media.livekit_bridge import LiveKitBridgeManager

            self._livekit_bridge_manager = LiveKitBridgeManager()
        return self._livekit_bridge_manager

    def _handle_audio_frame(self, frame):
        session = self._sessions.get(frame.session_id)
        if session is None:
            yield media_pb2.MediaEvent(error=media_pb2.MediaError(
                message=f"Unknown session_id: {frame.session_id}", recoverable=False))
            return

        session.stt.feed(frame.pcm16, frame.sequence)
        session.turn_detector.on_frame(frame.pcm16, frame.sequence)

        partial = session.stt.poll_partial()
        if partial is not None:
            yield media_pb2.MediaEvent(partial_transcript=media_pb2.PartialTranscript(text=partial))

        final = session.stt.poll_final()
        if final is not None:
            text, confidence = final
            yield media_pb2.MediaEvent(
                final_transcript=media_pb2.FinalTranscript(text=text, confidence=confidence))

        if session.turn_detector.caller_finished():
            yield media_pb2.MediaEvent(turn_boundary=media_pb2.TurnBoundary(caller_finished=True))
            session.turn_detector.reset()

    def _handle_synthesize(self, synthesize_request):
        session = self._sessions.get(synthesize_request.session_id)
        if session is None:
            yield media_pb2.MediaEvent(error=media_pb2.MediaError(
                message=f"Unknown session_id: {synthesize_request.session_id}", recoverable=False))
            return

        chunks = list(session.tts.synthesize(synthesize_request.text))
        for index, chunk in enumerate(chunks):
            is_final = index == len(chunks) - 1
            yield media_pb2.MediaEvent(audio_out=media_pb2.AudioOut(pcm16=chunk, is_final_chunk=is_final))
