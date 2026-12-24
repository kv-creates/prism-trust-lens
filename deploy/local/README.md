# Free local PRISM inference (no cloud hosting)

PRISM's Android APK is a client. This folder runs the image/video inference API on your own computer and exposes it only to devices on your local network.

## Cost and privacy model

- No Google Cloud, Cloud Run, Render, Railway, or hosted model service is required.
- No Gemini, Sightengine, Google Vision, or Fact Check API key is required for the default model pipeline.
- The Imager-1-Pro model is downloaded from its public model repository and runs locally (Apache-2.0 weights).
- GPTTrace v8 is downloaded from its public model repository and runs locally (CC BY-SA 4.0 weights; attribution is included by the project container build).
- GDELT and the isGenAI provenance adapter may make outbound public-evidence requests after the user approves a scan. Those are optional evidence lookups, not the local model inference server. Their availability and rate limits are outside PRISM's control.
- The API processes uploaded media in memory and does not store uploads or train on them.

The approach has no hosting bill, but it uses your computer's electricity, disk space, internet bandwidth for the initial model downloads, and CPU/GPU time. Video inference can be slow on CPU.

## Requirements

- Python 3.11.
- A Windows, macOS, or Linux computer.
- Several GB of free disk space for Python packages and model weights.
- 16 GB RAM is recommended for comfortable local inference; lower-memory systems may struggle, especially with video.
- Your phone and computer must be on the same trusted Wi-Fi network.

## Start the server

From the repository root:

**Windows PowerShell**
```powershell
powershell -ExecutionPolicy Bypass -File .\deploy\local\start-prism.ps1
```

**macOS / Linux**
```bash
bash deploy/local/start-prism.sh
```

The script creates a Python virtual environment, installs CPU PyTorch and the API dependencies, and starts the API on port 8000. The first scan downloads model weights from the public model repositories; keep the server window open. The terminal prints your computer's LAN address, such as `http://192.168.1.5:8000`.

## Connect the Android app

1. Start the server and keep the computer running.
2. Connect your Android phone to the same Wi-Fi network.
3. Open PRISM → Privacy & settings → **Your local AI server**.
4. Enter the LAN URL printed in the computer terminal, for example `http://192.168.1.5:8000` (do not enter `127.0.0.1` on the phone).
5. Tap **Test connection**, then **Save server**.
6. Select or share an image/video, or inspect one approved screen capture. Approve the one-time scan and review the report.

If Windows Firewall asks, allow Python on **Private networks only**. Do not expose port 8000 to public networks, do not set up router port-forwarding, and do not use this unauthenticated demo API on public Wi-Fi.

## Useful local URLs

- Health: `http://127.0.0.1:8000/health`
- Model/capability manifest: `http://127.0.0.1:8000/v1/capabilities`
- API docs: `http://127.0.0.1:8000/docs`

## Limitations

- The computer must remain on and connected to Wi-Fi while the phone uses the full image/video models.
- This is local-network hosting, not remote access from anywhere. For use away from home, use a private VPN you control; do not port-forward the API.
- GPTTrace v8 is a fully AI-generated-video detector, not a universal face-swap, lip-sync, or voice-clone detector.
- Imager-1-Pro's upstream metrics are not independent PRISM accuracy measurements.
- Missing or inconclusive model evidence never proves that content is authentic.
