#!/usr/bin/env bash
set -euo pipefail

API_URL="${API_URL:-http://localhost:8080}"

post() {
  local comment="$1"
  echo "POST /feedbacks -> $comment"
  curl -sS -X POST "$API_URL/feedbacks" \
    -H 'Content-Type: application/json' \
    -d "{\"comment\":\"$comment\"}" | jq .
}

# calling post function with the args provided
post "$@"

