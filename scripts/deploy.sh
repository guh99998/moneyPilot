#!/usr/bin/env bash
set -euo pipefail

project_dir=${1:?missing project directory}
revision=${2:?missing commit SHA}
[[ "$revision" =~ ^[0-9a-f]{40}$ ]] || { echo 'Invalid commit SHA' >&2; exit 1; }
cd "$project_dir"

# Never overwrite local changes or deploy an older revision after a newer push.
test -z "$(git status --porcelain --untracked-files=no)" || { echo 'Tracked files have local changes' >&2; exit 1; }
git fetch origin main
if [ "$(git rev-parse refs/remotes/origin/main)" != "$revision" ]; then
    echo 'A newer revision is on main; skipping this deployment.'
    exit 0
fi
git merge-base --is-ancestor HEAD "$revision" || { echo 'Checkout cannot be fast-forwarded' >&2; exit 1; }

export MONEYPILOT_IMAGE="ghcr.io/guh99998/moneypilot:$revision"
docker pull "$MONEYPILOT_IMAGE"

# A migration may run at startup. Keep a private, timestamped pre-deployment dump.
umask 077
backup_dir="$HOME/moneypilot-deploy-backups"
mkdir -p "$backup_dir"
backup_file="$backup_dir/$(date -u +%Y%m%dT%H%M%SZ)-${revision}.dump"
docker compose -f docker-compose.prod.yml exec -T db pg_dump -U moneypilot -Fc moneypilot > "$backup_file"
test -s "$backup_file" || { echo 'Backup is empty' >&2; exit 1; }
docker compose -f docker-compose.prod.yml exec -T db pg_restore -l < "$backup_file" > /dev/null

git merge --ff-only "$revision"
docker compose -f docker-compose.prod.yml config --quiet
docker compose -f docker-compose.prod.yml up -d --no-deps app

container_id=$(docker compose -f docker-compose.prod.yml ps -q app)
test -n "$container_id" || { echo 'App container not found' >&2; exit 1; }
for attempt in $(seq 1 36); do
    state=$(docker inspect -f '{{.State.Health.Status}}' "$container_id")
    if [ "$state" = healthy ]; then
        echo "Deployment $revision is healthy. Backup: $backup_file"
        exit 0
    fi
    if [ "$state" = unhealthy ]; then break; fi
    sleep 5
done
echo 'Deployment did not become healthy; inspect the container and database migrations before rollback.' >&2
docker compose -f docker-compose.prod.yml ps app
exit 1
