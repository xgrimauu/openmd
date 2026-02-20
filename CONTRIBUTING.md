# Contributing

Thanks for your interest in improving `openmd`.

## Prerequisites

- Java 17 for local development and tests.
- Gradle wrapper (`./gradlew`) is included, no global Gradle install required.
- GraalVM 21 with `native-image` if you want to validate native builds.

## Local Setup

```bash
git clone https://github.com/xgrimauu/openmd.git
cd openmd
./gradlew test
```

## Build Commands

```bash
./gradlew test
./gradlew build
./gradlew nativeCompile
```

## Code Style

- Keep changes focused and small when possible.
- Add tests for behavioral changes.
- Prefer clear names and avoid unnecessary comments.

## Pull Requests

- Open a PR with a short summary of what changed and why.
- Include screenshots or terminal output when relevant.
- Ensure CI passes before requesting review.
