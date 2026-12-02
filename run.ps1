# ============================================================================
# ILOVETOKENS 1-CLICK LAUNCH SCRIPT (POWERSHELL)
# Starts Python NLP Service (:5050) & Java 23 Prompt Optimizer (:8080)
# ============================================================================

Write-Host "============================================================================" -ForegroundColor Cyan
Write-Host "   STARTING ILOVETOKENS : PROMPT COMPRESSION & TOKEN OPTIMIZER" -ForegroundColor Green
Write-Host "============================================================================" -ForegroundColor Cyan

$CurrentDir = Split-Path -Parent $MyInvocation.MyCommand.Path

# 1. Start Python NLP Microservice in Background
Write-Host "`n[1/3] Launching Python NLP & Tokenizer Service on port 5050..." -ForegroundColor Yellow
$PythonProcess = Start-Process python -ArgumentList "$CurrentDir\python-nlp-engine\engine.py" -PassThru -WindowStyle Hidden
Write-Host "  ✓ Python Microservice Process ID: $($PythonProcess.Id)" -ForegroundColor Green

# 2. Verify / Compile Java Backend
if (-not (Test-Path "$CurrentDir\java-backend\target\classes")) {
    Write-Host "`n[2/3] Compiling Java 23 Backend with Maven..." -ForegroundColor Yellow
    Push-Location "$CurrentDir\java-backend"
    mvn clean compile -q
    Pop-Location
} else {
    Write-Host "`n[2/3] Java Backend classes verified." -ForegroundColor Green
}

# 3. Open Prompt Studio in Browser
Start-Process "http://localhost:8080"

# 4. Start Java 23 Backend Server
Write-Host "`n[3/3] Starting Java 23 Backend Server on port 8080..." -ForegroundColor Yellow
Push-Location "$CurrentDir\java-backend"
mvn exec:java -Dexec.mainClass="com.ilovetokens.ILoveTokensApplication"
Pop-Location

# Cleanup on exit
if ($PythonProcess -and -not $PythonProcess.HasExited) {
    Stop-Process -Id $PythonProcess.Id -Force
}
