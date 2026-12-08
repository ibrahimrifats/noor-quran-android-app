# One set of commands for humans, AI agents and CI. Run from the repo root.
# The web repo (data contract, UI text) is expected next to this one; override
# with WEB=/path/to/learn-quran-with-ai.
WEB ?= ../learn-quran-with-ai
GRADLE := ./gradlew

.PHONY: help setup build test lint graph check clean contract strings git-privacy

help: ## List the commands
	@grep -E '^[a-z-]+:.*## ' $(MAKEFILE_LIST) | awk -F':.*## ' '{printf "  make %-10s %s\n", $$1, $$2}'

setup: git-privacy ## First run: git hooks; then copy secrets.properties.example to secrets.properties
	@test -f secrets.properties || echo "Tip: cp secrets.properties.example secrets.properties (optional for reading features)"

build: ## Debug APK
	$(GRADLE) assembleDebug

test: ## Unit tests of every module (JVM, no emulator)
	$(GRADLE) test

lint: ## Android lint
	$(GRADLE) lint

graph: ## Check that modules only depend in the allowed direction
	sh scripts/check-module-graph.sh

check: graph lint test build ## Everything a pull request must pass

clean: ## Remove build outputs
	$(GRADLE) clean

contract: ## Copy the web's data contract fixtures and bundled files into this repo
	rm -rf core/data/src/test/resources/contract
	mkdir -p core/data/src/test/resources/contract core/data/src/main/resources/noor
	cp -R $(WEB)/data/contract/fixtures/. core/data/src/test/resources/contract/
	cp $(WEB)/apps/web/public/quran/surahs.json $(WEB)/apps/web/public/quran/app-config.json core/data/src/main/resources/noor/

strings: ## Regenerate UI text from the web's src/i18n/messages (never edit core/i18n/src/main/res by hand)
	cd $(WEB)/apps/web && pnpm data:mobile-strings --android "$(CURDIR)/core/i18n/src/main/res"

git-privacy:
	sh scripts/git-privacy-setup.sh
