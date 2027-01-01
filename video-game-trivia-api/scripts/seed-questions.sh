#!/usr/bin/env bash
# Adds a few sample multiple-choice questions to a running API, for trying things out.
# Usage: scripts/seed-questions.sh [base-url]      (default: http://localhost:8080)
# Running it again adds the same questions a second time.
set -euo pipefail
BASE="${1:-http://localhost:8080}"
: "${API_KEY:?Set the API key first: export API_KEY=your-secret-key}"

# add "question" "correct answer" "category" "wrong 1" "wrong 2" "wrong 3"
add() {
  curl -sS -X POST "$BASE/trivia/questions" \
    -H 'Content-Type: application/json' \
    -H "X-API-Key: $API_KEY" \
    -d "{\"question\": \"$1\", \"correctAnswer\": \"$2\", \"category\": \"$3\", \"wrongAnswers\": [\"$4\", \"$5\", \"$6\"]}"
  echo
}

add "Who created Tetris?" "Alexey Pajitnov" "puzzle" "Shigeru Miyamoto" "Toru Iwatani" "Tomohiro Nishikado"
add "In what year was Minecraft first released publicly?" "2009" "sandbox" "2006" "2012" "2014"
add "Which Pac-Man ghost is red?" "Blinky" "arcade" "Pinky" "Inky" "Clyde"
add "Which character is the princess in The Legend of Zelda series?" "Zelda" "adventure" "Peach" "Daisy" "Rosalina"
add "Which company created the Sonic the Hedgehog series?" "Sega" "platformer" "Nintendo" "Atari" "Namco"
add "Who is the main character of the Super Mario series?" "Mario" "platformer" "Luigi" "Wario" "Toad"
