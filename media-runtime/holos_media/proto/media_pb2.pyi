from google.protobuf.internal import containers as _containers
from google.protobuf import descriptor as _descriptor
from google.protobuf import message as _message
from collections.abc import Mapping as _Mapping
from typing import ClassVar as _ClassVar, Optional as _Optional, Union as _Union

DESCRIPTOR: _descriptor.FileDescriptor

class StartSessionRequest(_message.Message):
    __slots__ = ("call_id", "tenant_id", "stt", "tts", "language_hint")
    CALL_ID_FIELD_NUMBER: _ClassVar[int]
    TENANT_ID_FIELD_NUMBER: _ClassVar[int]
    STT_FIELD_NUMBER: _ClassVar[int]
    TTS_FIELD_NUMBER: _ClassVar[int]
    LANGUAGE_HINT_FIELD_NUMBER: _ClassVar[int]
    call_id: str
    tenant_id: str
    stt: ProviderBinding
    tts: ProviderBinding
    language_hint: str
    def __init__(self, call_id: _Optional[str] = ..., tenant_id: _Optional[str] = ..., stt: _Optional[_Union[ProviderBinding, _Mapping]] = ..., tts: _Optional[_Union[ProviderBinding, _Mapping]] = ..., language_hint: _Optional[str] = ...) -> None: ...

class StartSessionResponse(_message.Message):
    __slots__ = ("session_id",)
    SESSION_ID_FIELD_NUMBER: _ClassVar[int]
    session_id: str
    def __init__(self, session_id: _Optional[str] = ...) -> None: ...

class ProviderBinding(_message.Message):
    __slots__ = ("provider", "config")
    class ConfigEntry(_message.Message):
        __slots__ = ("key", "value")
        KEY_FIELD_NUMBER: _ClassVar[int]
        VALUE_FIELD_NUMBER: _ClassVar[int]
        key: str
        value: str
        def __init__(self, key: _Optional[str] = ..., value: _Optional[str] = ...) -> None: ...
    PROVIDER_FIELD_NUMBER: _ClassVar[int]
    CONFIG_FIELD_NUMBER: _ClassVar[int]
    provider: str
    config: _containers.ScalarMap[str, str]
    def __init__(self, provider: _Optional[str] = ..., config: _Optional[_Mapping[str, str]] = ...) -> None: ...

class ClientMessage(_message.Message):
    __slots__ = ("audio_frame", "synthesize")
    AUDIO_FRAME_FIELD_NUMBER: _ClassVar[int]
    SYNTHESIZE_FIELD_NUMBER: _ClassVar[int]
    audio_frame: AudioFrame
    synthesize: SynthesizeText
    def __init__(self, audio_frame: _Optional[_Union[AudioFrame, _Mapping]] = ..., synthesize: _Optional[_Union[SynthesizeText, _Mapping]] = ...) -> None: ...

class AudioFrame(_message.Message):
    __slots__ = ("session_id", "pcm16", "sequence")
    SESSION_ID_FIELD_NUMBER: _ClassVar[int]
    PCM16_FIELD_NUMBER: _ClassVar[int]
    SEQUENCE_FIELD_NUMBER: _ClassVar[int]
    session_id: str
    pcm16: bytes
    sequence: int
    def __init__(self, session_id: _Optional[str] = ..., pcm16: _Optional[bytes] = ..., sequence: _Optional[int] = ...) -> None: ...

class SynthesizeText(_message.Message):
    __slots__ = ("session_id", "text")
    SESSION_ID_FIELD_NUMBER: _ClassVar[int]
    TEXT_FIELD_NUMBER: _ClassVar[int]
    session_id: str
    text: str
    def __init__(self, session_id: _Optional[str] = ..., text: _Optional[str] = ...) -> None: ...

class MediaEvent(_message.Message):
    __slots__ = ("partial_transcript", "final_transcript", "turn_boundary", "barge_in", "audio_out", "error")
    PARTIAL_TRANSCRIPT_FIELD_NUMBER: _ClassVar[int]
    FINAL_TRANSCRIPT_FIELD_NUMBER: _ClassVar[int]
    TURN_BOUNDARY_FIELD_NUMBER: _ClassVar[int]
    BARGE_IN_FIELD_NUMBER: _ClassVar[int]
    AUDIO_OUT_FIELD_NUMBER: _ClassVar[int]
    ERROR_FIELD_NUMBER: _ClassVar[int]
    partial_transcript: PartialTranscript
    final_transcript: FinalTranscript
    turn_boundary: TurnBoundary
    barge_in: BargeIn
    audio_out: AudioOut
    error: MediaError
    def __init__(self, partial_transcript: _Optional[_Union[PartialTranscript, _Mapping]] = ..., final_transcript: _Optional[_Union[FinalTranscript, _Mapping]] = ..., turn_boundary: _Optional[_Union[TurnBoundary, _Mapping]] = ..., barge_in: _Optional[_Union[BargeIn, _Mapping]] = ..., audio_out: _Optional[_Union[AudioOut, _Mapping]] = ..., error: _Optional[_Union[MediaError, _Mapping]] = ...) -> None: ...

