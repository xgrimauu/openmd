#!/usr/bin/env bash
set -euo pipefail

usage() {
  cat <<'EOF'
Usage: ./uninstall.sh [bin-dir]

Removes the openmd symlink from a bin directory.

Examples:
  ./uninstall.sh
  ./uninstall.sh "$HOME/bin"
  ./uninstall.sh /usr/local/bin
EOF
}

expand_home() {
  local path="$1"
  if [[ "$path" == "~" ]]; then
    printf '%s\n' "$HOME"
    return
  fi

  if [[ "$path" == "~/"* ]]; then
    printf '%s/%s\n' "$HOME" "${path:2}"
    return
  fi

  printf '%s\n' "$path"
}

if [[ "${1:-}" == "-h" || "${1:-}" == "--help" ]]; then
  usage
  exit 0
fi

if [[ $# -gt 1 ]]; then
  usage
  exit 1
fi

BIN_DIR="${1:-}"

if [[ -z "$BIN_DIR" ]]; then
  if command -v openmd >/dev/null 2>&1; then
    BIN_DIR="$(dirname "$(command -v openmd)")"
  else
    BIN_DIR="$HOME/bin"
  fi
fi

BIN_DIR="$(expand_home "$BIN_DIR")"
TARGET_BIN="$BIN_DIR/openmd"

if [[ ! -e "$TARGET_BIN" && ! -L "$TARGET_BIN" ]]; then
  echo "No openmd binary found at: $TARGET_BIN"
  exit 0
fi

if [[ ! -L "$TARGET_BIN" ]]; then
  echo "Refusing to remove non-symlink file: $TARGET_BIN" >&2
  echo "Remove it manually if this is expected." >&2
  exit 1
fi

rm "$TARGET_BIN"
echo "Removed: $TARGET_BIN"

if command -v openmd >/dev/null 2>&1; then
  echo "openmd still available at: $(command -v openmd)"
else
  echo "openmd is no longer on PATH."
fi
