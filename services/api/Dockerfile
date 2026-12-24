FROM python:3.11-slim

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    HF_HOME=/opt/huggingface \
    PRISM_LOCAL_MODEL_PATH=/opt/models/imager-1-pro \
    PRISM_GPTTRACE_MODEL_PATH=/opt/models/gpttrace-video/onnx/model_fp32.onnx \
    PRISM_GPTTRACE_CONFIG_PATH=/opt/models/gpttrace-video/config.json \
    PORT=8080

WORKDIR /app

RUN apt-get update && apt-get install -y --no-install-recommends libglib2.0-0 libgl1 ca-certificates ffmpeg && rm -rf /var/lib/apt/lists/*

COPY requirements.txt .
RUN python -m pip install --no-cache-dir -r requirements.txt

COPY requirements-inference.txt .
RUN python -m pip install --no-cache-dir torch==2.6.0 torchvision==0.21.0 --index-url https://download.pytorch.org/whl/cpu && python -m pip install --no-cache-dir -r requirements-inference.txt

# Download the Apache-2.0 model into the immutable service image.
RUN python -c "from huggingface_hub import snapshot_download; snapshot_download(repo_id='Imagers/imager-1-pro', local_dir='/opt/models/imager-1-pro')"
RUN mkdir -p /opt/models/gpttrace-video/onnx && \
    python -c "from huggingface_hub import hf_hub_download; hf_hub_download('nakas/gpttrace-video-v8', 'config.json', local_dir='/opt/models/gpttrace-video'); hf_hub_download('nakas/gpttrace-video-v8', 'onnx/model_fp32.onnx', local_dir='/opt/models/gpttrace-video'); hf_hub_download('nakas/gpttrace-video-v8', 'ATTRIBUTION.md', local_dir='/opt/models/gpttrace-video')"

COPY . .
CMD ["sh", "-c", "uvicorn app.main:app --host 0.0.0.0 --port ${PORT:-8080}"]
