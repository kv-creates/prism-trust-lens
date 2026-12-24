#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
API="$ROOT/services/api"
VENV="$API/.venv"

if ! command -v python3 >/dev/null 2>&1; then
  echo "Python 3.11 is required. Install Python 3 and run this script again." >&2
  exit 1
fi

if [[ ! -x "$VENV/bin/python" ]]; then
  python3 -m venv "$VENV"
fi
PY="$VENV/bin/python"

echo "Installing the CPU inference stack (one-time setup)..."
"$PY" -m pip install --upgrade pip
"$PY" -m pip install -r "$API/requirements.txt"
"$PY" -m pip install torch==2.6.0 torchvision==0.21.0 --index-url https://download.pytorch.org/whl/cpu
"$PY" -m pip install -r "$API/requirements-inference.txt"

LAN_IP="$("$PY" -c 'import socket; s=socket.socket(socket.AF_INET, socket.SOCK_DGRAM); s.connect(("8.8.8.8", 80)); print(s.getsockname()[0]); s.close()' 2>/dev/null || true)"
echo
echo "PRISM local inference server"
echo "No cloud account or paid API key is used."
echo "On this computer: http://127.0.0.1:8000/health"
if [[ -n "$LAN_IP" ]]; then echo "On your phone: http://$LAN_IP:8000"; fi
echo "Keep this terminal open while scanning. The first scan downloads model weights (several GB)."
echo "Keep the server on a trusted private Wi-Fi network; do not port-forward it."
echo

cd "$API"
exec "$PY" -m uvicorn app.main:app --host 0.0.0.0 --port 8000 --workers 1
