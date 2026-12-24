from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    factcheck_api_key: str | None = None
    vision_api_key: str | None = None
    sightengine_api_user: str | None = None
    sightengine_api_secret: str | None = None
    sightengine_timeout_seconds: float = 55.0
    gemini_api_key: str | None = None
    gemini_model: str = "gemini-2.5-flash"
    gemini_timeout_seconds: float = 60.0
    max_cloud_inline_bytes: int = 20 * 1024 * 1024
    factcheck_timeout_seconds: float = 4.0
    vision_timeout_seconds: float = 12.0
    max_text_characters: int = 5000
    max_media_bytes: int = 25 * 1024 * 1024
    max_video_seconds: int = 30

    model_config = SettingsConfigDict(env_file=".env", env_prefix="PRISM_", extra="ignore")


settings = Settings()
