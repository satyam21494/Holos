#!/usr/bin/env bash
# Regenerates sdks/node and sdks/python from sdks/openapi.json using OpenAPI Generator (open
# source, not a hand-maintained SDK) -- run ./export-openapi.sh first if the spec itself is stale.
# Pinned to CLI 2.13.4 / generator 7.14.0: the latest CLI on npm requires a newer Node ESM runtime
# than this repo's tooling assumes and fails outright with ERR_REQUIRE_ESM.
set -euo pipefail
cd "$(dirname "$0")"

# Validate the spec BEFORE touching the checked-in SDKs: the generators below start with `rm -rf`, and a
# spec the generator rejects used to leave node/ and python/ deleted.
npx --yes @openapitools/openapi-generator-cli@2.13.4 validate -i openapi.json > /dev/null

# Single source of truth for the dependency versions this script pins into the generated SDK.
# check-drift.sh fails if the checked-in node/package.json disagrees with these, so a regeneration can
# never silently move a dependency.
# shellcheck source=versions.env
source ./versions.env

GENERATOR="npx --yes @openapitools/openapi-generator-cli@2.13.4"

echo "Generating TypeScript/Node SDK..."
# The lockfile is not generator output; keep it across the rm -rf below.
[ -f node/package-lock.json ] && cp node/package-lock.json /tmp/holos-sdk-node-lock.json
rm -rf node
$GENERATOR generate \
  -i openapi.json \
  -g typescript-axios \
  -o node \
  --additional-properties=npmName=@holos/sdk,npmVersion=0.1.0,supportsES6=true,withInterfaces=true

# Two real fixes to the generator's own defaults, applied here rather than left broken since
# `npm install` (which runs `tsc` via the "prepare" script) fails outright without them, confirmed
# by actually running the build, not assumed from generator issue trackers:
#   1. axios "^1.6.1" resolves to whatever 1.x is newest at install time and one release in that range
#      broke the generated common.ts ("The inferred type of 'createRequestFunction' references an
#      inaccessible 'unique symbol' type") -- pinned to the exact AXIOS_VERSION in versions.env, the
#      version the checked-in SDK is built and smoke-tested against (it was previously hard-coded to
#      1.6.1 here while node/package.json used 1.20.0, so regenerating silently downgraded it).
#   2. @types/node "12.11.5 - 12.20.42" is a decade-old default with no bearing on which Node this
#      SDK actually targets -- bumped to a current LTS-compatible range.
# Neither has a generator config property to override it, so both are patched post-generation.
sed -i.bak "s/\"axios\": \"\^1.6.1\"/\"axios\": \"${AXIOS_VERSION}\"/" node/package.json
sed -i.bak "s/\"@types\/node\": \"12.11.5 - 12.20.42\"/\"@types\/node\": \"${TYPES_NODE_RANGE}\"/" node/package.json
rm -f node/package.json.bak
[ -f /tmp/holos-sdk-node-lock.json ] && mv /tmp/holos-sdk-node-lock.json node/package-lock.json

# 3. axios >= 1.19 brands AxiosInstance#request's return type with an internal unique symbol, so the
#    generator's own common.ts no longer compiles ("inferred type of 'createRequestFunction' references an
#    inaccessible 'unique symbol' type"). The checked-in SDK carried this fix as a hand edit that a
#    regeneration silently erased; it is applied here instead, and check-drift.sh verifies it is present.
python3 - <<'PYEOF'
import re, pathlib
path = pathlib.Path("node/common.ts")
text = path.read_text()
old_sig = "basePath: string = BASE_PATH) => {"
old_ret = "return axios.request<T, R>(axiosRequestArgs);"
if old_sig not in text or old_ret not in text:
    raise SystemExit("generate.sh: node/common.ts no longer has the shape this patch expects; update the patch")
text = text.replace(old_sig, "basePath: string = BASE_PATH): Promise<R> => {", 1)
text = text.replace(old_ret, "return axios.request<T, R>(axiosRequestArgs) as unknown as Promise<R>;", 1)
path.write_text(text)
PYEOF

echo "Generating Python SDK..."
rm -rf python
$GENERATOR generate \
  -i openapi.json \
  -g python \
  -o python \
  --additional-properties=packageName=holos_sdk,projectName=holos-sdk,packageVersion=0.1.0

# The generator echoes the OpenAPI info block's license.name verbatim as a plain TOML string, but
# modern setuptools (PEP 639) rejects `license = "..."` unless it's a valid SPDX identifier --
# `pip install -e .` fails outright with "invalid pyproject.toml config: `project.license`"
# without this. No generator config property covers it, so it's patched here.
sed -i.bak 's/^license = "Private demo project"$/license = { text = "Private demo project" }/' python/pyproject.toml
rm -f python/pyproject.toml.bak

# The generator always emits a git_push.sh helper into each SDK. Nothing here uses it (the SDKs are
# published from this repo, not pushed to a per-SDK git remote), and the two copies are byte-identical,
# so drop them after generation instead of tracking generated clutter.
rm -f node/git_push.sh python/git_push.sh

echo "Done. Re-run the smoke tests in node/ and python/ to confirm both still work."
