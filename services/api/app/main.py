import asyncio
import io
import logging
import os
import tempfile
import time
from collections import defaultdict, deque
from threading import Lock
from typing import Any

import cv2
import numpy as np
from PIL import Image
from fastapi import FastAPI, File, Form, HTTPException, Request, UploadFile

from .config import settings
from .factcheck import FactCheckUnavailable, GoogleFactCheckClient
from .schemas import AnalyzeRequest, AnalyzeResponse, ClaimCheck, MediaAuthenticity, Risk, RiskSignal
from .forensics.websearch import CloudVisionWebSearch, VisualSearchUnavailable
from .forensics.sightengine import SightengineClient, SightengineUnavailable
from .forensics.provenance import IsGenAIClient, ProvenanceUnavailable
from .forensics.news_search import GDELTSearch, GDELTUnavailable
from .forensics.local_imager import LocalDetectorUnavailable, local_imager_detector
from .forensics.gpttrace_video import GptTraceUnavailable, gpttrace_video_detector

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger("prism.api")
app = FastAPI(title="PRISM QuickLens API", version="2.1.0")
factcheck_client = GoogleFactCheckClient(settings.factcheck_api_key, settings.factcheck_timeout_seconds)
visual_search_client = CloudVisionWebSearch(settings.vision_api_key, settings.vision_timeout_seconds)
sightengine_client = SightengineClient(settings.sightengine_api_user, settings.sightengine_api_secret, settings.sightengine_timeout_seconds)
provenance_client = IsGenAIClient()
gdelt_search = GDELTSearch()
_scan_hits: dict[str, deque[float]] = defaultdict(deque)
_scan_rate_lock = Lock()
_SCAN_REQUESTS_PER_MINUTE = 8
_SCAN_RATE_WINDOW_SECONDS = 60.0


@app.get("/health")
async def health() -> dict[str, Any]:
    return {
        "status": "ok",
        "visual_web_search": "configured" if visual_search_client.configured else "not_configured",
        "specialist_media_detection": "configured" if sightengine_client.configured else "not_configured",
        "local_ai_image_model": {
            "provider": "Imager-1-Pro",
            "weights": "downloaded on first use or preloaded on this local server",
            "loaded": "lazy-on-first-scan",
        },
        "local_ai_video_model": {
            "provider": "GPTTrace v8",
            "weights": "downloaded on first use or preloaded on this local server",
            "loaded": "lazy-on-first-scan",
        },
    }


@app.get("/v1/capabilities")
async def capabilities() -> dict[str, Any]:
    return {
        "schema_version": "2.0",
        "text_risk": "on_device_client_model",
        "published_fact_checks": "optional_provider_lookup",
        "media_forensics": {
            "image": "local_imager_1_pro",
            "video": "gpttrace_v8_temporal_plus_imager_frame_signals",
            "face_swap": "optional_sightengine_provider",
            "audio": "not_enabled",
            "user_media_training": False,
        },
        "local_ai_image_detector": {
            "provider": "Imager-1-Pro",
            "model_id": "Imagers/imager-1-pro",
            "weights_license": "Apache-2.0",
            "training_data": "Defactify (authentic and AI-generated image examples)",
            "runtime": "local inference in PRISM container; no per-request Gemini/model-provider call",
            "scope": "AI-generated image detection and sampled-video-frame screening; not face swaps, lip-sync or audio",
        },
        "local_ai_video_detector": {
            "provider": "GPTTrace AI-video detector v8",
            "model_id": "nakas/gpttrace-video-v8",
            "weights_license": "CC BY-SA 4.0",
            "training_data": "Real and generated video from publisher-listed commercially permitted datasets; attribution bundled with weights",
            "runtime": "Local ONNX inference; 16-frame temporal model",
            "scope": "Fully AI-generated video detection; not classic face swaps, voice cloning or lip-sync",
            "cpu_note": "Publisher reports about 55 seconds per clip on CPU",
        },
        "visual_web_search": visual_search_client.configured,
        "specialist_media_detection": {
            "configured": sightengine_client.configured,
            "provider": "Sightengine",
            "models": ["AI-generated content", "face deepfake"],
            "note": "Image/video model calls require Sightengine credentials; video detection is not included in its free tier.",
        },
        "private_provenance_check": {"provider": "isGenAI", "api_key_required": False, "scope": "C2PA/metadata/known-copy evidence; not a deepfake classifier"},
        "public_news_search": {"provider": "GDELT DOC 2.0", "api_key_required": False, "scope": "Monitored public-news sources, not the whole web"},
        "video_search_mode": "sampled_keyframes_only",
        "privacy": {
            "explicit_consent_required": True,
            "raw_media_retained": False,
            "maximum_upload_bytes": settings.max_media_bytes,
            "maximum_video_seconds": settings.max_video_seconds,
        },
    }


