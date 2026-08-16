# holos-media-runtime

The Python half of the Java↔Python split described in
[docs/holos-rebuild-plan.md](../docs/holos-rebuild-plan.md) §4.1 and §7. Speech-to-text and
text-to-speech run here; every decision — what the LLM says, whether a tool is authorised, which
workflow phase runs next — stays in the Java control plane. This service converts audio to text and
text to audio, and does nothing else.

## Current state (Stage 1, first slice)

Working end to end, with only mock providers wired in:

- `holos_media/session.py` — the `MediaRuntime` gRPC servicer
- `holos_media/providers/{stt,tts,turn_detection}/mock.py` — deterministic, no network calls
- `holos_media/server.py` — the process entrypoint

**Not built yet:** LiveKit Agents session lifecycle, real STT/TTS adapters (Sarvam, self-hosted
AI4Bharat IndicConformer, Deepgram, ElevenLabs), Silero VAD + semantic turn detection, and anything
that reads `StartSessionRequest.stt`/`tts` to pick a real provider rather than always using the mock.
None of this is wired into the Java control plane's live call path yet — that wiring, the shadow-run
validation, and the per-tenant migration are separate, later work in this stage.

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
