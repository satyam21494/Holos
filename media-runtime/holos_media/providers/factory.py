"""Maps a `ProviderBinding.provider` string (from `StartSessionRequest`/`JoinLiveKitRoomRequest`)
to a real `SttProvider`/`TtsProvider` instance. The one place this codebase decides which concrete
provider class a session's `"mock"`/`"sarvam"`/`"deepgram"`/`"elevenlabs"` string means, so
`MediaRuntimeServicer` and `holos_media.livekit_bridge` share one selection instead of each
re-implementing it.

Provider credentials (API keys, default voice/speaker/model ids) are read from this process's own
environment, not passed over the wire from Java -- the same choice `holos_media.livekit_agent`/
`livekit_bridge` already made for `LIVEKIT_API_KEY`/`LIVEKIT_API_SECRET`: media-runtime and the Java
app are separate deployable processes, and a secret has no reason to transit gRPC just to be read
back out of a request message. Java only ever needs to say *which* provider a session uses (already
carried by the existing `ProviderBinding.provider` string), not the credential itself.
"""

from __future__ import annotations

from holos_media.providers.stt.deepgram import DeepgramSttProvider
from holos_media.providers.stt.mock import MockSttProvider
from holos_media.providers.stt.sarvam import SarvamSttProvider
from holos_media.providers.tts.elevenlabs import ElevenLabsTtsProvider
from holos_media.providers.tts.mock import MockTtsProvider
from holos_media.providers.tts.sarvam import SarvamTtsProvider


def create_stt_provider(provider: str, sample_rate: int = 16000):
    match provider:
        case "sarvam":
            return SarvamSttProvider(sample_rate=sample_rate)
        case "deepgram":
            return DeepgramSttProvider(sample_rate=sample_rate)
        case "mock" | "" | None:
            return MockSttProvider()
        case _:
            raise ValueError(f"Unknown STT provider: {provider!r}")


def create_tts_provider(provider: str, sample_rate: int = 16000):
    match provider:
        case "sarvam":
            return SarvamTtsProvider(sample_rate=sample_rate)
        case "elevenlabs":
            return ElevenLabsTtsProvider(sample_rate=sample_rate)
        case "mock" | "" | None:
            return MockTtsProvider()
        case _:
            raise ValueError(f"Unknown TTS provider: {provider!r}")


def create_turn_detector(stt_provider: str, sample_rate: int = 16000, env: dict[str, str] | None = None):
    """Chooses the end-of-turn detector for a session.

    `HOLOS_TURN_DETECTOR` is `vad`, `mock` or `auto` (the default). `auto` keeps the fixed-frame mock
    only for sessions whose STT is also the mock (its own transcript timing is frame-count based, so
    the two must agree); any real STT provider gets the silence-based VAD.
    """
    import os

    from holos_media.providers.turn_detection.mock import MockTurnDetector
    from holos_media.providers.turn_detection.vad import EnergyVadTurnDetector, VadConfig

    env = os.environ if env is None else env
    mode = (env.get("HOLOS_TURN_DETECTOR") or "auto").strip().lower()
    if mode not in {"auto", "vad", "mock"}:
        raise ValueError(f"HOLOS_TURN_DETECTOR must be auto, vad or mock, got {mode!r}")
    use_mock = mode == "mock" or (mode == "auto" and stt_provider in ("mock", "", None))
    if use_mock:
        return MockTurnDetector()
    return EnergyVadTurnDetector(VadConfig.from_env(sample_rate, env))
