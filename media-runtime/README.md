# holos-media-runtime

The Python half of the Java↔Python split described in
[docs/holos-rebuild-plan.md](../docs/holos-rebuild-plan.md) §4.1 and §7. Speech-to-text and
text-to-speech run here; every decision — what the LLM says, whether a tool is authorised, which
workflow phase runs next — stays in the Java control plane. This service converts audio to text and
text to audio, and does nothing else.

## Current state

Verified in the repository (tests in `tests/`, plus `MediaRuntimeCrossLanguageTest` on the Java side):

- `holos_media/session.py`: the `MediaRuntime` gRPC servicer (Twilio/Exotel media path, via Java). It
  picks the STT, TTS and turn detector per session from `StartSessionRequest`.
- `holos_media/providers/factory.py`: maps the provider string to a real adapter or the mock. STT:
  Sarvam, Deepgram. TTS: Sarvam, ElevenLabs. Credentials come from this process's environment, never
  over gRPC. `"mock"` (or empty) selects the deterministic mocks.
- `holos_media/providers/turn_detection/`: `EnergyVadTurnDetector` (silence-based, adaptive noise
  floor; `HOLOS_TURN_DETECTOR=auto|vad|mock`, `HOLOS_VAD_*` tunables) is used for every real STT
  provider; the fixed-frame `MockTurnDetector` stays only for mock STT. It is energy-based, not
  Silero or a semantic model. `python -m holos_media.lab` measures it (endpoint latency, false cuts,
  onset latency) on synthetic scenarios or a WAV file.
- `holos_media/livekit_bridge.py`: joins a LiveKit room and drives the real providers, asking the
  Java control plane (`POST /api/v1/ai/sessions/{room}/turns`) for every decision. It makes none
  itself. Started through the `JoinLiveKitRoom` RPC; needs the `telephony` extra.
- `holos_media/livekit_agent.py`: the original mock-only connectivity proof (mock STT/TTS/turn
  detector, not connected to Java). Kept as a self-contained check of LiveKit audio plumbing.
- `holos_media/server.py`: the gRPC process entrypoint.

**Not verified:** no call has been placed through a real carrier (no carrier credentials in the
development environment), so end-to-end behaviour on a live phone call is unproven. Not built:
Silero or semantic end-of-turn detection, barge-in (stopping TTS when the caller speaks), and the
self-hosted AI4Bharat STT adapter.

## Setup

```bash
cd media-runtime
uv venv .venv
source .venv/bin/activate
uv pip install -e ".[dev]"
```

## Regenerating the gRPC stubs

`proto/media.proto` lives at the repo root, shared with the Java side
(`protobuf-maven-plugin` regenerates the Java stubs into `target/generated-sources` on every
`mvn compile` — nothing to do there). The Python stubs under `holos_media/proto/` are committed
rather than generated at build time, since there is no CI step for this package yet; regenerate them
after any proto change:

```bash
source .venv/bin/activate
python -m grpc_tools.protoc \
  -I ../proto \
  --python_out=holos_media/proto \
  --grpc_python_out=holos_media/proto \
  --pyi_out=holos_media/proto \
  ../proto/media.proto
sed -i '' 's/^import media_pb2 as media__pb2$/from holos_media.proto import media_pb2 as media__pb2/' \
  holos_media/proto/media_pb2_grpc.py
```

The `sed` step is necessary: `grpc_tools.protoc` emits an absolute `import media_pb2`, which does not
resolve now that the generated file lives inside the `holos_media.proto` package.

## Running

```bash
python -m holos_media.server        # listens on :50061 by default, MEDIA_RUNTIME_PORT to override
```

## Running the LiveKit connectivity proof

```bash
uv pip install -e ".[dev,telephony]"
docker compose --profile telephony -f ../infra/docker-compose.yml up -d livekit-redis livekit livekit-sip
LIVEKIT_URL=ws://localhost:7880 python -m holos_media.livekit_agent
```

The agent joins `holos-dev-room` (override with `LIVEKIT_ROOM`) and waits for a remote participant's
audio track. Any LiveKit room participant that publishes audio there — a browser client, the LiveKit
CLI, or a small script using `livekit.rtc.Room`/`AudioSource` the way `examples/publish_wave.py` in
the [livekit/python-sdks](https://github.com/livekit/python-sdks) repo does — will exercise the mock
loop and get a reply track back once the mock turn detector's 5-frame threshold is crossed. There is
no committed test-caller script in this repo; live verification during Stage 6's first slice used an
ad-hoc one, not checked in, since it exists only to drive the other end of a connection this module
already owns both ends of in the automated tests (`tests/test_livekit_agent.py`).

`docker compose --profile telephony down` tears the three containers back down.

## Testing

```bash
python -m pytest tests/ -v
```

`tests/` starts a real in-process gRPC server per test and drives it with a real client — the wire
contract is what is under test, not the Python logic in isolation.

There is also a cross-language test on the Java side,
`src/test/java/com/holos/media/MediaRuntimeCrossLanguageTest.java`, which starts this service as a
subprocess and talks to it with the real Java-generated stub. It skips (does not fail) if `.venv/`
has not been set up, since this package has no CI wiring yet.
