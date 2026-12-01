#!/usr/bin/env bash
# TradingSQLInJection - portable env (thin)
set -euo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PORTABLE="$HERE/portable-env.sh"
if [[ ! -f "$PORTABLE" ]]; then
  WALK="$(cd "$HERE/.." && pwd)"
  for _ in 1 2 3 4 5 6; do
    EOS="$WALK/EngineeringOS/eos-minimal/hooks/portable-env.sh"
    if [[ -f "$EOS" ]]; then PORTABLE="$EOS"; break; fi
    PARENT="$(dirname "$WALK")"
    [[ "$PARENT" == "$WALK" ]] && break
    WALK="$PARENT"
  done
fi
if [[ -f "$PORTABLE" ]]; then
  # shellcheck disable=SC1090
  source "$PORTABLE"
else
  echo "WARN: portable-env.sh not found — OS JAVA_HOME / PATH will be used as-is" >&2
fi
