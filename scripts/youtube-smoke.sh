#!/usr/bin/env bash
# Runs YouTubeSmokeTest against the real YouTube and prints one word on stdout (Gradle's log goes to stderr):
#   ok         YouTube works
#   bot-check  YouTube refused to answer this machine: nothing can be concluded
#   broken     the test ran and failed
#   not-run    the test never ran (compilation, download...): this says nothing about YouTube
set -uo pipefail
cd "$(dirname "$0")/.."
results=reveil-youtube/build/test-results/test

smoke() {
  rm -rf "$results" # an earlier run must not speak for this one
  ./gradlew --no-daemon :reveil-youtube:test --tests '*YouTubeSmokeTest*' --rerun -Psmoke >&2
}

# YouTube's refusals to GitHub's servers come and go: one more try a minute later.
if smoke || { sleep "${RETRY_DELAY:-60}" && smoke; }; then
  echo ok
elif grep -rqsE 'SignInConfirmNotBotException|ContentNotAvailableException' "$results"; then
  echo bot-check
elif compgen -G "$results/*.xml" > /dev/null; then
  echo broken
else
  echo not-run
fi
