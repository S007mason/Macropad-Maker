@echo off
cd /d %~dp0\..
if not exist .env copy .env.example .env
docker compose up --build -d
echo Frontend: http://localhost:5173  API: http://localhost:8080
