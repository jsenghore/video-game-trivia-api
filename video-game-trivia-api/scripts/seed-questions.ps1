# Adds a few sample multiple-choice questions to a running API (Windows PowerShell version of seed-questions.sh).
# Usage: powershell -ExecutionPolicy Bypass -File scripts\seed-questions.ps1 [-Base http://localhost:8080]
# Needs the API key in the API_KEY environment variable (the same one the app was started with).
# Running it again adds the same questions a second time.
param([string]$Base = "http://localhost:8080")

if (-not $env:API_KEY) {
    Write-Host "Set the API key first:  `$env:API_KEY = 'your-secret-key'"
    exit 1
}
$Headers = @{ "X-API-Key" = $env:API_KEY }

function Add-Question($question, $answer, $category, $wrong) {
    $body = @{ question = $question; correctAnswer = $answer; category = $category; wrongAnswers = @($wrong) } | ConvertTo-Json
    Invoke-RestMethod -Method Post -Uri "$Base/trivia/questions" -ContentType "application/json" -Headers $Headers -Body $body
}

Add-Question "Who created Tetris?" "Alexey Pajitnov" "puzzle" @("Shigeru Miyamoto", "Toru Iwatani", "Tomohiro Nishikado")
Add-Question "In what year was Minecraft first released publicly?" "2009" "sandbox" @("2006", "2012", "2014")
Add-Question "Which Pac-Man ghost is red?" "Blinky" "arcade" @("Pinky", "Inky", "Clyde")
Add-Question "Which character is the princess in The Legend of Zelda series?" "Zelda" "adventure" @("Peach", "Daisy", "Rosalina")
Add-Question "Which company created the Sonic the Hedgehog series?" "Sega" "platformer" @("Nintendo", "Atari", "Namco")
Add-Question "Who is the main character of the Super Mario series?" "Mario" "platformer" @("Luigi", "Wario", "Toad")
