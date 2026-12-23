"""PRISM online-verification API scaffold.

This service intentionally does not invent evidence. Until a reviewed trusted-source
provider is configured and evaluated, verification requests return UNVERIFIED.
"""
from typing import Literal

from fastapi import FastAPI
from pydantic import BaseModel, Field

app = FastAPI(
    title="PRISM Verification API",
    version="1.0.0",
    description=(
        "Consent-based evidence-verification boundary for PRISM. "
        "The current scaffold returns UNVERIFIED until a trusted provider is integrated."
    ),
)


class VerifyRequest(BaseModel):
    schema_version: str = "1.0"
    request_id: str = Field(min_length=1, max_length=128)
    input_type: Literal["TEXT", "IMAGE_TEXT", "URL", "QR"] = "TEXT"
    extracted_text: str = Field(min_length=1, max_length=12000)
    language_hint: str = "auto"
    include_web_verification: bool = False


class ScamRisk(BaseModel):
    label: str = "UNVERIFIED"
    score: float = 0.0
    reasons: list[str] = []


class ClaimVerification(BaseModel):
    status: str = "NOT_CHECKED"
    evidence: list[str] = []


class MediaAuthenticity(BaseModel):
    status: str = "NOT_ASSESSED"


class VerifyResponse(BaseModel):
    schema_version: str
    request_id: str
    overall_status: str
    scam_risk: ScamRisk
    claim_verification: ClaimVerification
    media_authenticity: MediaAuthenticity
    recommended_actions: list[str]
    limitations: list[str]
    provider_status: str


@app.get("/health")
def health():
    return {
        "status": "ok",
        "service": "prism-verification-api",
        "api_version": "1.0.0",
        "evidence_provider": "not_configured",
    }


@app.post("/api/v1/verify", response_model=VerifyResponse)
def verify(request: VerifyRequest):
    if request.include_web_verification:
        provider_status = "not_configured"
        limitation = (
            "Online evidence verification is not active: no trusted-source provider "
            "has been configured and evaluated."
        )
    else:
        provider_status = "not_requested"
        limitation = "Online verification was not requested."

    return VerifyResponse(
        schema_version="1.0",
        request_id=request.request_id,
        overall_status="UNVERIFIED",
        scam_risk=ScamRisk(),
        claim_verification=ClaimVerification(),
        media_authenticity=MediaAuthenticity(),
        recommended_actions=[
            "Do not share OTPs, passwords or payment credentials.",
            "Verify the sender using an independently obtained official contact.",
            "Treat urgent payment or account-blocking messages with caution.",
        ],
        limitations=[
            limitation,
            "This API scaffold does not fetch or validate external claims.",
            "No media-forensics model is connected to this endpoint.",
        ],
        provider_status=provider_status,
    )
