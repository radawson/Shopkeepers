#!/usr/bin/env bash
# Abort on error
set -e

pushd "$(dirname "$BASH_SOURCE")"
trap popd EXIT

# This fork is one Paper plugin. There is no separate API project.
# 'minimal' used to skip Spigot dependency builds. Those dependencies are gone,
# so the argument no longer changes the Gradle task.
if [ $# -eq 1 ] && [ "$1" = "minimal" ]; then
    echo "Paper-only build: there is no separate API project. Building the plugin jar."
else
    echo "Paper-only build."
fi

# We require Java 25 to build (Paper 26.3 toolchain):
source scripts/installJDK.sh 25

# Build the plugin jar. Do not run the "build" task: it bumps the patch version.
./gradlew shadowJar --no-daemon
