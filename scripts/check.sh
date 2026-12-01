#!/usr/bin/env bash
# TradingSQLInJection — verification entry (portable; Unix)
set -euo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck disable=SC1091
source "$HERE/env.sh"
cd "$(dirname "$HERE")"
if [[ -x ./gradlew ]]; then
  ./gradlew check
elif [[ -f ./gradlew.bat ]]; then
  ./gradlew.bat check
else
  echo "gradlew not found" >&2
  exit 1
fi
echo "TradingSQLInJection check OK"
