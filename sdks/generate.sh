#!/usr/bin/env bash
# Regenerates sdks/node and sdks/python from sdks/openapi.json using OpenAPI Generator (open
# source, not a hand-maintained SDK) -- run ./export-openapi.sh first if the spec itself is stale.
# Pinned to CLI 2.13.4 / generator 7.14.0: the latest CLI on npm requires a newer Node ESM runtime
# than this repo's tooling assumes and fails outright with ERR_REQUIRE_ESM.
set -euo pipefail
cd "$(dirname "$0")"

GENERATOR="npx --yes @openapitools/openapi-generator-cli@2.13.4"

echo "Generating TypeScript/Node SDK..."
rm -rf node
$GENERATOR generate \
  -i openapi.json \
  -g typescript-axios \
  -o node \
  --additional-properties=npmName=@holos/sdk,npmVersion=0.1.0,supportsES6=true,withInterfaces=true

# Two real fixes to the generator's own defaults, applied here rather than left broken since
# `npm install` (which runs `tsc` via the "prepare" script) fails outright without them, confirmed
# by actually running the build, not assumed from generator issue trackers:
#   1. axios "^1.6.1" resolves to whatever 1.x is newest at install time; axios 1.19.0 changed an
#      internal type in a way that makes the generated common.ts fail to compile ("The inferred
#      type of 'createRequestFunction' references an inaccessible 'unique symbol' type") -- pinned
#      to the exact 1.6.1 the generator was actually tested against.
#   2. @types/node "12.11.5 - 12.20.42" is a decade-old default with no bearing on which Node this
#      SDK actually targets -- bumped to a current LTS-compatible range.
# Neither has a generator config property to override it, so both are patched post-generation.
sed -i.bak 's/"axios": "\^1.6.1"/"axios": "1.6.1"/' node/package.json
sed -i.bak 's/"@types\/node": "12.11.5 - 12.20.42"/"@types\/node": "^18.19.0"/' node/package.json
rm -f node/package.json.bak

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
