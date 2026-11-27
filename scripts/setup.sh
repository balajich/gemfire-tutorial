#!/usr/bin/env bash
# Creates the Customers region and loads sample data, using gfsh inside the locator container.
set -euo pipefail
cd "$(dirname "$0")"
docker cp setup.gfsh geode-locator:/tmp/setup.gfsh
docker exec geode-locator gfsh run --file=/tmp/setup.gfsh
