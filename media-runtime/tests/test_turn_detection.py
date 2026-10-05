import pytest

from holos_media.lab import SCENARIOS, Segment, run_scenario
from holos_media.providers.factory import create_turn_detector
from holos_media.providers.turn_detection.mock import MockTurnDetector
from holos_media.providers.turn_detection.vad import EnergyVadTurnDetector, VadConfig


def test_single_utterance_ends_after_the_configured_silence_and_not_before():
    report = run_scenario("u", SCENARIOS["single utterance"])
    assert report.turn_ended and report.false_endpoints == 0
    assert report.endpoint_latency_ms == pytest.approx(700, abs=20)
    assert report.onset_latency_ms <= 40


def test_pause_shorter_than_the_window_does_not_cut_the_caller_off():
    report = run_scenario("p", SCENARIOS["short pause mid-sentence (400 ms)"])
    assert report.false_endpoints == 0 and report.turn_ended


def test_pause_longer_than_the_window_does_end_the_turn():
    # The documented limit of silence-based endpointing, pinned so it is not mistaken for a bug.
    assert run_scenario("p", SCENARIOS["long pause mid-sentence (900 ms)"]).false_endpoints == 1


def test_a_cough_shorter_than_min_speech_is_not_a_turn():
    assert not run_scenario("c", SCENARIOS["cough (80 ms) then silence"]).turn_ended


def test_silence_alone_never_ends_a_turn():
    assert not run_scenario("s", [Segment("silence", 5000)]).turn_ended


def test_steady_line_noise_is_not_speech_once_the_floor_is_learned():
    segments = [Segment("silence", 2000), Segment("speech", 1000), Segment("silence", 1500)]
    assert run_scenario("n", segments, noise=250.0).turn_ended


def test_config_is_tunable_and_validated():
    fast = VadConfig(end_silence_ms=300)
    assert run_scenario("f", SCENARIOS["single utterance"], fast).endpoint_latency_ms == pytest.approx(300, abs=20)
    with pytest.raises(ValueError):
        VadConfig.from_env(env={"HOLOS_VAD_END_SILENCE_MS": "soon"})
    with pytest.raises(ValueError):
        VadConfig.from_env(env={"HOLOS_VAD_END_SILENCE_MS": "-5"})
    assert VadConfig.from_env(env={"HOLOS_VAD_END_SILENCE_MS": "450"}).end_silence_ms == 450


def test_a_turn_that_never_pauses_is_closed_at_the_maximum_length():
    config = VadConfig(max_turn_ms=1000)
    detector = EnergyVadTurnDetector(config)
    from holos_media.lab import tone
    for i in range(60):
        detector.on_frame(tone(20, 4000), i)
    assert detector.caller_finished()


def test_factory_keeps_the_mock_only_for_mock_stt_and_uses_vad_for_real_providers():
    assert isinstance(create_turn_detector("mock", env={}), MockTurnDetector)
    assert isinstance(create_turn_detector("deepgram", env={}), EnergyVadTurnDetector)
    assert isinstance(create_turn_detector("sarvam", env={"HOLOS_TURN_DETECTOR": "mock"}), MockTurnDetector)
    assert isinstance(create_turn_detector("mock", env={"HOLOS_TURN_DETECTOR": "vad"}), EnergyVadTurnDetector)
    with pytest.raises(ValueError):
        create_turn_detector("mock", env={"HOLOS_TURN_DETECTOR": "magic"})
