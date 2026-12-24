import asyncio
import io
import logging
import os
import tempfile
from typing import Any

import cv2
import numpy as np
from PIL import Image
from fastapi import FastAPI, File, Form, HTTPException, UploadFile

from .config import settings
from .factcheck import FactCheckUnavailable, GoogleFactCheckClient
from .schemas import AnalyzeRequest, AnalyzeResponse, ClaimCheck, MediaAuthenticity, Risk, RiskSignal
from .forensics.runtime import ForensicsUnavailable, engine as forensics_engine
from .forensics.cloud_understanding import CloudUnderstandingUnavailable, GeminiCloudUnderstanding
from .forensics.websearch import CloudVisionWebSearch, VisualSearchUnavailable

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger("prism.api")
app = FastAPI(title="PRISM QuickLens API", version="2.0.0")
factcheck_client = GoogleFactCheckClient(settings.factcheck_api_key, settings.factcheck_timeout_seconds)
visual_search_client = CloudVisionWebSearch(settings.vision_api_key, settings.vision_timeout_seconds)
cloud_understanding = GeminiCloudUnderstanding(settings.gemini_api_key, settings.gemini_model, settings.gemini_timeout_seconds, settings.max_cloud_inline_bytes)


@app.get("/health")
async def health() -> dict[str, Any]:
    return {
        "status": "ok",
        "forensics_models": "ready" if forensics_engine.ready else "unavailable",
        "visual_web_search": "configured" if visual_search_client.configured else "not_configured",
        "cloud_multimodal_understanding": "configured" if cloud_understanding.configured else "not_configured",
    }


@app.get("/v1/capabilities")
async def capabilities() -> dict[str, Any]:
    return {
        "schema_version": "2.0",
        "text_risk": "on_device_client_model",
        "published_fact_checks": "optional_provider_lookup",
        "media_forensics": {
            "image": forensics_engine.ready,
            "video": forensics_engine.ready,
            "audio": forensics_engine.ready,
            "training_policy": "synthetic_only_no_real_personal_data",
        },
        "visual_web_search": visual_search_client.configured,
        "cloud_multimodal_understanding": {"configured": cloud_understanding.configured, "provider": "Google Gemini API", "model": settings.gemini_model, "supported_media": ["image", "video"]},
        "video_search_mode": "sampled_keyframes_only",
        "privacy": {
            "explicit_consent_required": True,
            "raw_media_retained": False,
            "maximum_upload_bytes": settings.max_media_bytes,
            "maximum_video_seconds": settings.max_video_seconds,
        },
    }


async def _read_upload(file: UploadFile) -> bytes:
    data = await file.read(settings.max_media_bytes + 1)
    if not data:
        raise HTTPException(status_code=400, detail="The selected file is empty.")
    if len(data) > settings.max_media_bytes:
        raise HTTPException(status_code=413, detail="Media exceeds the 25 MB upload limit.")
    return data


@app.post("/v1/forensics/{modality}")
async def media_forensics(
    modality: str,
    file: UploadFile = File(...),
    consent: bool = Form(False),
) -> dict[str, Any]:
    if modality not in {"image", "video", "audio"}:
        raise HTTPException(status_code=404, detail="Unsupported media modality.")
    if not consent:
        raise HTTPException(status_code=403, detail="Explicit media-processing consent is required.")
    data = await _read_upload(file)
    logger.info("forensics_started modality=%s bytes=%d", modality, len(data))
    try:
        result = await asyncio.to_thread(forensics_engine.inspect, modality, data)
    except ForensicsUnavailable as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    except ValueError as exc:
        raise HTTPException(status_code=415, detail=str(exc)) from exc
    finally:
        await file.close()
    result["privacy"] = {
        "processed_after_explicit_consent": True,
        "raw_media_retained": False,
        "training_use": False,
    }
    logger.info("forensics_completed modality=%s status=%s", modality, result["status"])
    return result


def _extract_video_keyframes(data: bytes, seconds: int, count: int = 4) -> list[tuple[int, bytes]]:
    with tempfile.NamedTemporaryFile(suffix=".mp4", delete=False) as handle:
        handle.write(data)
        path = handle.name
    capture = None
    frames: list[tuple[int, bytes]] = []
    try:
        capture = cv2.VideoCapture(path)
        if not capture.isOpened():
            raise ValueError("The video format could not be decoded. Use MP4/H.264.")
        fps = capture.get(cv2.CAP_PROP_FPS) or 25.0
        total_frames = int(capture.get(cv2.CAP_PROP_FRAME_COUNT) or 0)
        duration = min(total_frames / max(fps, 1.0), float(seconds))
        if duration <= 0:
            raise ValueError("The video has no readable duration.")
        for index, second in enumerate(np.linspace(0.0, max(0.0, duration - 0.05), count)):
            capture.set(cv2.CAP_PROP_POS_MSEC, float(second * 1000))
            ok, frame = capture.read()
            if not ok or frame is None:
                continue
            frame = cv2.cvtColor(frame, cv2.COLOR_BGR2RGB)
            height, width = frame.shape[:2]
            scale = min(1.0, 640.0 / max(width, height))
            size = (max(1, int(width * scale)), max(1, int(height * scale)))
            frame = cv2.resize(frame, size, interpolation=cv2.INTER_AREA)
            output = io.BytesIO()
            Image.fromarray(frame).save(output, format="JPEG", quality=82, optimize=True)
            frames.append((index, output.getvalue()))
        if len(frames) < 2:
            raise ValueError("At least two readable video keyframes are required.")
        return frames
    finally:
        if capture is not None:
            capture.release()
        try:
            os.unlink(path)
        except OSError:
            pass


