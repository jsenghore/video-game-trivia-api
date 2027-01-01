# Adds a few sample facts to a running API (Windows PowerShell version of seed.sh).
# Usage: scripts\seed.ps1 [-Base http://localhost:8080]
param([string]$Base = "http://localhost:8080")

function Add-Fact($fact, $category) {
    $body = @{ fact = $fact; category = $category } | ConvertTo-Json
    Invoke-RestMethod -Method Post -Uri "$Base/trivia/facts" -ContentType "application/json" -Body $body
}

Add-Fact "Tetris was created in 1984 by Soviet engineer Alexey Pajitnov." "puzzle"
Add-Fact "Minecraft was first released publicly in 2009 and was created by Markus Persson." "sandbox"
Add-Fact "In Pac-Man, each ghost chases the player differently: Blinky targets Pac-Man directly, while Pinky aims ahead of him." "arcade"
Add-Fact "The original The Legend of Zelda (1986) let players save their progress using a battery-backed cartridge." "adventure"
Add-Fact "The Konami Code first appeared in the 1986 NES version of Gradius." "shooter"
