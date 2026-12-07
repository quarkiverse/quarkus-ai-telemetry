#!/bin/bash

# Fails when the generated documentation (docs/modules/ROOT/nav.adoc and docs/modules/ROOT/pages/includes)
# differs from what is committed. Run it after './mvnw -pl docs -am install -DskipTests'.
#
# attributes.adoc is excluded: it is generated from release.current-version in .github/project.yml, which a release PR
# bumps. The release workflow commits the new value after the release, so requiring it in the release PR would fail
# every release.
set -euo pipefail

cd "$(git rev-parse --show-toplevel)"

GENERATED_PATHS=(
  docs/modules/ROOT/nav.adoc
  docs/modules/ROOT/pages/includes
  ':(exclude)docs/modules/ROOT/pages/includes/attributes.adoc'
)

if [[ -n "$(git status --porcelain -- "${GENERATED_PATHS[@]}")" ]]; then
  echo "::error::The generated documentation is out of date. Run './mvnw -pl docs -am install -DskipTests' and commit the result."
  git status --porcelain -- "${GENERATED_PATHS[@]}"
  git diff -- "${GENERATED_PATHS[@]}"
  exit 1
fi
