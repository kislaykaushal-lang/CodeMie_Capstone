#!/usr/bin/env bash
# Builds the deployable Spring Boot JAR: target/erms-0.0.1-SNAPSHOT.jar
# Requires JDK 17+ and Maven. Tests are skipped in the build phase.
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."

mvn -B clean package -DskipTests
