"""holos_media.providers.factory is the one place a ProviderBinding.provider string turns into a
real provider instance -- exercised directly so MediaRuntimeServicer and livekit_bridge don't each
need their own coverage of the mapping itself."""

from __future__ import annotations

import pytest

from holos_media.providers.factory import create_stt_provider, create_tts_provider
from holos_media.providers.stt.deepgram import DeepgramSttProvider
from holos_media.providers.stt.mock import MockSttProvider
from holos_media.providers.stt.sarvam import SarvamSttProvider
from holos_media.providers.tts.elevenlabs import ElevenLabsTtsProvider
from holos_media.providers.tts.mock import MockTtsProvider
from holos_media.providers.tts.sarvam import SarvamTtsProvider


@pytest.mark.parametrize("provider", ["mock", "", None])
def test_create_stt_provider_defaults_to_mock(provider):
    assert isinstance(create_stt_provider(provider), MockSttProvider)


def test_create_stt_provider_returns_sarvam():
    assert isinstance(create_stt_provider("sarvam"), SarvamSttProvider)


def test_create_stt_provider_returns_deepgram():
    assert isinstance(create_stt_provider("deepgram"), DeepgramSttProvider)


def test_create_stt_provider_rejects_an_unknown_provider():
    with pytest.raises(ValueError, match="Unknown STT provider"):
        create_stt_provider("not-a-real-provider")


@pytest.mark.parametrize("provider", ["mock", "", None])
def test_create_tts_provider_defaults_to_mock(provider):
    assert isinstance(create_tts_provider(provider), MockTtsProvider)


def test_create_tts_provider_returns_sarvam():
    assert isinstance(create_tts_provider("sarvam"), SarvamTtsProvider)


def test_create_tts_provider_returns_elevenlabs(monkeypatch):
    monkeypatch.setenv("ELEVENLABS_VOICE_ID", "voice-abc")
    assert isinstance(create_tts_provider("elevenlabs"), ElevenLabsTtsProvider)


def test_create_tts_provider_rejects_an_unknown_provider():
    with pytest.raises(ValueError, match="Unknown TTS provider"):
        create_tts_provider("not-a-real-provider")
