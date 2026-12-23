from typing import Literal

from pydantic import BaseModel, ConfigDict, Field, field_validator


class ClientRisk(BaseModel):
    model_config = ConfigDict(extra="forbid")
    label: Literal["low", "medium", "high", "unknown"]
    signals: list[str] = Field(default_factory=list)


class AnalyzeRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")
    schema_version: Literal["1.0"] = "1.0"
    scan_id: str = Field(min_length=1, max_length=128)
    text: str = Field(min_length=1)
    language: str = Field(min_length=2, max_length=16)
    mode: Literal["online", "offline"] = "online"
    client_risk: ClientRisk

    @field_validator("scan_id", "text")
    @classmethod
    def not_blank(cls, value: str) -> str:
        if not value.strip():
            raise ValueError("Field must not be blank")
        return value


class RiskSignal(BaseModel):
    code: str
    explanation: str


class Risk(BaseModel):
    label: Literal["low", "medium", "high", "unknown"]
    score_internal: float | None = None
    signals: list[RiskSignal]


class FactCheckMatch(BaseModel):
    title: str
    publisher: str
    rating: str
    review_date: str | None
    url: str


class ClaimCheck(BaseModel):
    status: Literal["matched", "no_match", "not_requested", "not_checked_offline", "unavailable"]
    matches: list[FactCheckMatch]
    explanation: str


class MediaAuthenticity(BaseModel):
    status: Literal["not_assessed", "indicators_found", "no_known_indicators", "unavailable"]
    signals: list[str]


class AnalyzeResponse(BaseModel):
    schema_version: Literal["1.0"]
    scan_id: str
    risk: Risk
    claim_check: ClaimCheck
    media_authenticity: MediaAuthenticity
    recommended_actions: list[str]
    limitations: list[str]
