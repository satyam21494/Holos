# holos-media-runtime

The Python half of the Java↔Python split described in
[docs/holos-rebuild-plan.md](../docs/holos-rebuild-plan.md) §4.1 and §7. Speech-to-text and
text-to-speech run here; every decision — what the LLM says, whether a tool is authorised, which
workflow phase runs next — stays in the Java control plane. This service converts audio to text and
text to audio, and does nothing else.

## Current state (Stage 1 gRPC path complete; Stage 6 LiveKit connectivity proof, first slice)

Working end to end, with only mock providers wired in:

- `holos_media/session.py` — the `MediaRuntime` gRPC servicer (Twilio/Exotel media path, via Java)
- `holos_media/providers/{stt,tts,turn_detection}/mock.py` — deterministic, no network calls
- `holos_media/server.py` — the gRPC process entrypoint
- `holos_media/livekit_agent.py` — joins a LiveKit room and runs the *same* mock STT/turn-detection/
  TTS loop against real LiveKit-delivered audio (`python -m holos_media.livekit_agent`, needs the
  `telephony` extra: `uv pip install -e ".[telephony]"`). Verified live against a real self-hosted
  LiveKit server (`docker compose --profile telephony up`, see `infra/docker-compose.yml`): a second
  participant joined the same room, published a synthetic audio track past the mock turn-detection
  threshold, and received a reply track back from this agent.

  **This is a connectivity proof, not the final architecture.** It does not use the high-level
  `livekit-agents` framework (that framework assumes an LLM lives in the agent process; here, every
  decision belongs to the Java control plane) and it is **not wired to the Java control plane at
  all** — a real SIP call arriving via LiveKit needs Java to learn the call exists before any
  decision-making can happen, and today Java only ever reaches out to this service via gRPC. That
  bridge — plus real SIP-carrier trunk testing, which this environment has no carrier account to
  attempt — is separate, later Stage 6 work, not attempted here.

**Not built yet:** the Java-control-plane bridge described above, real STT/TTS adapters (Sarvam,
self-hosted AI4Bharat IndicConformer, Deepgram, ElevenLabs), Silero VAD + semantic turn detection,
and anything that reads `StartSessionRequest.stt`/`tts` to pick a real provider rather than always
using the mock.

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
