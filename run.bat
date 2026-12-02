@echo off
title ILoveTokens Prompt Optimizer & Token Compressor
echo ============================================================================
echo   STARTING ILOVETOKENS : PROMPT COMPRESSION & TOKEN OPTIMIZER
echo ============================================================================

REM 1. Start Python engine in background
echo [1/3] Starting Python NLP Engine on port 5050...
start /B python python-nlp-engine\engine.py

REM 2. Launch browser to dashboard
timeout /t 2 /nobreak >nul
start http://localhost:8080

REM 3. Run Java backend
echo [2/3] Launching Java 23 Backend on port 8080...
cd java-backend
mvn exec:java -Dexec.mainClass="com.ilovetokens.ILoveTokensApplication"
pause
