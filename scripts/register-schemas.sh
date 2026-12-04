#!/usr/bin/env bash

set -euo pipefail

cd "$(dirname "$0")/.."

REGISTRY_URL="${SCHEMA_REGISTRY_URL:-http://localhost:8091}"

register_schema() {
    local topic="$1"
    local file="$2"

    local record
    record=$(jq -r '.namespace + "." + .name' "$file")

    local subject="${topic}-${record}"

    echo "Registering: $subject"

    jq -Rs '{schemaType: "AVRO", schema: .}' "$file" |
        curl --fail-with-body --silent --show-error \
            -X POST \
            -H "Content-Type: application/vnd.schemaregistry.v1+json" \
            --data-binary @- \
            "$REGISTRY_URL/subjects/$subject/versions"

    echo
}

for file in contracts/commands/*.avsc; do
    register_schema "workflow.commands" "$file"
done

for file in contracts/events/order/*.avsc; do
    register_schema "orders.events" "$file"
done

for file in contracts/events/inventory/*.avsc; do
    register_schema "inventory.events" "$file"
done

for file in contracts/events/payment/*.avsc; do
    register_schema "payments.events" "$file"
done