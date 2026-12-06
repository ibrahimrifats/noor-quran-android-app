.PHONY: setup build test lint check clean
build:
	./gradlew assembleDebug
test:
	./gradlew testDebugUnitTest
lint:
	./gradlew lintDebug
check:
	./gradlew lintDebug testDebugUnitTest assembleDebug
clean:
	./gradlew clean

.PHONY: git-privacy
git-privacy:
	sh scripts/git-privacy-setup.sh
setup: git-privacy
