#!/usr/bin/env bash
# Reproduces the three support tickets against a locally running instance.
# Start the app first:  ./gradlew bootRun
set -euo pipefail
BASE="http://localhost:8080"

echo "=== Ticket 1: Pay-in-3 amounts don't add up ==="
MERCHANT=$(curl -s -X POST "$BASE/merchants" -H 'Content-Type: application/json' \
  -d '{"name":"Schuhhaus Weber","transactionLimit":2000.0}')
MID=$(echo "$MERCHANT" | sed -E 's/.*"id":([0-9]+).*/\1/')
curl -s -X POST "$BASE/merchants/$MID/approve" > /dev/null

echo "Authorizing 89.99 EUR as Pay in 3..."
curl -s -X POST "$BASE/payments/authorize" \
  -H 'Content-Type: application/json' -H "Idempotency-Key: demo-t1-$RANDOM" \
  -d "{\"merchantId\":$MID,\"amount\":89.99}"
echo
echo ">>> Check the installments. Do they sum to 89.99?"
echo

echo "=== Ticket 2: merchant transacting without approval ==="
MERCHANT2=$(curl -s -X POST "$BASE/merchants" -H 'Content-Type: application/json' \
  -d '{"name":"Neuer Laden UG","transactionLimit":500.0}')
MID2=$(echo "$MERCHANT2" | sed -E 's/.*"id":([0-9]+).*/\1/')
echo "Merchant $MID2 created — status PENDING_REVIEW, never approved."
echo "Authorizing 120.00 EUR..."
curl -s -X POST "$BASE/payments/authorize" \
  -H 'Content-Type: application/json' -H "Idempotency-Key: demo-t2-$RANDOM" \
  -d "{\"merchantId\":$MID2,\"amount\":120.00}"
echo
echo ">>> Did that succeed? Should it have?"
echo

echo "=== Ticket 3: duplicate authorizations despite Idempotency-Key ==="
echo "Sending 12 concurrent requests with the SAME key..."
KEY="demo-t3-fixed-key"
seq 1 12 | xargs -P 12 -I {} curl -s -o /dev/null -X POST "$BASE/payments/authorize" \
  -H 'Content-Type: application/json' -H "Idempotency-Key: $KEY" \
  -d "{\"merchantId\":$MID,\"amount\":45.50}"
echo "Authorizations now in the system with key '$KEY':"
curl -s "$BASE/payments" | tr '}' '\n' | grep -c "$KEY" || true
echo ">>> Expected: 1. (Run it a few times — it's a race.)"
