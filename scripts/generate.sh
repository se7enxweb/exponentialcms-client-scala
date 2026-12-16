#!/usr/bin/env bash
# Generates src/main/scala/earth/exponential/cms/{ExponentialApi,Contract}.scala and models/{Models,package}.scala
# from schema/exponential-core.openapi.json (scripts/generate.py). Never edit the generated files: change the generator
# and run this again.
set -euo pipefail
cd "$(dirname "$0")/.."
python3 scripts/generate.py