class PartialTranscript(_message.Message):
    __slots__ = ("text",)
    TEXT_FIELD_NUMBER: _ClassVar[int]
    text: str
    def __init__(self, text: _Optional[str] = ...) -> None: ...

class FinalTranscript(_message.Message):
    __slots__ = ("text", "confidence")
    TEXT_FIELD_NUMBER: _ClassVar[int]
    CONFIDENCE_FIELD_NUMBER: _ClassVar[int]
    text: str
    confidence: float
    def __init__(self, text: _Optional[str] = ..., confidence: _Optional[float] = ...) -> None: ...

class TurnBoundary(_message.Message):
    __slots__ = ("caller_finished",)
    CALLER_FINISHED_FIELD_NUMBER: _ClassVar[int]
    caller_finished: bool
    def __init__(self, caller_finished: _Optional[bool] = ...) -> None: ...

class BargeIn(_message.Message):
    __slots__ = ("at_frame",)
    AT_FRAME_FIELD_NUMBER: _ClassVar[int]
    at_frame: int
    def __init__(self, at_frame: _Optional[int] = ...) -> None: ...

class AudioOut(_message.Message):
    __slots__ = ("pcm16", "is_final_chunk")
    PCM16_FIELD_NUMBER: _ClassVar[int]
    IS_FINAL_CHUNK_FIELD_NUMBER: _ClassVar[int]
    pcm16: bytes
    is_final_chunk: bool
    def __init__(self, pcm16: _Optional[bytes] = ..., is_final_chunk: _Optional[bool] = ...) -> None: ...

class MediaError(_message.Message):
    __slots__ = ("message", "recoverable")
    MESSAGE_FIELD_NUMBER: _ClassVar[int]
    RECOVERABLE_FIELD_NUMBER: _ClassVar[int]
    message: str
    recoverable: bool
    def __init__(self, message: _Optional[str] = ..., recoverable: _Optional[bool] = ...) -> None: ...

class EndSessionRequest(_message.Message):
    __slots__ = ("session_id",)
    SESSION_ID_FIELD_NUMBER: _ClassVar[int]
    session_id: str
    def __init__(self, session_id: _Optional[str] = ...) -> None: ...

class EndSessionResponse(_message.Message):
    __slots__ = ()
    def __init__(self) -> None: ...

class JoinLiveKitRoomRequest(_message.Message):
    __slots__ = ("room_name", "java_base_url", "service_api_key", "stt_provider", "tts_provider")
    ROOM_NAME_FIELD_NUMBER: _ClassVar[int]
    JAVA_BASE_URL_FIELD_NUMBER: _ClassVar[int]
    SERVICE_API_KEY_FIELD_NUMBER: _ClassVar[int]
    STT_PROVIDER_FIELD_NUMBER: _ClassVar[int]
    TTS_PROVIDER_FIELD_NUMBER: _ClassVar[int]
    room_name: str
    java_base_url: str
    service_api_key: str
    stt_provider: str
    tts_provider: str
    def __init__(self, room_name: _Optional[str] = ..., java_base_url: _Optional[str] = ..., service_api_key: _Optional[str] = ..., stt_provider: _Optional[str] = ..., tts_provider: _Optional[str] = ...) -> None: ...

class JoinLiveKitRoomResponse(_message.Message):
    __slots__ = ("joined",)
    JOINED_FIELD_NUMBER: _ClassVar[int]
    joined: bool
    def __init__(self, joined: _Optional[bool] = ...) -> None: ...

class LeaveLiveKitRoomRequest(_message.Message):
    __slots__ = ("room_name",)
    ROOM_NAME_FIELD_NUMBER: _ClassVar[int]
    room_name: str
    def __init__(self, room_name: _Optional[str] = ...) -> None: ...

class LeaveLiveKitRoomResponse(_message.Message):
    __slots__ = ("left",)
    LEFT_FIELD_NUMBER: _ClassVar[int]
    left: bool
    def __init__(self, left: _Optional[bool] = ...) -> None: ...
