#!/usr/bin/env bash
set -euo pipefail

REPO="xgrimauu/openmd"
VERSION="latest"
INSTALL_DIR=""

usage() {
  cat <<'EOF'
Usage: install-release.sh [--version <tag>] [--dir <install-dir>] [--repo <owner/name>]

Installs a prebuilt native openmd binary from GitHub Releases.

Examples:
  ./scripts/install-release.sh
  ./scripts/install-release.sh --version v0.1.0
  ./scripts/install-release.sh --dir "$HOME/bin"
  ./scripts/install-release.sh --repo xgrimauu/openmd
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

detect_platform_target() {
  local os
  local arch
  os="$(uname -s)"
  arch="$(uname -m)"

  case "$os" in
    Darwin)
      case "$arch" in
        arm64|aarch64)
          printf '%s\n' "darwin-arm64"
          return
          ;;
        x86_64)
          printf '%s\n' "darwin-x64"
          return
          ;;
      esac
      ;;
    Linux)
      case "$arch" in
        x86_64)
          printf '%s\n' "linux-x64"
          return
          ;;
      esac
      ;;
  esac

  echo "Unsupported platform: os=$os arch=$arch" >&2
  echo "Supported release targets: darwin-arm64, darwin-x64, linux-x64" >&2
  exit 1
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    -h|--help)
      usage
      exit 0
      ;;
    --version)
      VERSION="${2:-}"
      if [[ -z "$VERSION" ]]; then
        echo "--version requires a value" >&2
        exit 1
      fi
      shift 2
      ;;
    --dir)
      INSTALL_DIR="${2:-}"
      if [[ -z "$INSTALL_DIR" ]]; then
        echo "--dir requires a value" >&2
        exit 1
      fi
      shift 2
      ;;
    --repo)
      REPO="${2:-}"
      if [[ -z "$REPO" ]]; then
        echo "--repo requires a value" >&2
        exit 1
      fi
      shift 2
      ;;
    *)
      echo "Unknown option: $1" >&2
      usage >&2
      exit 1
      ;;
  esac
done

if [[ -z "$INSTALL_DIR" ]]; then
  INSTALL_DIR="$(detect_default_bin_dir)"
fi

INSTALL_DIR="$(expand_home "$INSTALL_DIR")"
TARGET="$(detect_platform_target)"
ASSET="openmd-${TARGET}.tar.gz"
BASE_URL="https://github.com/${REPO}/releases"

if [[ "$VERSION" == "latest" ]]; then
  DOWNLOAD_URL="${BASE_URL}/latest/download/${ASSET}"
  CHECKSUM_URL="${BASE_URL}/latest/download/${ASSET}.sha256"
else
  DOWNLOAD_URL="${BASE_URL}/download/${VERSION}/${ASSET}"
  CHECKSUM_URL="${BASE_URL}/download/${VERSION}/${ASSET}.sha256"
fi

TEMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TEMP_DIR"' EXIT

echo "Downloading ${ASSET} from ${DOWNLOAD_URL}"
curl -fsSL "$DOWNLOAD_URL" -o "$TEMP_DIR/$ASSET"
curl -fsSL "$CHECKSUM_URL" -o "$TEMP_DIR/${ASSET}.sha256"

if command -v shasum >/dev/null 2>&1; then
  (cd "$TEMP_DIR" && shasum -a 256 -c "${ASSET}.sha256")
elif command -v sha256sum >/dev/null 2>&1; then
  (cd "$TEMP_DIR" && sha256sum -c "${ASSET}.sha256")
else
  echo "warning: neither shasum nor sha256sum found; skipping checksum verification" >&2
fi

tar -xzf "$TEMP_DIR/$ASSET" -C "$TEMP_DIR"

mkdir -p "$INSTALL_DIR"
install -m 755 "$TEMP_DIR/openmd" "$INSTALL_DIR/openmd"

echo "Installed openmd -> $INSTALL_DIR/openmd"

if command -v openmd >/dev/null 2>&1; then
  echo "Detected on PATH as: $(command -v openmd)"
else
  echo "openmd is not on PATH yet. Add this to your shell profile:"
  echo "  export PATH=\"$INSTALL_DIR:\$PATH\""
fi

echo "Try: openmd -f README.md"
