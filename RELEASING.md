# Releasing

`openmd` uses a tag-driven release flow.

## 1) Prepare

```bash
./gradlew test
./gradlew nativeCompile
```

## 2) Tag

```bash
git tag v0.1.0
git push origin v0.1.0
```

## 3) GitHub Actions

The `Release Native Binaries` workflow builds and publishes:

- `openmd-darwin-arm64.tar.gz`
- `openmd-darwin-x64.tar.gz`
- `openmd-linux-x64.tar.gz`
- checksum files (`.sha256`)

## 4) Verify

- Open the created GitHub Release.
- Download and run one binary locally.
- Verify install script:

```bash
./scripts/install-release.sh --version v0.1.0 --dir "$HOME/bin"
```
