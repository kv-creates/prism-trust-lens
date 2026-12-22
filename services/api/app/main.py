import logging

from fastapi import FastAPI, HTTPException

from .config import settings
from .factcheck import FactCheckUnavailable, GoogleFactCheckClient
from .schemas import AnalyzeRequest, AnalyzeResponse, ClaimCheck, MediaAuthenticity, Risk, RiskSignal

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger("prism.api")
app = FastAPI(title="PRISM QuickLens API", version="1.0.0")
factcheck_client = GoogleFactCheckClient(settings.factcheck_api_key, settings.factcheck_timeout_seconds)


@app.get("/health")
async def health() -> dict[str, str]:
    return {"status": "ok"}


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
