SHELL := /usr/bin/env bash

.PHONY: test build native release

test:
	./gradlew --no-daemon test

build:
	./gradlew --no-daemon build

native:
	./gradlew --no-daemon nativeCompile

release:
ifndef VERSION
	$(error VERSION is required. Usage: make release VERSION=v0.1.0)
endif
	@if [[ ! "$(VERSION)" =~ ^v[0-9]+\.[0-9]+\.[0-9]+$$ ]]; then \
		echo "VERSION must look like v0.1.0"; \
		exit 1; \
	fi
	@if [[ "$$(git branch --show-current)" != "main" ]]; then \
		echo "Release must run from main branch."; \
		exit 1; \
	fi
	@if ! git diff --quiet || ! git diff --cached --quiet; then \
		echo "Working tree must be clean before releasing."; \
		exit 1; \
	fi
	@if git rev-parse -q --verify "refs/tags/$(VERSION)" >/dev/null; then \
		echo "Tag $(VERSION) already exists locally."; \
		exit 1; \
	fi
	@if git ls-remote --tags --exit-code origin "refs/tags/$(VERSION)" >/dev/null 2>&1; then \
		echo "Tag $(VERSION) already exists on origin."; \
		exit 1; \
	fi
	git pull --ff-only
	git tag -a "$(VERSION)" -m "$(VERSION)"
	git push origin main
	git push origin "$(VERSION)"
	@echo "Release $(VERSION) pushed. Watch with: gh run watch"
