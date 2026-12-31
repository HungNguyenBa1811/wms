#!/usr/bin/env bash
# Disposable copy of the system with its own data, for postman/receipt-messaging.mjs.
# Usage: bash postman/test-stack.sh up | down. Build the images first with: docker compose build
cd "$(dirname "$0")/.." || exit 1
compose() { docker compose -p wms-test -f compose.yaml -f compose.test.yaml "$@"; }

case "$1" in
  up)
    compose down -v --remove-orphans >/dev/null 2>&1
    compose up -d --no-deps --no-build --wait mysql rabbitmq || exit 1
    # One service at a time: several JVMs starting together can freeze a laptop
    for service in identity-service catalog-service inventory-service purchasing-service; do
      echo "Seeding $service"
      compose -f compose.seed.yaml up --no-deps --no-build "$service" >/dev/null 2>&1 || exit 1
    done
    for service in discovery-server identity-service catalog-service inventory-service purchasing-service api-gateway; do
      echo "Starting $service"
      compose up -d --no-deps --no-build --wait "$service" >/dev/null 2>&1 \
        || { echo "Failed, run: docker compose -p wms-test logs $service"; exit 1; }
    done
    echo "Ready at http://localhost:18080, RabbitMQ at http://localhost:25672" ;;
  down) compose down -v --remove-orphans ;;
  *) echo "Usage: bash postman/test-stack.sh up | down"; exit 1 ;;
esac
