#!/usr/bin/env bash
# Adds a few sample facts to a running API, for trying things out.
# Usage: scripts/seed.sh [base-url]      (default: http://localhost:8080)
set -euo pipefail
BASE="${1:-http://localhost:8080}"
: "${API_KEY:?Set the API key first: export API_KEY=your-secret-key}"

add() {
  curl -sS -X POST "$BASE/trivia/facts" \
    -H 'Content-Type: application/json' \
    -H "X-API-Key: $API_KEY" \
    -d "{\"fact\": \"$1\", \"category\": \"$2\"}"
  echo
}

add "Tetris was created in 1984 by Soviet engineer Alexey Pajitnov." "puzzle"
add "Minecraft was first released publicly in 2009 and was created by Markus Persson." "sandbox"
add "In Pac-Man, each ghost chases the player differently: Blinky targets Pac-Man directly, while Pinky aims ahead of him." "arcade"
add "The original The Legend of Zelda (1986) let players save their progress using a battery-backed cartridge." "adventure"
add "The Konami Code first appeared in the 1986 NES version of Gradius." "shooter"
