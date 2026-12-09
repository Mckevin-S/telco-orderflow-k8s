#!/usr/bin/env bash
# Mesure le temps de build d'une image avec et sans cache, pour suivre l'effet des optimisations de la CI.
# Usage : scripts/measure-build-time.sh services/order-service
set -euo pipefail

context="${1:?chemin du contexte Docker}"
name="orderflow-bench-$(basename "$context")"
report="build-times.csv"

measure() {
  local label="$1"; shift
  local start end
  start=$(date +%s)
  docker build -q -t "$name" "$@" "$context" >/dev/null
  end=$(date +%s)
  echo "$(date -Iseconds),$(basename "$context"),$label,$((end - start))" | tee -a "$report"
}

[ -f "$report" ] || echo "date,composant,mode,secondes" > "$report"
measure "sans-cache" --no-cache
measure "avec-cache"
