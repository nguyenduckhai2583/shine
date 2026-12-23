#!/usr/bin/env bash
set -uo pipefail

INPUT="$(cat)"

TERM_REASON="$(printf '%s' "$INPUT" | jq -r '.terminationReason // ""')"
CONTINUATION="$(printf '%s' "$INPUT" | jq -r '.continuationActive // false')"

# Only gate normal turn completion, and never bounce twice in a row.
if [[ "$TERM_REASON" != "NO_TOOL_CALL" || "$CONTINUATION" == "true" ]]; then
  echo '{}'
  exit 0
fi

REPO_ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$REPO_ROOT" || exit 0

CHANGED="$(git status --porcelain | awk '{print $NF}')"
if [[ -z "$CHANGED" ]]; then
  echo '{}'
  exit 0
fi

TASKS=()
UPDATE_GRAPH=false
if printf '%s\n' "$CHANGED" | grep -qE '\.(kt|kts)$'; then
  TASKS+=(spotlessCheck detekt)
  UPDATE_GRAPH=true
fi
if printf '%s\n' "$CHANGED" | grep -qE '(^|/)(build\.gradle\.kts|settings\.gradle\.kts|libs\.versions\.toml)$'; then
  TASKS+=(checkModuleGraph)
fi

if [[ ${#TASKS[@]} -eq 0 ]]; then
  echo '{}'
  exit 0
fi

OUTPUT="$(./gradlew "${TASKS[@]}" --console=plain 2>&1)"
EXIT_CODE=$?

if [[ $EXIT_CODE -eq 0 ]]; then
  if [[ "$UPDATE_GRAPH" == "true" ]]; then
    graphify update . >/dev/null 2>&1 || true
  fi
  echo '{}'
  exit 0
fi

SUMMARY="$(printf '%s\n' "$OUTPUT" | tail -n 60)"
REASON="Post-edit verification failed (./gradlew ${TASKS[*]}). Fix the issues below (run ./gradlew spotlessApply for formatting) before finishing:

${SUMMARY}"

jq -n --arg reason "$REASON" '{decision: "continue", reason: $reason}'
