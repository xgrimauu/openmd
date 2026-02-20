#!/usr/bin/env bash
set -euo pipefail

usage() {
  cat <<'EOF'
Usage: ./install.sh [--jvm|--native] [bin-dir]

Builds openmd and installs a symlink named 'openmd' in a bin directory.

Examples:
  ./install.sh
  ./install.sh --native
  ./install.sh /usr/local/bin
  ./install.sh --native "$HOME/bin"
  ./install.sh "$HOME/bin"
EOF
}

path_contains() {
  local entry="$1"
  [[ ":$PATH:" == *":$entry:"* ]]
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

detect_default_bin_dir() {
  if path_contains "$HOME/bin"; then
    printf '%s\n' "$HOME/bin"
    return
  fi

  if path_contains "$HOME/.local/bin"; then
    printf '%s\n' "$HOME/.local/bin"
    return
  fi

  if [[ -d "/usr/local/bin" && -w "/usr/local/bin" ]]; then
    printf '%s\n' "/usr/local/bin"
    return
  fi

  printf '%s\n' "$HOME/bin"
}

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
MODE="jvm"
BIN_DIR=""

while [[ $# -gt 0 ]]; do
  case "$1" in
    -h|--help)
      usage
      exit 0
      ;;
    --native)
      MODE="native"
      shift
      ;;
    --jvm)
      MODE="jvm"
      shift
      ;;
    -*)
      echo "Unknown option: $1" >&2
      usage >&2
      exit 1
      ;;
    *)
      if [[ -n "$BIN_DIR" ]]; then
        echo "Only one bin-dir argument is allowed." >&2
        usage >&2
        exit 1
      fi
      BIN_DIR="$1"
      shift
      ;;
  esac
done

if [[ -z "$BIN_DIR" ]]; then
  BIN_DIR="$(detect_default_bin_dir)"
fi

BIN_DIR="$(expand_home "$BIN_DIR")"

if [[ "$BIN_DIR" == "/usr/local/bin" && ! -w "$BIN_DIR" ]]; then
  echo "Cannot write to /usr/local/bin without elevated permissions." >&2
  echo "Use a user bin directory instead, for example: ./install.sh \"$HOME/bin\"" >&2
  exit 1
fi

mkdir -p "$BIN_DIR"

if [[ "$MODE" == "native" ]]; then
  "$ROOT_DIR/gradlew" --no-daemon nativeCompile
  SOURCE_BIN="$ROOT_DIR/build/native/nativeCompile/openmd"
else
  "$ROOT_DIR/gradlew" --no-daemon installDist
  SOURCE_BIN="$ROOT_DIR/build/install/openmd/bin/openmd"
fi

TARGET_BIN="$BIN_DIR/openmd"

ln -sf "$SOURCE_BIN" "$TARGET_BIN"

echo "Installed openmd ($MODE) -> $TARGET_BIN"

if command -v openmd >/dev/null 2>&1; then
  echo "Detected on PATH as: $(command -v openmd)"
else
  echo "openmd is not on PATH yet. Add this to your shell profile:"
  echo "  export PATH=\"$BIN_DIR:\$PATH\""
fi

echo "Try: openmd -f README.md"
