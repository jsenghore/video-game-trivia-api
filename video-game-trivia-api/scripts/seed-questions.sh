#!/usr/bin/env bash
# Adds a few sample questions to a running API, for trying things out.
# Usage: scripts/seed-questions.sh [base-url]      (default: http://localhost:8080)
set -euo pipefail
BASE="${1:-http://localhost:8080}"

add() {
  curl -sS -X POST "$BASE/trivia/questions" \
    -H 'Content-Type: application/json' \
    -d "{\"question\": \"$1\", \"correctAnswer\": \"$2\", \"category\": \"$3\"}"
  echo
}

add "Who created Tetris?" "Alexey Pajitnov" "puzzle"
add "In what year was Minecraft first released publicly?" "2009" "sandbox"
add "Which Pac-Man ghost is red?" "Blinky" "arcade"
add "What system was the original The Legend of Zelda released on?" "Nintendo Entertainment System" "adventure"
add "In what 1986 NES game did the Konami Code first appear?" "Gradius" "shooter"
add "Who is the main character of the Super Mario series?" "Mario" "platformer"
