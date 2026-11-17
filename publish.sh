#!/usr/bin/env bash
# Crea la repo PRIVATA su GitHub, fa il push e lancia la prima release.
# Richiede: git e GitHub CLI (gh) con login fatto (gh auth login).
set -e
REPO="${1:-gigadisco}"
git init -b main
git add .
git commit -m "Gigadisco: giradischi hi-fi anni '70 per Android"
gh repo create "$REPO" --private --source=. --remote=origin --push
git tag v1.0.0
git push origin v1.0.0
echo "Fatto: guarda la scheda Actions della repo, la release apparirà in Releases."
