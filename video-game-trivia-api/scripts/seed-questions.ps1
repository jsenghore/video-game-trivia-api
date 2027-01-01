# Adds a few sample questions to a running API (Windows PowerShell version of seed-questions.sh).
# Usage: powershell -ExecutionPolicy Bypass -File scripts\seed-questions.ps1 [-Base http://localhost:8080]
param([string]$Base = "http://localhost:8080")

function Add-Question($question, $answer, $category) {
    $body = @{ question = $question; correctAnswer = $answer; category = $category } | ConvertTo-Json
    Invoke-RestMethod -Method Post -Uri "$Base/trivia/questions" -ContentType "application/json" -Body $body
}

Add-Question "Who created Tetris?" "Alexey Pajitnov" "puzzle"
Add-Question "In what year was Minecraft first released publicly?" "2009" "sandbox"
Add-Question "Which Pac-Man ghost is red?" "Blinky" "arcade"
Add-Question "What system was the original The Legend of Zelda released on?" "Nintendo Entertainment System" "adventure"
Add-Question "In what 1986 NES game did the Konami Code first appear?" "Gradius" "shooter"
Add-Question "Who is the main character of the Super Mario series?" "Mario" "platformer"
