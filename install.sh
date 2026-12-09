#!/usr/bin/env bash
# Safe to invoke with bash <(curl -fsSL URL); never relies on $0 or cwd.
set -Eeuo pipefail
umask 022
[[ $EUID -eq 0 ]] || { echo "Run as root"; exit 1; }
. /etc/os-release
[[ $ID == ubuntu && $VERSION_ID == 24.04 ]] || { echo "Ubuntu 24.04 required"; exit 1; }
REPO=https://github.com/deltashopsiavash/deltaanimation.git
SRC=/opt/deltaanimation-src
MODE=install
if [[ "$MODE" == update && ! -f /etc/delta-animation/studio.env ]]; then
    echo "Delta Studio is not installed. Run install.sh first."
    exit 1
fi
command -v flock >/dev/null || { echo "flock is required (util-linux)"; exit 1; }
exec 9>/run/lock/delta-animation-deploy.lock
flock -n 9 || { echo "Another Delta deployment is running."; exit 1; }
if ! command -v git >/dev/null || ! command -v curl >/dev/null; then
    export DEBIAN_FRONTEND=noninteractive NEEDRESTART_MODE=l
    apt-get update
    apt-get install -y --no-install-recommends git curl ca-certificates
fi
if [[ -L "$SRC" ]]; then echo "Refusing symlink checkout"; exit 1; fi
if [[ -d "$SRC/.git" ]]; then
    [[ "$(git -C "$SRC" remote get-url origin)" == "$REPO" ]] || { echo "Unexpected git origin"; exit 1; }
    [[ "$(git -C "$SRC" branch --show-current)" == main ]] || { echo "Checkout is not on main"; exit 1; }
    [[ -z "$(git -C "$SRC" status --porcelain --untracked-files=no)" ]] || { echo "Local tracked changes found. Refusing to overwrite."; exit 1; }
    git -C "$SRC" pull --ff-only origin main
elif [[ -e "$SRC" ]]; then
    echo "$SRC exists and is not a git checkout. Refusing to overwrite."
    exit 1
else
    tmp="$(mktemp -d /opt/.delta-source.XXXXXXXX)"
    trap 'rm -rf "$tmp"' EXIT
    git clone --branch main --single-branch "$REPO" "$tmp/source"
    mv "$tmp/source" "$SRC"
    rm -rf "$tmp"
    trap - EXIT
fi
cd "$SRC"
echo "Source commit: $(git rev-parse HEAD)"
if [[ "$MODE" == install ]]; then
    if [[ $# -gt 1 ]]; then echo "Usage: install.sh [hostname]"; exit 1; fi
    if [[ $# -eq 1 ]]; then
        bash install-dedicated.sh "$1"
    else
        bash install-dedicated.sh
    fi
else
    if [[ $# -ne 0 ]]; then echo "Usage: update.sh (no arguments)"; exit 1; fi
    bash server/deploy-update.sh
fi
