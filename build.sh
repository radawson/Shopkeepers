#!/usr/bin/env bash
# Abort on error
set -e

pushd "$(dirname "$BASH_SOURCE")"
trap popd EXIT

BUILD_TYPE="full"
# Optional argument 'minimal': Only builds the api project.
# TODO For some reason, Jitpack does not find our build artifacts if we also build any Spigot dependencies.
if [ $# -eq 1 ] && [ "$1" = "minimal" ]; then
    echo "Minimal build: Only building the api project."
    BUILD_TYPE="minimal"
else
    # Paper-only build: there is no Spigot dependency install step.
    echo "Paper-only build."
fi

# We require Java 25 to build (Paper 26.3 toolchain):
source scripts/installJDK.sh 25

# Build the plugin jar. Do not run the "build" task: it bumps the patch version.
./gradlew shadowJar --no-daemon
