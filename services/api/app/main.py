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
from .forensics.sightengine import SightengineClient, SightengineUnavailable
from .forensics.provenance import IsGenAIClient, ProvenanceUnavailable
from .forensics.news_search import GDELTSearch, GDELTUnavailable
from .forensics.local_imager import LocalDetectorUnavailable, local_imager_detector

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger("prism.api")
app = FastAPI(title="PRISM QuickLens API", version="2.1.0")
factcheck_client = GoogleFactCheckClient(settings.factcheck_api_key, settings.factcheck_timeout_seconds)
visual_search_client = CloudVisionWebSearch(settings.vision_api_key, settings.vision_timeout_seconds)
cloud_understanding = GeminiCloudUnderstanding(settings.gemini_api_key, settings.gemini_model, settings.gemini_timeout_seconds, settings.max_cloud_inline_bytes)
sightengine_client = SightengineClient(settings.sightengine_api_user, settings.sightengine_api_secret, settings.sightengine_timeout_seconds)
provenance_client = IsGenAIClient()
gdelt_search = GDELTSearch()


@app.get("/health")
async def health() -> dict[str, Any]:
    return {
        "status": "ok",
        "forensics_models": "ready" if forensics_engine.ready else "unavailable",
        "visual_web_search": "configured" if visual_search_client.configured else "not_configured",
        "cloud_multimodal_understanding": "configured" if cloud_understanding.configured else "not_configured",
        "specialist_media_detection": "configured" if sightengine_client.configured else "not_configured",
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
        "specialist_media_detection": {
            "configured": sightengine_client.configured,
            "provider": "Sightengine",
            "models": ["AI-generated content", "face deepfake"],
            "note": "Image/video model calls require Sightengine credentials; video detection is not included in its free tier.",
        },
        "private_provenance_check": {"provider": "isGenAI", "api_key_required": False, "scope": "C2PA/metadata/known-copy evidence; not a deepfake classifier"},
        "public_news_search": {"provider": "GDELT DOC 2.0", "api_key_required": False, "scope": "Monitored public-news sources, not the whole web"},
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


@app.post("/v1/scan/{modality}")
async def automatic_media_scan(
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

    # Local open-weight model is the default path and requires no Gemini/API key.
    try:
        if modality == "image":
            local_result = await asyncio.to_thread(local_imager_detector.analyze_images, [data])
        else:
            local_frames = await asyncio.to_thread(_extract_video_keyframes, data, settings.max_video_seconds, 6)
            local_result = await asyncio.to_thread(local_imager_detector.analyze_images, [frame_bytes for _, frame_bytes in local_frames])
            local_result["sampled_keyframe_indices"] = [index for index, _ in local_frames]
        scan["local_detector"] = local_result
        if specialist is None:
            specialist = local_result
            scan["detector"] = local_result
        local_score = local_result.get("ai_generated_score")
        if isinstance(local_score, (float, int)):
            scan["signals"].append({"type": "AI-generated image/frame indicators", "score": local_score, "source": "Local Imager-1-Pro"})
    except (LocalDetectorUnavailable, ValueError) as exc:
        scan["local_detector"] = {"status": "unavailable", "provider": "Local Imager-1-Pro", "message": str(exc)}
        if specialist is None:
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

    scores = [
        float(specialist[key]) for key in ("ai_generated_score", "deepfake_score")
        if specialist and isinstance(specialist.get(key), (float, int))
    ]
    if scores:
        maximum = max(scores)
        if maximum >= 0.75:
            scan["risk_level"] = "HIGH"
            scan["verdict"] = "STRONG MANIPULATION INDICATORS"
        elif maximum >= 0.50:
            scan["risk_level"] = "ELEVATED"
            scan["verdict"] = "POTENTIAL MANIPULATION — REVIEW"
        else:
            scan["risk_level"] = "NO_STRONG_INDICATORS"
            scan["verdict"] = "NO STRONG INDICATORS FROM THE CONFIGURED MODEL"
        scan["limitations"].append("Provider scores are model outputs, not calibrated probabilities of truth or fraud.")
    else:
        scan["risk_level"] = "INCONCLUSIVE"
        scan["verdict"] = "AUTHENTICITY NOT DETERMINED"
        scan["limitations"].append("No specialist AI/deepfake score was returned. PRISM does not substitute provenance metadata or vision reasoning for a detector.")

    if modality == "video":
        scan["limitations"].append("The video model analyses visual frames; this result does not assess the audio track or lip-sync unless a dedicated audio/lip-sync model is configured.")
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
