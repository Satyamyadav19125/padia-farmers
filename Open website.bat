@echo off
title Padia Farmers website
where node >nul 2>&1 || (echo Node.js was not found on this computer. & pause & exit /b 1)
node "%~dp0web\serve.mjs" open
pause
