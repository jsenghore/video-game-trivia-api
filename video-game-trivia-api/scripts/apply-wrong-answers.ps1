# Adds wrong answers to EXISTING questions, from a JSON file.
#
# File format (one entry per question, using the question's id):
#   [
#     { "id": "abc123", "wrongAnswers": ["First wrong", "Second wrong", "Third wrong"] },
#     { "id": "def456", "wrongAnswers": ["...", "...", "..."] }
#   ]
#
# Usage:
#   powershell -ExecutionPolicy Bypass -File scripts\apply-wrong-answers.ps1 -File my-wrong-answers.json [-Base http://localhost:8080]
#
# Each question's text, answer and category are left exactly as they are.
param(
    [Parameter(Mandatory = $true)][string]$File,
    [string]$Base = "http://localhost:8080"
)

$items = Get-Content -Raw -Encoding UTF8 -Path $File | ConvertFrom-Json

foreach ($item in $items) {
    try {
        $q = Invoke-RestMethod -Uri "$Base/trivia/questions/$($item.id)"
        $body = @{
            question      = $q.question
            correctAnswer = $q.correctAnswer
            category      = $q.category
            wrongAnswers  = @($item.wrongAnswers)
        } | ConvertTo-Json
        Invoke-RestMethod -Method Put -Uri "$Base/trivia/questions/$($item.id)" `
            -ContentType "application/json; charset=utf-8" `
            -Body ([Text.Encoding]::UTF8.GetBytes($body)) | Out-Null
        Write-Host "OK    $($item.id)  $($q.question)"
    } catch {
        $detail = if ($_.ErrorDetails.Message) { $_.ErrorDetails.Message } else { $_.Exception.Message }
        Write-Host "FAIL  $($item.id)  $detail"
    }
}
