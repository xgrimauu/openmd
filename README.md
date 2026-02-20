# openmd

`openmd` is a command-line tool that renders Markdown into polished HTML and opens it in your browser.

It supports file input, stdin pipelines, theme switching, syntax highlighting, and vim-like `j`/`k` scrolling.

## Features

- Render Markdown files with `-f/--file`
- Render from stdin pipelines (`cat README.md | openmd`)
- Themeable preview UI with persisted theme selection
- Highlight.js syntax highlighting for fenced code blocks
- Smooth `j` / `k` keyboard scrolling
- GraalVM native binary support

## Installation

### Option 1: Install prebuilt native binary (recommended)

Supported release targets:

- macOS Apple Silicon (`darwin-arm64`)
- macOS Intel (`darwin-x64`)
- Linux x64 (`linux-x64`)

One-liner installer:

```bash
curl -fsSL https://raw.githubusercontent.com/xgrimauu/openmd/main/scripts/install-release.sh | bash
```

Install a specific release or target directory:

```bash
curl -fsSL https://raw.githubusercontent.com/xgrimauu/openmd/main/scripts/install-release.sh -o /tmp/install-openmd.sh
bash /tmp/install-openmd.sh --version v0.1.0 --dir "$HOME/bin"
```

### Option 2: Install from source (JVM launcher)

Requirements:

- Java 17+

```bash
git clone https://github.com/xgrimauu/openmd.git
cd openmd
./install.sh --jvm
```

### Option 3: Install from source (native binary)

Requirements:

- GraalVM 21 with `native-image`

```bash
git clone https://github.com/xgrimauu/openmd.git
cd openmd
./install.sh --native
```

You can choose a custom install directory in both source modes:

```bash
./install.sh --native "$HOME/bin"
./install.sh --jvm "$HOME/bin"
```

## Usage

Render a file:

```bash
openmd -f README.md
```

Render from stdin:

```bash
cat README.md | openmd
```

## Themes and Config

On first run, `openmd` creates:

- `~/.config/openmd/config.json`
- `~/.config/openmd/themes/dark.json`
- `~/.config/openmd/themes/white.json`

Default config:

```json
{
  "selectedTheme": "dark"
}
```

You can add your own themes by creating additional `*.json` files in `~/.config/openmd/themes/`.

Example theme file:

```json
{
  "label": "My Theme",
  "highlightStylesheet": "https://cdnjs.cloudflare.com/ajax/libs/highlight.js/11.11.1/styles/github-dark.min.css",
  "colors": {
    "bg-0": "#111827",
    "accent": "#22d3ee"
  }
}
```

## Build and Test

```bash
./gradlew test
./gradlew build
```

Native compile:

```bash
./gradlew nativeCompile
./build/native/nativeCompile/openmd -f README.md
```

## Releases

Tagging `v*` (for example `v0.1.0`) triggers GitHub Actions to build and publish native binaries.

You can run the full release/tag push flow with one command:

```bash
make release VERSION=v0.1.0
```

Workflow outputs:

- `openmd-darwin-arm64.tar.gz`
- `openmd-darwin-x64.tar.gz`
- `openmd-linux-x64.tar.gz`
- matching `.sha256` checksum files

## Contributing

See `CONTRIBUTING.md`.

## License

MIT, see `LICENSE`.
