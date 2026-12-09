#!/usr/bin/env bash
set -Eeuo pipefail
cd "$(dirname "$0")"
git pull --ff-only origin main
# Preserve the existing HTTPS gateway unless a new domain is explicitly supplied.
DOMAIN=""
if [[ $# -gt 0 ]]; then DOMAIN="$1"; fi
bash install.sh "$DOMAIN"