def _enforce_scan_rate_limit(request: Request) -> None:
    forwarded = request.headers.get("x-forwarded-for", "")
    remote_ip = forwarded.split(",")[0].strip() if forwarded else ""
    client_ip = remote_ip or (request.client.host if request.client else "unknown")
    now = time.monotonic()
    with _scan_rate_lock:
        hits = _scan_hits[client_ip]
        while hits and now - hits[0] >= _SCAN_RATE_WINDOW_SECONDS:
            hits.popleft()
        if len(hits) >= _SCAN_REQUESTS_PER_MINUTE:
            raise HTTPException(
                status_code=429,
                detail="PRISM scan rate limit reached. Wait a minute before scanning more media.",
                headers={"Retry-After": "60"},
            )
        hits.append(now)

async def _read_upload(file: UploadFile) -> bytes:
    data = await file.read(settings.max_media_bytes + 1)
    if not data:
        raise HTTPException(status_code=400, detail="The selected file is empty.")
    if len(data) > settings.max_media_bytes:
        raise HTTPException(status_code=413, detail="Media exceeds the 25 MB upload limit.")
    return data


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


@app.post("/v1/scan/{modality}")
async def automatic_media_scan(
    request: Request,
    modality: str,
    file: UploadFile = File(...),
    consent: bool = Form(False),
    context_text: str = Form(""),
) -> dict[str, Any]:
    """One-call media scan: specialist scores, provenance, public matches and claim context."""
    if modality not in {"image", "video"}:
        raise HTTPException(status_code=404, detail="Automatic media scanning supports image and video.")
    if not consent:
        raise HTTPException(status_code=403, detail="Explicit consent is required before online media analysis.")
    _enforce_scan_rate_limit(request)
    data = await _read_upload(file)
    mime_type = (file.content_type or "application/octet-stream").split(";")[0].strip().lower()
    filename = file.filename or ("selected-image.jpg" if modality == "image" else "selected-video.mp4")
    context_text = (context_text or "").strip()[:5000]
    scan: dict[str, Any] = {
        "modality": modality,
        "risk_level": "INCONCLUSIVE",
        "verdict": "NOT ENOUGH DETECTOR EVIDENCE",
        "detector": {"status": "not_configured", "provider": "Sightengine"},
        "provenance": {"status": "not_checked"},
        "visual_matches": {"status": "not_checked", "results": []},
        "public_news": {"status": "skipped", "articles": []},
        "published_fact_checks": {"status": "skipped", "matches": []},
        "signals": [],
        "recommended_actions": [
            "Do not treat a missing detection signal as proof that the media is genuine.",
            "Verify urgent requests through a trusted independent channel.",
            "Do not send money, OTPs, passwords or identity documents under pressure.",
        ],
        "limitations": [
            "No automated detector can prove truth or authenticity in every case.",
            "Online matches and news results are leads for human verification, not proof.",
        ],
    }

    specialist = None
    if sightengine_client.configured:
        try:
            specialist = await sightengine_client.analyze(modality, data, filename, mime_type)
            scan["detector"] = specialist
            for key, label in (("ai_generated_score", "AI-generated media"), ("deepfake_score", "face manipulation")):
                score = specialist.get(key)
                if isinstance(score, (float, int)):
                    scan["signals"].append({"type": label, "score": score, "source": "Sightengine"})
        except (SightengineUnavailable, ValueError) as exc:
            scan["detector"] = {"status": "unavailable", "provider": "Sightengine", "message": str(exc)}

    if modality == "video":
        try:
            video_result = await asyncio.to_thread(
                gpttrace_video_detector.analyze_video_bytes, data, settings.max_video_seconds
            )
            scan["video_ai_detector"] = video_result
            if specialist is None:
                scan["detector"] = video_result
            scan["signals"].append({
                "type": "Fully AI-generated video signal",
                "source": "Local GPTTrace v8",
                "primary_logit": video_result["primary_logit"],
                "served_threshold": video_result["served_threshold"],
                "balanced_threshold": video_result["balanced_threshold"],
                "flagged_at_served_threshold": video_result["ai_at_served"],
                "flagged_at_balanced_threshold": video_result["ai_at_balanced"],
                "score_is_probability": False,
            })
            if video_result["ai_at_served"]:
                scan["limitations"].append(
                    "GPTTrace crossed its conservative product threshold. The model itself reports false alarms on some polished stock footage."
                )
            elif video_result["ai_at_balanced"]:
                scan["limitations"].append(
                    "GPTTrace crossed its balanced threshold but not its conservative product threshold; this is a review signal, not proof."
                )
        except (GptTraceUnavailable, ValueError) as exc:
            scan["video_ai_detector"] = {
                "status": "unavailable",
                "provider": "Local GPTTrace v8",
                "message": str(exc),
            }
            if specialist is None:
                scan["detector"] = scan["video_ai_detector"]

    # Local open-weight image detector is the default image path and a secondary video-frame signal.
    try:
        if modality == "image":
            local_result = await asyncio.to_thread(local_imager_detector.analyze_images, [data])
        else:
            local_frames = await asyncio.to_thread(_extract_video_keyframes, data, settings.max_video_seconds, 6)
            local_result = await asyncio.to_thread(local_imager_detector.analyze_images, [frame_bytes for _, frame_bytes in local_frames])
            local_result["sampled_keyframe_indices"] = [index for index, _ in local_frames]
        scan["local_detector"] = local_result
        if modality == "image" and specialist is None:
            specialist = local_result
            scan["detector"] = local_result
        local_score = local_result.get("ai_generated_score")
        if isinstance(local_score, (float, int)):
            scan["signals"].append({"type": "AI-generated image/frame indicators", "score": local_score, "source": "Local Imager-1-Pro"})
    except (LocalDetectorUnavailable, ValueError) as exc:
        scan["local_detector"] = {"status": "unavailable", "provider": "Local Imager-1-Pro", "message": str(exc)}
        if modality == "image" and specialist is None:
            scan["detector"] = {"status": "unavailable", "provider": "Local Imager-1-Pro", "message": "No specialist provider result and the local model could not run."}

    if modality == "image" and mime_type in {"image/jpeg", "image/png", "image/webp", "image/avif", "image/tiff"}:
        try:
            scan["provenance"] = await provenance_client.inspect_image(data, filename, mime_type)
        except (ProvenanceUnavailable, ValueError) as exc:
            scan["provenance"] = {"status": "unavailable", "provider": "isGenAI", "message": str(exc)}
    else:
        scan["provenance"] = {
            "status": "skipped",
            "provider": "isGenAI",
            "message": "The no-key provenance adapter is currently enabled for supported image formats only.",
        }

    if visual_search_client.configured:
        try:
            if modality == "image":
                results = [await visual_search_client.search(data, frame_number=0)]
                mode = "single_image"
            else:
                frames = await asyncio.to_thread(_extract_video_keyframes, data, settings.max_video_seconds, 4)
                results = []
                for frame_number, frame_bytes in frames:
                    item = await visual_search_client.search(frame_bytes, frame_number=frame_number)
                    item["sampled_keyframe"] = True
                    results.append(item)
                mode = "sampled_video_keyframes"
            scan["visual_matches"] = {"status": "completed", "provider": "Google Cloud Vision Web Detection", "mode": mode, "results": results}
        except (VisualSearchUnavailable, ValueError) as exc:
            scan["visual_matches"] = {"status": "unavailable", "provider": "Google Cloud Vision Web Detection", "message": str(exc), "results": []}
    else:
        scan["visual_matches"] = {
            "status": "not_configured",
            "provider": "Google Cloud Vision Web Detection",
            "message": "Reverse-image/web matching needs the server-side Vision API key.",
            "results": [],
        }

    if context_text:
        try:
            scan["public_news"] = await gdelt_search.search(context_text)
        except GDELTUnavailable as exc:
            scan["public_news"] = {"status": "unavailable", "provider": "GDELT DOC 2.0", "message": str(exc), "articles": []}
        try:
            fact_matches = await factcheck_client.search(context_text[:1000], "en")
            scan["published_fact_checks"] = {
                "status": "completed" if fact_matches else "no_match",
                "provider": "Google Fact Check Tools",
                "matches": fact_matches[:8],
                "notice": "No match does not prove that a claim is true.",
            }
        except FactCheckUnavailable:
            scan["published_fact_checks"] = {
                "status": "not_configured",
                "provider": "Google Fact Check Tools",
                "matches": [],
            }
    else:
        scan["public_news"] = {"status": "skipped", "reason": "No readable claim text was extracted from the selected media.", "articles": []}
        scan["published_fact_checks"] = {"status": "skipped", "matches": []}

    probability_like_scores = []
    model_results = [specialist]
    local_result = scan.get("local_detector")
    if isinstance(local_result, dict) and local_result is not specialist:
        model_results.append(local_result)
    for model_result in model_results:
        if not isinstance(model_result, dict):
            continue
        for key in ("ai_generated_score", "deepfake_score"):
            value = model_result.get(key)
            if isinstance(value, (float, int)):
                probability_like_scores.append(float(value))

    video_ai = scan.get("video_ai_detector")
    gpttrace_completed = isinstance(video_ai, dict) and video_ai.get("status") == "completed"
    gpttrace_served = bool(video_ai.get("ai_at_served")) if gpttrace_completed else False
    gpttrace_balanced = bool(video_ai.get("ai_at_balanced")) if gpttrace_completed else False
    high_probability_signal = any(value >= 0.75 for value in probability_like_scores)
    review_probability_signal = any(value >= 0.50 for value in probability_like_scores)

    if high_probability_signal or gpttrace_served:
        scan["risk_level"] = "HIGH"
        scan["verdict"] = (
            "STRONG AI-GENERATION OR MANIPULATION INDICATORS"
            if modality == "image"
            else "STRONG AI-VIDEO OR MANIPULATION INDICATORS"
        )
    elif review_probability_signal or gpttrace_balanced:
        scan["risk_level"] = "ELEVATED"
        scan["verdict"] = "POTENTIAL MANIPULATION — REVIEW"
    elif probability_like_scores or gpttrace_completed:
        scan["risk_level"] = "NO_STRONG_INDICATORS"
        scan["verdict"] = "NO STRONG INDICATORS FROM THE MODELS THAT RAN"
    else:
        scan["risk_level"] = "INCONCLUSIVE"
        scan["verdict"] = "AUTHENTICITY NOT DETERMINED"
        scan["limitations"].append("No working AI-generation or deepfake model returned a result. Provenance and news evidence cannot substitute for a media detector.")

    if probability_like_scores:
        scan["limitations"].append("Sightengine and Imager scores are model outputs, not calibrated probabilities that a claim is true or fraudulent.")
    if modality == "video":
        scan["limitations"].append("GPTTrace targets fully AI-generated video, not classic face swaps or face reenactment (its published FaceForensics++ result is near chance). The video model does not inspect the audio track, voice cloning or lip-sync.")
        scan["limitations"].append("GPTTrace can flag some polished stock footage; review the source and context before treating a flagged video as synthetic.")
    scan["privacy"] = {
        "processed_after_explicit_consent": True,
        "raw_media_retained_by_prism": False,
        "training_use_by_prism": False,
        "third_party_providers": [
            provider for provider, enabled in [
                ("Sightengine", sightengine_client.configured),
                ("isGenAI", modality == "image"),
                ("Google Cloud Vision", visual_search_client.configured),
                ("GDELT", bool(context_text)),
                ("Google Fact Check Tools", bool(context_text) and bool(settings.factcheck_api_key)),
            ] if enabled
        ],
    }
    await file.close()
    return scan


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
