@echo off
cd /d %~dp0
python disease\disease_api.py --host 127.0.0.1 --port 8001
pause