@app.post("/v1/visual-search/{modality}")
async def visual_search(
    modality: str,
    file: UploadFile = File(...),
    consent: bool = Form(False),
) -> dict[str, Any]:
    if modality not in {"image", "video"}:
        raise HTTPException(status_code=404, detail="Visual search supports image or video.")
    if not consent:
        raise HTTPException(status_code=403, detail="Explicit external-search consent is required.")
    if not visual_search_client.configured:
        raise HTTPException(status_code=503, detail="Visual web search is not configured on this server.")
    data = await _read_upload(file)
    await file.close()
    try:
        if modality == "image":
            results = [await visual_search_client.search(data, frame_number=0)]
            search_mode = "single_image_web_detection"
        else:
            frames = await asyncio.to_thread(
                _extract_video_keyframes, data, settings.max_video_seconds, 4
            )
            results = []
            for frame_number, frame_bytes in frames:
                result = await visual_search_client.search(frame_bytes, frame_number=frame_number)
                result["sampled_keyframe"] = True
                results.append(result)
            search_mode = "sampled_keyframe_web_detection"
    except VisualSearchUnavailable as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    except ValueError as exc:
        raise HTTPException(status_code=415, detail=str(exc)) from exc
    return {
        "modality": modality,
        "search_mode": search_mode,
        "frame_count": len(results),
        "results": results,
        "notice": "Web matches are leads for independent verification, not proof of authenticity, ownership or original publication date.",
        "privacy": "The selected upload was forwarded to the configured visual-search provider only after explicit consent; PRISM does not retain raw media.",
    }


@app.post("/v1/understand/{modality}")
async def cloud_understand_media(
    modality: str,
    file: UploadFile = File(...),
    consent: bool = Form(False),
    prompt: str = Form("Describe the selected media, identify possible manipulation cues, and list independent verification steps."),
) -> dict[str, Any]:
    """Cloud multimodal fallback for devices without Gemini Nano; requires explicit consent."""
    if modality not in {"image", "video"}:
        raise HTTPException(status_code=404, detail="Cloud understanding supports image or video.")
    if not consent:
        raise HTTPException(status_code=403, detail="Explicit cloud-processing consent is required.")
    data = await _read_upload(file)
    mime_type = (file.content_type or "").split(";")[0].strip().lower()
    try:
        result = await cloud_understanding.analyze(data, mime_type, prompt)
    except CloudUnderstandingUnavailable as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    except ValueError as exc:
        raise HTTPException(status_code=415, detail=str(exc)) from exc
    finally:
        await file.close()
    return {
        "modality": modality,
        **result,
        "notice": "AI-assisted visual analysis is not proof of authenticity. Verify important claims independently.",
        "privacy": {"processed_after_explicit_consent": True, "forwarded_to": "Google Gemini API", "raw_media_retained_by_prism": False, "training_use_by_prism": False},
    }


@app.post("/v1/analyze", response_model=AnalyzeResponse)
async def analyze(request: AnalyzeRequest) -> AnalyzeResponse:
    if len(request.text) > settings.max_text_characters:
        raise HTTPException(status_code=413, detail="Selected text exceeds the supported length")

    # Log only non-content metadata; never log submitted text or provider credentials.
    logger.info("analysis_started query_length=%d mode=%s", len(request.text), request.mode)
    risk = Risk(
        label=request.client_risk.label,
        signals=[RiskSignal(code=signal, explanation="Reported by the on-device risk assessment")
                 for signal in request.client_risk.signals],
    )
    limitations = ["Text cues only; media authenticity was not assessed.",
                   "A missing fact-check match does not establish that a claim is true."]
    if request.mode == "offline":
        claim_check = ClaimCheck(status="not_checked_offline", matches=[],
                                 explanation="Online fact-check lookup was not requested in offline mode.")
    else:
        try:
            matches = await factcheck_client.search(request.text, request.language)
            if matches:
                claim_check = ClaimCheck(status="matched", matches=matches,
                                         explanation="Published fact-check references were found; publisher ratings are shown as reported.")
            else:
                claim_check = ClaimCheck(status="no_match", matches=[],
                                         explanation="No matching published fact-check was found; this does not prove the claim true.")
        except FactCheckUnavailable:
            claim_check = ClaimCheck(status="unavailable", matches=[],
                                     explanation="Online fact-check lookup is currently unavailable.")
            limitations.append("Online evidence could not be checked; the local assessment remains available.")

    logger.info("analysis_completed query_length=%d claim_status=%s", len(request.text), claim_check.status)

    return AnalyzeResponse(
        schema_version="1.0", scan_id=request.scan_id, risk=risk, claim_check=claim_check,
        media_authenticity=MediaAuthenticity(status="not_assessed", signals=[]),
        recommended_actions=["Verify urgent requests through a trusted independent channel."],
        limitations=limitations,
    )
