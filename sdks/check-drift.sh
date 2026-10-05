#!/usr/bin/env bash
# Verifies the checked-in SDKs still match what generate.sh would produce for the parts it patches by
# hand, without running the generator (which needs network access and Java). Cheap enough for CI.
# It does NOT regenerate or diff the models: run generate.sh and review the diff when the API changes.
set -euo pipefail
cd "$(dirname "$0")"
source ./versions.env
fail=0

node_json=node/package.json
axios=$(node -p "require('./$node_json').dependencies.axios")
types=$(node -p "require('./$node_json').devDependencies['@types/node']")
[ "$axios" = "$AXIOS_VERSION" ] || { echo "axios in $node_json is $axios, versions.env pins $AXIOS_VERSION"; fail=1; }
[ "$types" = "$TYPES_NODE_RANGE" ] || { echo "@types/node in $node_json is $types, versions.env pins $TYPES_NODE_RANGE"; fail=1; }

for generated in node/git_push.sh python/git_push.sh; do
  [ ! -e "$generated" ] || { echo "$generated is generator clutter and must not be tracked"; fail=1; }
done

grep -q '^license = { text = ' python/pyproject.toml 2>/dev/null \
  || { echo "python/pyproject.toml license is not the table form generate.sh patches in"; fail=1; }

grep -q 'basePath: string = BASE_PATH): Promise<R> =>' node/common.ts \
  || { echo "node/common.ts lacks the axios typing fix generate.sh applies (it will not compile with axios >= 1.19)"; fail=1; }

# generate.sh must read its pins from versions.env, not hard-code them again.
if grep -nE '"axios": "[0-9]' generate.sh >/dev/null; then
  echo "generate.sh hard-codes an axios version; use AXIOS_VERSION from versions.env"; fail=1
fi

[ "$fail" = 0 ] && echo "SDK drift check: ok"
exit "$fail"
