#!/bin/sh
# Nine Heavens Pagoda Gradle Launcher
# Note: gradle-wrapper.jar binary is intentionally not bundled inside the source archive.
# Either run `gradle wrapper` once locally or build with GitHub Actions (uses gradle/actions/setup-gradle).
if command -v gradle >/dev/null 2>&1; then
    exec gradle "$@"
fi
if [ -f "$(dirname "$0")/gradle/wrapper/gradle-wrapper.jar" ]; then
    exec java -jar "$(dirname "$0")/gradle/wrapper/gradle-wrapper.jar" "$@"
fi
echo "ERROR: Neither system 'gradle' nor 'gradle/wrapper/gradle-wrapper.jar' was found." >&2
echo "Install Gradle 8.10.2+ (or push to GitHub to build via .github/workflows/build.yml)." >&2
exit 1
