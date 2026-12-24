#!/usr/bin/env bash
# Prints the command that runs the application JAR. It does not start anything.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
JAR_PATH="${ROOT_DIR}/target/erms-0.0.1-SNAPSHOT.jar"

printf 'java -jar "%s"\n' "${JAR_PATH}"
